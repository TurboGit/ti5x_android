/*
    ti5x desktop -- settings tests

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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.io.File;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.prefs.Preferences;
import javax.swing.SwingUtilities;

import net.obry.ti5x.engine.UiState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsTest {
  /* on a throwaway preferences node, not the user's */

  private Preferences Node;
  private Settings Prefs;

  @BeforeEach
  void SetUp() {
    Node = Preferences.userRoot().node("ti5x-test-" + UUID.randomUUID());
    Prefs = new Settings(Node);
  }

  @AfterEach
  void TearDown() throws Exception {
    Node.removeNode();
    System.clearProperty("ti5x.browser");
  }

  @Test
  void Defaults() {
    assertFalse(Prefs.ClickSound(), "no key click by default");
    assertEquals(Settings.BrowserAuto, Prefs.HelpBrowser());
    assertNull(Prefs.HelpBrowserChoice());
    assertEquals(100, Prefs.FaceScale());
    assertEquals(new Dimension(FacePanel.BaseWidth, FacePanel.BaseHeight), Prefs.FaceSize());
    assertEquals("", Prefs.DataDir());
    assertEquals(Settings.DefaultDataDir(), Prefs.DataDirFile());
  }

  @Test
  void Kept() {
    Prefs.SetClickSound(true);
    Prefs.SetHelpBrowser(" firefox ");
    Prefs.SetFaceScale(150);
    Prefs.SetDataDir("/tmp/ti5x-elsewhere");
    final Settings Again = new Settings(Node);
    assertTrue(Again.ClickSound());
    assertEquals("firefox", Again.HelpBrowserChoice());
    assertEquals(150, Again.FaceScale());
    assertEquals(Settings.ScaledSize(150), Again.FaceSize());
    assertEquals(new File("/tmp/ti5x-elsewhere"), Again.DataDirFile());
    assertEquals(new File("/tmp/ti5x-elsewhere"), new DesktopHost(Again.DataDirFile()).BaseDir);
    /* a size set by hand wins over the scale */
    Again.SetFaceSize(new Dimension(500, 900));
    assertEquals(new Dimension(500, 900), new Settings(Node).FaceSize());
    /* blank is the automatic choice */
    Again.SetHelpBrowser("  ");
    assertEquals(Settings.BrowserAuto, Again.HelpBrowser());
  }

  @Test
  void PropertyWins() {
    Prefs.SetHelpBrowser("firefox");
    System.setProperty("ti5x.browser", "default");
    assertEquals("default", Prefs.HelpBrowserChoice());
  }

  @Test
  void HelpUsesTheSetting(@TempDir Path Dir) throws Exception {
    final List<List<String>> Started = new ArrayList<>();
    final AtomicReference<URI> Browsed = new AtomicReference<>();
    final HelpViewer.Launcher L = new HelpViewer.Launcher() {
      public java.util.function.BooleanSupplier Start(List<String> Command) {
        Started.add(Command);
        return () -> false; /* closed at once: each help starts a browser */
      }

      public boolean Browse(URI Page) {
        Browsed.set(Page);
        return true;
      }
    };
    final HelpViewer Help = new HelpViewer
       (
          Dir.toFile(), () -> new Rectangle(0, 0, 393, 725), L,
          Name -> "/usr/bin/" + Name, () -> Prefs.HelpBrowserChoice()
       );
    Prefs.SetHelpBrowser(Settings.BrowserDefault);
    Help.Show("index.html", new byte[0]);
    assertTrue(Started.isEmpty());
    assertTrue(Browsed.get() != null);
    /* changed while running: used at the next help */
    Prefs.SetHelpBrowser(Settings.BrowserFirefox);
    Help.Show("index.html", new byte[0]);
    assertEquals("/usr/bin/firefox", Started.get(0).get(0));
  }

  @Test
  void ClickOnlyWhenOn() throws Exception {
    final AtomicInteger Clicks = new AtomicInteger();
    final String[] Feedback = new String[2];
    SwingUtilities.invokeAndWait(() -> {
      final KeypadPanel Keypad = new KeypadPanel();
      Keypad.SetClick(Clicks::incrementAndGet, Prefs::ClickSound);
      final KeyboardInput Keyboard = new KeyboardInput(Keypad);
      /* a different key each time: the same key again at once is taken as
         the X11 auto-repeat (its release waits for a timer) */
      final java.util.function.IntConsumer Press = Digit -> {
        final long Now = System.currentTimeMillis();
        final int Code = KeyEvent.VK_0 + Digit;
        final char Ch = (char) ('0' + Digit);
        Keyboard.keyPressed(new KeyEvent(Keypad, KeyEvent.KEY_PRESSED, Now, 0, Code, Ch));
        Keyboard.keyReleased(new KeyEvent(Keypad, KeyEvent.KEY_RELEASED, Now, 0, Code, Ch));
      };
      Press.accept(5);
      Feedback[0] = Keypad.GetFeedback();
      Prefs.SetClickSound(true);
      Press.accept(6);
      Press.accept(7);
      Feedback[1] = Keypad.GetFeedback();
      /* the feedback of an older saved state does not turn it off or on */
      Keypad.SetFeedback(UiState.FEEDBACK_KIND_NONE);
    });
    assertEquals(2, Clicks.get(), "a click per press, only when on");
    assertEquals(UiState.FEEDBACK_KIND_NONE, Feedback[0]);
    assertEquals(UiState.FEEDBACK_KIND_CLICK, Feedback[1]);
    assertTrue(Prefs.ClickSound());
  }
}
