/*
    ti5x desktop -- engine scheduler on the Swing event thread

    Copyright 2026 Pascal Obry <pascal@obry.net>.

    This program is free software: you can redistribute it and/or modify it under
    the terms of the GNU General Public License as published by the Free Software
    Foundation, either version 3 of the License, or (at your option) any later version.

    This program is distributed in the hope that it will be useful, but WITHOUT ANY
    WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
    A PARTICULAR PURPOSE. See the GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program. If not, see <http://www.gnu.org/licenses/>.
*/

package net.obry.ti5x.desktop;

import java.util.PriorityQueue;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import net.obry.ti5x.engine.Scheduler;

final class SwingScheduler implements Scheduler {
  /* runs the engine tasks on the Swing event dispatch thread, as the Android
     app runs them on the UI thread through a Handler: tasks due at the same
     time run in posting order. Must be used from the event dispatch thread. */

  private static final class Entry {
    final long When; /* milliseconds, Now() time base */
    final long Seq; /* keeps posting order for tasks due at the same time */
    final Runnable Task;

    Entry(long When, long Seq, Runnable Task) {
      this.When = When;
      this.Seq = Seq;
      this.Task = Task;
    }
  }

  private final PriorityQueue<Entry> Queue = new PriorityQueue<>
     (
        (A, B) -> A.When != B.When ? Long.compare(A.When, B.When) : Long.compare(A.Seq, B.Seq)
     );
  private final Timer Wakeup;
  private boolean RunPosted = false; /* a RunDue is queued with invokeLater */
  private long Seq = 0;

  SwingScheduler() {
    Wakeup = new Timer(0, Event -> RunDue());
    Wakeup.setRepeats(false);
  }

  private static long Now() {
    return System.nanoTime() / 1_000_000L;
  }

  private void Rearm() {
    final Entry Next = Queue.peek();
    if (Next == null) {
      Wakeup.stop();
      return;
    }
    final long Delay = Next.When - Now();
    if (Delay <= 0) {
      /* due now: run it after the pending events (mouse, repaint), as a
         Handler message, so the keys work while a program runs */
      Wakeup.stop();
      if (!RunPosted) {
        RunPosted = true;
        SwingUtilities.invokeLater(() -> {
          RunPosted = false;
          RunDue();
        });
      }
    } else {
      Wakeup.setInitialDelay((int) Math.min(Delay, Integer.MAX_VALUE));
      Wakeup.restart();
    }
  }

  private void RunDue() {
    /* runs the tasks due now that were posted before this call, then goes
       back to the event loop: a task posting itself again (a running
       program) runs at the next turn, after the user input. A task may post
       or remove tasks, so take them one at a time. */
    final long Limit = Seq;
    final long Time = Now();
    for (; ; ) {
      final Entry Next = Queue.peek();
      if (Next == null || Next.When > Time || Next.Seq >= Limit)
        break;
      Queue.poll();
      try {
        Next.Task.run();
      } catch (RuntimeException Failed) {
        Failed.printStackTrace();
      }
    }
    Rearm();
  }

  @Override
  public boolean post(Runnable Task) {
    return postDelayed(Task, 0);
  }

  @Override
  public boolean postDelayed(Runnable Task, long DelayMillis) {
    Queue.add(new Entry(Now() + Math.max(0, DelayMillis), Seq++, Task));
    Rearm();
    return true;
  }

  @Override
  public void removeCallbacks(Runnable Task) {
    Queue.removeIf(E -> E.Task == Task);
    Rearm();
  }
}
