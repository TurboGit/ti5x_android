/*
    ti5x desktop -- main window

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

import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CountDownLatch;
import javax.imageio.ImageIO;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JFrame;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;

import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.DataFormatException;
import net.obry.ti5x.engine.KeyNames;
import net.obry.ti5x.engine.ProgramFiles;

public final class Main {
  /* the desktop calculator. Options:
       --lib FILE         load a library module (.ti5l)
       --keys SCRIPT      press these keys at start (KeyNames spellings)
       --overlay          show the key codes
       --screenshot FILE  render the face to a PNG image and exit (headless)
       --size WxH         face size for --screenshot, default 393x725 */

  private String LibFile = null;
  private String Keys = null;
  private boolean Overlay = false;
  private String Screenshot = null;
  private int ShotWidth = FacePanel.BaseWidth, ShotHeight = FacePanel.BaseHeight;

  private FacePanel Face;
  private Calculator Engine;
  private final CountDownLatch ShotDone = new CountDownLatch(1);

  private static void Usage() {
    System.err.println
       (
          "usage: ti5x-gui [--lib FILE.ti5l] [--keys SCRIPT] [--overlay]\n"
             + "                [--screenshot FILE.png [--size WxH]]"
       );
    System.exit(2);
  }

  private void ParseArgs
     (
        String[] Args
     ) {
    for (int i = 0; i < Args.length; ++i) {
      final String A = Args[i];
      final boolean HasValue = i + 1 < Args.length;
      if (A.equals("--lib") && HasValue) {
        LibFile = Args[++i];
      } else if (A.equals("--keys") && HasValue) {
        Keys = Args[++i];
      } else if (A.equals("--overlay")) {
        Overlay = true;
      } else if (A.equals("--screenshot") && HasValue) {
        Screenshot = Args[++i];
      } else if (A.equals("--size") && HasValue) {
        final String[] WH = Args[++i].split("x");
        try {
          ShotWidth = Integer.parseInt(WH[0]);
          ShotHeight = Integer.parseInt(WH[1]);
        } catch (RuntimeException Bad) {
          Usage();
        }
      } else {
        Usage();
      }
    }
  }

  private void CreateEngine() {
    Face = new FacePanel();
    final DesktopHost Host = new DesktopHost();
    Engine = new Calculator(new SwingScheduler(), Face.Display, Face.Card, Host, Host, Host);
    Host.SetEngine(Engine, Face);
    Face.Keypad.SetEngine(Engine);
    Face.Keypad.SetOverlayVisible(Overlay);
    if (LibFile != null) {
      Engine.Calc.ResetLibs();
      try (InputStream In = new FileInputStream(LibFile)) {
        ProgramFiles.Load(Engine.Calc, null, In, true, false);
      } catch (IOException | DataFormatException Failed) {
        System.err.println("ti5x-gui: " + LibFile + ": " + Failed.getMessage());
      }
    }
    if (Keys != null) {
      try {
        for (int Code : KeyNames.Parse(Keys)) {
          Engine.Keys.Press(Code);
          Engine.Keys.Release(Code);
        }
      } catch (IllegalArgumentException Bad) {
        System.err.println("ti5x-gui: " + Bad.getMessage());
      }
    }
  }

  private void TakeScreenshot() {
    /* lightweight components paint without a window, so this works headless */
    Face.setSize(ShotWidth, ShotHeight);
    Face.doLayout();
    final Timer Later = new Timer
       (
          1500, /* let the label card slide in and running programs settle */
          Event -> {
            final BufferedImage Image =
               new BufferedImage(ShotWidth, ShotHeight, BufferedImage.TYPE_INT_ARGB);
            final Graphics2D G = Image.createGraphics();
            Face.paint(G);
            G.dispose();
            try {
              ImageIO.write(Image, "png", new File(Screenshot));
            } catch (IOException Failed) {
              System.err.println("ti5x-gui: " + Screenshot + ": " + Failed.getMessage());
              System.exit(1);
            }
            ShotDone.countDown();
          }
       );
    Later.setRepeats(false);
    Later.start();
  }

  private void ShowWindow() {
    final JFrame Frame = new JFrame("ti5x");
    Frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
    Frame.setContentPane(Face);
    final JPopupMenu Menu = new JPopupMenu();
    final JCheckBoxMenuItem ShowCodes = new JCheckBoxMenuItem("Show key codes", Overlay);
    ShowCodes.addActionListener(Event -> Face.Keypad.SetOverlayVisible(ShowCodes.isSelected()));
    Menu.add(ShowCodes);
    Face.Keypad.addMouseListener(new MouseAdapter() {
      @Override
      public void mousePressed(MouseEvent E) {
        if (E.isPopupTrigger()) {
          Menu.show(E.getComponent(), E.getX(), E.getY());
        }
      }

      @Override
      public void mouseReleased(MouseEvent E) {
        if (E.isPopupTrigger()) {
          Menu.show(E.getComponent(), E.getX(), E.getY());
        }
      }
    });
    Frame.pack();
    Frame.setLocationByPlatform(true);
    Frame.setVisible(true);
  }

  public static void main
     (
        String[] Args
     ) {
    final Main App = new Main();
    App.ParseArgs(Args);
    if (App.Screenshot != null) {
      System.setProperty("java.awt.headless", "true");
    }
    SwingUtilities.invokeLater(() -> {
      App.CreateEngine();
      if (App.Screenshot != null) {
        App.TakeScreenshot();
      } else {
        App.ShowWindow();
      }
    });
    if (App.Screenshot != null) {
      /* without a window AWT may stop its event thread when idle: keep the
         JVM alive until the image is written */
      try {
        App.ShotDone.await();
      } catch (InterruptedException Stop) {
        Thread.currentThread().interrupt();
      }
      System.exit(0);
    }
  }
}
