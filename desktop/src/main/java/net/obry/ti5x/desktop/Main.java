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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CountDownLatch;
import javax.imageio.ImageIO;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.DataFormatException;
import net.obry.ti5x.engine.KeyNames;
import net.obry.ti5x.engine.ProgramFiles;

public final class Main {
  /* the desktop calculator. The state is saved when the window closes and
     on Nop, and restored at start (except with --screenshot). Options:
       --lib FILE         load a library module (.ti5l), kept for the next runs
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
  private DesktopState Saved; /* null with --screenshot */
  private DesktopHost Host;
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
    Host = new DesktopHost();
    Engine = new Calculator(new SwingScheduler(), Face.Display, Face.Card, Host, Host, Host);
    Host.SetEngine(Engine, Face);
    Face.Keypad.SetEngine(Engine);
    if (Screenshot == null) {
      Saved = new DesktopState(Engine, Face.Keypad, Host.BaseDir);
      Saved.Restore();
      Engine.Keys.OnNop = () -> Saved.Save(false);
    }
    if (Overlay) {
      Face.Keypad.SetOverlayVisible(true);
    }
    if (LibFile != null) {
      if (Saved != null) {
        Saved.LoadLibrary(new File(LibFile));
      } else {
        Engine.Calc.ResetLibs();
        try (InputStream In = new FileInputStream(LibFile)) {
          ProgramFiles.Load(Engine.Calc, null, In, true, false);
        } catch (IOException | DataFormatException Failed) {
          System.err.println("ti5x-gui: " + LibFile + ": " + Failed.getMessage());
        }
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
    DarkFrame.Apply(Frame); /* a dark title bar, drawn by Swing on GNU/Linux */
    Frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    final Settings Prefs = Settings.User();
    Frame.addWindowListener(new WindowAdapter() {
      @Override
      public void windowClosing(WindowEvent E) {
        Prefs.SetFaceSize(Face.getSize()); /* restored at the next start */
      }

      @Override
      public void windowClosed(WindowEvent E) {
        Saved.Save(false);
        System.exit(0);
      }
    });
    final java.net.URL Icon = Main.class.getClassLoader().getResource("icon.png");
    if (Icon != null) {
      Frame.setIconImage(new ImageIcon(Icon).getImage());
    }
    Frame.setContentPane(Face);
    final MenuBar Menus = new MenuBar
       (
          Frame, Engine, Saved, Face.Keypad, Host.BaseDir,
          Frame::dispose /* windowClosed saves the state */
       );
    Frame.setJMenuBar(Menus.Bar);
    Engine.Keys.OnStatusChange = Menus::UpdateStatus;

    /* keyboard: the face keeps the focus, Tab is the 2nd key */
    Face.setFocusable(true);
    Face.setFocusTraversalKeysEnabled(false);
    Face.addKeyListener(new KeyboardInput(Face.Keypad));

    final JPopupMenu Menu = new JPopupMenu();
    final JCheckBoxMenuItem ShowCodes =
       new JCheckBoxMenuItem("Key Codes", Face.Keypad.GetOverlayVisible());
    ShowCodes.addActionListener(Event -> Face.Keypad.SetOverlayVisible(ShowCodes.isSelected()));
    Menu.add(ShowCodes);
    final JMenuItem Keyboard = new JMenuItem("Keyboard…");
    Keyboard.addActionListener(Event -> MenuBar.ShowKeyboardHelp(Frame));
    Menu.add(Keyboard);
    final MouseAdapter Popup = new MouseAdapter() {
      private void Check(MouseEvent E) {
        if (E.isPopupTrigger()) {
          ShowCodes.setSelected(Face.Keypad.GetOverlayVisible());
          Menu.show(E.getComponent(), E.getX(), E.getY());
        }
      }

      @Override
      public void mousePressed(MouseEvent E) {
        Face.requestFocusInWindow();
        Check(E);
      }

      @Override
      public void mouseReleased(MouseEvent E) {
        Check(E);
      }
    };
    Face.addMouseListener(Popup);
    Face.Display.addMouseListener(Popup);
    Face.Card.addMouseListener(Popup);
    Face.Keypad.addMouseListener(Popup);
    /* the key click, off unless set in the preferences */
    final ClickSound Sound = new ClickSound();
    Face.Keypad.SetClick(Sound::Play, Prefs::ClickSound);

    Face.setPreferredSize(Prefs.FaceSize());
    Frame.pack();
    Frame.setLocationByPlatform(true);
    Frame.setVisible(true);
    Face.requestFocusInWindow();

    /* the printer paper, shown from the View menu or at the first print */
    final PrinterWindow Printer = new PrinterWindow(Engine, Host.BaseDir, Frame.getIconImage());
    Printer.Place(Frame);
    Menus.SetPrinter(Printer);
    Engine.Print.OnChange = Printer::LinesChanged;

    /* help in a browser window beside the calculator, label card editor */
    final HelpViewer Help = new HelpViewer
       (
          Host.BaseDir, Frame::getBounds,
          () -> Printer.Frame.isVisible() ? Printer.Frame.getBounds() : null
       );
    final CardEditorDialog[] Editor = {null};
    final Runnable EditCard = () -> {
      if (Editor[0] != null && Editor[0].isDisplayable()) {
        Editor[0].toFront();
      } else {
        Editor[0] = new CardEditorDialog(Frame, Saved, Engine.Calc, Menus::Message);
        Editor[0].setVisible(true);
      }
    };
    Menus.SetHelp(Help, Face.Card::GetHelp, EditCard);
    Menus.SetPreferences
       (
          () -> new PreferencesDialog
             (
                Frame, Prefs, Host.BaseDir,
                Scale -> {
                  /* the calculator at this size, as a phone of that density */
                  Face.setPreferredSize(Settings.ScaledSize(Scale));
                  Frame.pack();
                  Prefs.SetFaceSize(Face.getSize());
                }
             ).setVisible(true)
       );
    Face.Card.SetActions(Menus::CardClicked, Menus::CardLongPressed);
    final JMenuItem CardItem = new JMenuItem("Label Card…");
    CardItem.addActionListener(Event -> EditCard.run());
    Menu.add(CardItem);
    DarkMenus.Popup(Menu); /* as the menus of the app */
    Menu.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
      @Override
      public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent E) {
        CardItem.setEnabled(Saved.CanEditCard());
      }

      @Override
      public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent E) {
      }

      @Override
      public void popupMenuCanceled(javax.swing.event.PopupMenuEvent E) {
      }
    });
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
      if (App.Screenshot == null) {
        /* the menus and dialogs as the other applications; the face is
           drawn by the face module and is not affected */
        try {
          UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception Ignored) {
        }
      }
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
