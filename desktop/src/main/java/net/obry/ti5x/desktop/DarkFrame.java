/*
    ti5x desktop -- dark window frame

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

import java.awt.Color;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JRootPane;
import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.plaf.metal.MetalRootPaneUI;

import net.obry.ti5x.face.Colors;

final class DarkFrame {
  /* a dark title bar, as the calculator. The system draws the title bar: on
     GNOME (51) the frames of X11 windows, as Java's, follow only the system
     Light/Dark style and ignore a window's request for the dark variant. So
     on GNU/Linux the window has no system frame and Swing draws it: the
     window decorations of the Metal look (title, minimize/maximize/close,
     move, resize from the edges, double-click to maximize) with a dark
     theme, while the rest of ti5x keeps the system look. Windows keeps its
     own frame. */

  private DarkFrame() {
  }

  static final Color Back = new Color(Colors.Dark);
  static final Color Text = new Color(Colors.White);
  static final Color Edge = new Color(Colors.ButtonBrown);

  private static final class Theme extends DefaultMetalTheme {
    /* the colours of the calculator for the title bar and the frame border */
    private static final ColorUIResource Dark = new ColorUIResource(Back);
    private static final ColorUIResource Light = new ColorUIResource(Text);
    private static final ColorUIResource Brown = new ColorUIResource(Edge);
    private static final ColorUIResource Grey = new ColorUIResource(0x8a8775);

    @Override
    public String getName() {
      return "ti5x";
    }

    @Override
    public ColorUIResource getWindowTitleBackground() {
      return Dark;
    }

    @Override
    public ColorUIResource getWindowTitleForeground() {
      return Light;
    }

    @Override
    public ColorUIResource getWindowTitleInactiveBackground() {
      return Dark;
    }

    @Override
    public ColorUIResource getWindowTitleInactiveForeground() {
      return Grey;
    }

    /* the frame border and the title bar buttons */
    @Override
    protected ColorUIResource getPrimary1() {
      return Brown;
    }

    @Override
    protected ColorUIResource getPrimary2() {
      return Brown;
    }

    @Override
    protected ColorUIResource getPrimary3() {
      return Dark;
    }

    @Override
    protected ColorUIResource getSecondary1() {
      return Brown;
    }

    @Override
    protected ColorUIResource getSecondary2() {
      return Dark;
    }

    @Override
    protected ColorUIResource getSecondary3() {
      return Dark;
    }

    @Override
    public ColorUIResource getControlTextColor() {
      return Light;
    }

    /* the grip dots of the title bar and the frame border: barely visible,
       the bar stays plain dark */
    private static final ColorUIResource Subtle = new ColorUIResource(0x2b2523);

    @Override
    public ColorUIResource getPrimaryControlHighlight() {
      return Dark;
    }

    @Override
    public ColorUIResource getPrimaryControlDarkShadow() {
      return Subtle;
    }

    @Override
    public ColorUIResource getControlHighlight() {
      return Dark;
    }

    @Override
    public ColorUIResource getControlDarkShadow() {
      return Subtle;
    }
  }

  private static boolean Installed = false;

  static boolean Wanted() {
    /* GNU/Linux (and the other X11 systems), not Windows nor macOS */
    final String Os = System.getProperty("os.name", "");
    return !Os.startsWith("Windows") && !Os.startsWith("Mac")
       && !java.awt.GraphicsEnvironment.isHeadless();
  }

  private static void Install() {
    /* the Metal pieces the window decorations need, with the dark theme,
       added to the defaults of the current (system) look */
    if (Installed)
      return;
    Installed = true;
    MetalLookAndFeel.setCurrentTheme(new Theme());
    final UIDefaults Metal = new MetalLookAndFeel().getDefaults();
    for (Map.Entry<Object, Object> E : Metal.entrySet()) {
      final String Key = String.valueOf(E.getKey());
      if (Key.startsWith("RootPane.") || Key.startsWith("InternalFrame.")
         || Key.equals("TitlePane.font") || Key.startsWith("activeCaption")
         || Key.startsWith("inactiveCaption")) {
        UIManager.put(E.getKey(), Metal.get(E.getKey()));
      }
    }
  }

  static void Apply
     (
        JFrame F
     ) {
    /* before the window is shown */
    if (!Wanted() || F.isDisplayable())
      return;
    Install();
    F.setUndecorated(true);
    F.getRootPane().setUI(new MetalRootPaneUI());
    F.getRootPane().setWindowDecorationStyle(JRootPane.FRAME);
    HideButtons(F.getRootPane());
  }

  private static void HideButtons
     (
        java.awt.Container C
     ) {
    /* only the close button in the title bar, no minimize nor maximize. The
       title bar shows them again when the window changes state, so they are
       hidden again. */
    for (java.awt.Component X : C.getComponents()) {
      if (X instanceof javax.swing.AbstractButton && !IsClose((javax.swing.AbstractButton) X)) {
        X.setVisible(false);
        X.addComponentListener(new java.awt.event.ComponentAdapter() {
          @Override
          public void componentShown(java.awt.event.ComponentEvent E) {
            E.getComponent().setVisible(false);
          }
        });
      } else if (X instanceof java.awt.Container && X != ((JRootPane) Root(C)).getContentPane()) {
        HideButtons((java.awt.Container) X);
      }
    }
  }

  private static boolean IsClose
     (
        javax.swing.AbstractButton B
     ) {
    /* the close button of the Metal title bar runs its CloseAction */
    return B.getAction() != null && B.getAction().getClass().getSimpleName().contains("Close");
  }

  private static java.awt.Container Root
     (
        java.awt.Container C
     ) {
    return C instanceof JRootPane ? C : javax.swing.SwingUtilities.getRootPane(C);
  }
}
