/*
    ti5x desktop -- saved state and keyboard tests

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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;

import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.DisplaySink;
import net.obry.ti5x.engine.KeyNames;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DesktopStateTest {

  private static final class Recorder implements DisplaySink {
    String Shown = "";

    public void SetShowing(String ToShow) {
      Shown = ToShow.trim();
    }

    public void SetShowingError(String ToShow) {
      Shown = "error " + ToShow.trim();
    }

    public void SetShowingRunning(char Ch) {
      Shown = "running";
    }
  }

  private static final class Setup {
    final Recorder Disp = new Recorder();
    final KeypadPanel Keypad = new KeypadPanel();
    final Calculator Engine;
    final DesktopState Saved;

    Setup(File Dir) {
      final DesktopHost Host = new DesktopHost();
      Engine = new Calculator(new SwingScheduler(), Disp, null, Host, Host, Host);
      Host.SetEngine(Engine, null);
      Keypad.SetEngine(Engine);
      Saved = new DesktopState(Engine, Keypad, Dir);
    }

    void Keys(String Script) {
      for (int Code : KeyNames.Parse(Script)) {
        Engine.Keys.Press(Code);
        Engine.Keys.Release(Code);
      }
    }
  }

  private static <T> T OnEdt(java.util.function.Supplier<T> Task) throws Exception {
    final AtomicReference<T> Result = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> Result.set(Task.get()));
    return Result.get();
  }

  @Test
  void SaveAndRestore(@TempDir Path Dir) throws Exception {
    OnEdt(() -> {
      final Setup First = new Setup(Dir.toFile());
      First.Saved.Restore(); /* nothing saved yet */
      First.Keys("lrn 1 + 2 = r/s lrn 1 2 3 sto 05 clr 4 2");
      First.Keypad.SetOverlayVisible(true);
      First.Saved.Save(false);
      return null;
    });
    assertTrue(new File(new File(Dir.toFile(), "State"), "state.ti5s").isFile());
    final String[] Shown = OnEdt(() -> {
      final Setup Second = new Setup(Dir.toFile());
      Second.Saved.Restore();
      final String Restored = Second.Disp.Shown;
      final boolean Overlay = Second.Keypad.GetOverlayVisible();
      Second.Keys("rcl 05");
      final String Memory = Second.Disp.Shown;
      Second.Keys("rst r/s");
      return new String[] {Restored, String.valueOf(Overlay), Memory};
    });
    assertEquals("42", Shown[0].replace(".", ""));
    assertEquals("true", Shown[1]);
    assertEquals("123", Shown[2].replace(".", ""));
  }

  @Test
  void KeyboardTypesKeys(@TempDir Path Dir) throws Exception {
    final String Shown = OnEdt(() -> {
      final Setup S = new Setup(Dir.toFile());
      final KeyboardInput Keyboard = new KeyboardInput(S.Keypad);
      final Object[][] Typed =
         {
            /* key code, character, modifiers */
            {KeyEvent.VK_ESCAPE, KeyEvent.CHAR_UNDEFINED, 0},
            {KeyEvent.VK_2, '2', 0},
            {KeyEvent.VK_EQUALS, '+', KeyEvent.SHIFT_DOWN_MASK},
            {KeyEvent.VK_3, '3', 0},
            {KeyEvent.VK_MULTIPLY, '*', 0},
            {KeyEvent.VK_4, '4', 0},
            {KeyEvent.VK_ENTER, '\n', 0},
         };
      for (Object[] T : Typed) {
        final int Code = (Integer) T[0];
        final char Ch = (Character) T[1];
        final int Mods = (Integer) T[2];
        final long Now = System.currentTimeMillis();
        Keyboard.keyPressed(new KeyEvent(S.Keypad, KeyEvent.KEY_PRESSED, Now, Mods, Code, Ch));
        assertTrue(S.Keypad.GetSelectedButton() > 0, "button shown pressed");
        Keyboard.keyReleased(new KeyEvent(S.Keypad, KeyEvent.KEY_RELEASED, Now, Mods, Code, Ch));
      }
      return S.Disp.Shown;
    });
    /* 2 + 3 × 4 = 14 with the algebraic hierarchy */
    assertEquals("14", Shown.replace(".", ""));
  }
}
