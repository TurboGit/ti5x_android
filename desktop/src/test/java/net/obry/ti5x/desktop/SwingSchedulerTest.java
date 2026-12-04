/*
    ti5x desktop -- scheduler test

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.DisplaySink;
import net.obry.ti5x.engine.KeyNames;
import org.junit.jupiter.api.Test;

class SwingSchedulerTest {

  private static void OnEdtLater
     (
        int DelayMillis,
        Runnable Task
     ) {
    final Timer T = new Timer(DelayMillis, Event -> Task.run());
    T.setRepeats(false);
    T.start();
  }

  @Test
  void SamePostingOrder() throws Exception {
    final List<Integer> Order = new ArrayList<>();
    final CountDownLatch Done = new CountDownLatch(1);
    SwingUtilities.invokeLater(() -> {
      final SwingScheduler Sched = new SwingScheduler();
      for (int i = 0; i < 20; ++i) {
        final int N = i;
        Sched.post(() -> Order.add(N));
      }
      Sched.postDelayed(Done::countDown, 50);
    });
    assertTrue(Done.await(5, TimeUnit.SECONDS));
    for (int i = 0; i < 20; ++i) {
      assertEquals(i, Order.get(i));
    }
  }

  @Test
  void EventsRunWhileTaskRepostsItself() throws Exception {
    /* a running program posts itself again and again: the event thread must
       still handle the user input in between */
    final CountDownLatch InputHandled = new CountDownLatch(1);
    final AtomicBoolean Stop = new AtomicBoolean(false);
    SwingUtilities.invokeLater(() -> {
      final SwingScheduler Sched = new SwingScheduler();
      final Runnable[] Loop = new Runnable[1];
      Loop[0] = () -> {
        if (!Stop.get()) {
          Sched.post(Loop[0]);
        }
      };
      Sched.post(Loop[0]);
      SwingUtilities.invokeLater(InputHandled::countDown);
    });
    final boolean Handled = InputHandled.await(5, TimeUnit.SECONDS);
    Stop.set(true);
    assertTrue(Handled, "the event thread is starved by the running task");
  }

  @Test
  void RunStopProgram() throws Exception {
    /* + 1 = RST loops forever, R/S pressed while it runs stops it */
    final AtomicReference<Calculator> Engine = new AtomicReference<>();
    final CountDownLatch Stopped = new CountDownLatch(1);
    final AtomicBoolean WasRunning = new AtomicBoolean(false);
    SwingUtilities.invokeLater(() -> {
      final DesktopHost Host = new DesktopHost();
      final DisplaySink Disp = new DisplaySink() {
        public void SetShowing(String ToShow) {
        }

        public void SetShowingError(String ToShow) {
        }

        public void SetShowingRunning(char Ch) {
        }
      };
      final Calculator E = new Calculator(new SwingScheduler(), Disp, null, Host, Host, Host);
      Engine.set(E);
      for (int Code : KeyNames.Parse("lrn + 1 = rst lrn rst r/s")) {
        E.Keys.Press(Code);
        E.Keys.Release(Code);
      }
      OnEdtLater(300, () -> {
        WasRunning.set(E.Calc.TaskRunning);
        for (int Code : KeyNames.Parse("r/s")) {
          E.Keys.Press(Code);
          E.Keys.Release(Code);
        }
        OnEdtLater(300, () -> {
          if (!E.Calc.TaskRunning) {
            Stopped.countDown();
          }
        });
      });
    });
    final boolean HasStopped = Stopped.await(10, TimeUnit.SECONDS);
    assertTrue(WasRunning.get(), "the program did not run");
    assertTrue(HasStopped, "R/S did not stop the program");
    final AtomicReference<Boolean> Running = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> Running.set(Engine.get().Calc.TaskRunning));
    assertFalse(Running.get());
  }
}
