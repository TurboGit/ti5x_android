/*
    ti5x desktop -- menu bar and status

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

import java.awt.FileDialog;
import java.awt.Font;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Year;
import java.util.Locale;
import java.util.prefs.Preferences;
import javax.swing.Box;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;

import net.obry.ti5x.engine.BuiltinModules;
import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.Constants;
import net.obry.ti5x.engine.DataFormatException;
import net.obry.ti5x.engine.Number;
import net.obry.ti5x.engine.State;

final class MenuBar {
  /* the menu bar: the file features of the Android app menu, the key codes,
     the help, and the status (angle mode, 2nd, Inv) at the right as in the
     app action bar. A message ("Program saved: x") replaces the status for a
     few seconds, as an Android snackbar. */

  private static final String ProgramExt = BuiltinModules.ProgramExt;
  private static final String LibraryExt = BuiltinModules.LibraryExt;
  private static final String TextExt = ".txt";
  private static final int MessageDelay = 3000; /* milliseconds */

  final JMenuBar Bar = new JMenuBar();
  private final JFrame Frame;
  private final Calculator Engine;
  private final DesktopState Saved;
  private final KeypadPanel Keypad;
  private final LastDirs Dirs;
  private final Runnable Quit;
  private final JLabel Status = new JLabel();
  private final Timer MessageTimer;
  private final JCheckBoxMenuItem ShowCodes = new JCheckBoxMenuItem("Key Codes");
  private final JCheckBoxMenuItem ShowPrinter = new JCheckBoxMenuItem("Printer");
  private PrinterWindow Printer; /* null until SetPrinter */
  private HelpViewer Help; /* null until SetHelp */
  private java.util.function.Supplier<byte[]> ProgramHelp; /* the help of the selected program */
  private Runnable EditCard; /* opens the label card editor */
  private Runnable ShowPreferences; /* opens File > Preferences */
  private final JMenuItem LabelCard = new JMenuItem("Label Card…");

  MenuBar
     (
        JFrame Frame,
        Calculator Engine,
        DesktopState Saved,
        KeypadPanel Keypad,
        File BaseDir,
        Runnable Quit /* saves the state and exits */
     ) {
    this.Frame = Frame;
    this.Engine = Engine;
    this.Saved = Saved;
    this.Keypad = Keypad;
    this.Quit = Quit;
    Dirs = new LastDirs(Preferences.userNodeForPackage(MenuBar.class), BaseDir);
    MessageTimer = new Timer(MessageDelay, Event -> UpdateStatus());
    MessageTimer.setRepeats(false);

    Bar.add(FileMenu());
    Bar.add(ViewMenu());
    Bar.add(HelpMenu());
    Bar.add(Box.createHorizontalGlue());
    Status.setFont(new Font(Font.MONOSPACED, Font.PLAIN, Status.getFont().getSize()));
    Status.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 8, 0, 8));
    Bar.add(Status);
    UpdateStatus();
    Darken();
  }

  /* the menu bar dark as the calculator: the system look (GTK) ignores the
     colours of the bar and of its menus, so they get the basic Swing look;
     the drop-down menus keep the system look */

  private static final java.awt.Color DarkBack = new java.awt.Color(net.obry.ti5x.face.Colors.Dark);
  private static final java.awt.Color DarkText = new java.awt.Color(net.obry.ti5x.face.Colors.White);
  private static final java.awt.Color DarkSelected = new java.awt.Color(net.obry.ti5x.face.Colors.ButtonBrown);

  private static final class DarkMenuUI extends javax.swing.plaf.basic.BasicMenuUI {
    @Override
    protected void installDefaults() {
      super.installDefaults();
      selectionBackground = DarkSelected;
      selectionForeground = DarkText;
    }
  }

  private void Darken() {
    Bar.setUI(new javax.swing.plaf.basic.BasicMenuBarUI());
    Bar.setBackground(DarkBack);
    Bar.setOpaque(true);
    Bar.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 2, 2, 2));
    for (int i = 0; i < Bar.getMenuCount(); ++i) {
      final JMenu Menu = Bar.getMenu(i);
      if (Menu != null) {
        Menu.setUI(new DarkMenuUI());
        Menu.setBackground(DarkBack);
        Menu.setForeground(DarkText);
        Menu.setOpaque(true);
        Menu.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 8, 3, 8));
      }
    }
    Status.setForeground(DarkText);
  }

  void SetPrinter
     (
        PrinterWindow Printer
     ) {
    this.Printer = Printer;
    Printer.SetOnVisibility(() -> ShowPrinter.setSelected(Printer.IsVisible()));
  }

  void SetHelp
     (
        HelpViewer Help,
        java.util.function.Supplier<byte[]> ProgramHelp,
        Runnable EditCard
     ) {
    this.Help = Help;
    this.ProgramHelp = ProgramHelp;
    this.EditCard = EditCard;
  }

  void SetPreferences
     (
        Runnable ShowPreferences
     ) {
    this.ShowPreferences = ShowPreferences;
  }

  /* help, as the app's help icons and label card */

  private void ShowHelp
     (
        String Page,
        byte[] Html
     ) {
    try {
      if (!Help.Show(Page, Html)) {
        Error("Help", "No web browser found to show the help.\nThe page is "
           + new File(new File(Saved.BaseDir, HelpViewer.HelpDir), Page));
      }
    } catch (IOException Failed) {
      Error("Help", "Cannot show the help: " + Failed.getMessage());
    }
  }

  void ShowGeneralHelp() {
    try {
      ShowHelp("index.html", HelpViewer.GeneralHelp());
    } catch (IOException Failed) {
      Error("Help", Failed.getMessage());
    }
  }

  void ShowModuleHelp() {
    if (Engine.Calc.ModuleHelp != null) {
      ShowHelp("module.html", Engine.Calc.ModuleHelp);
    } else {
      Message("Sorry, no help available for this module");
    }
  }

  void ShowProgramHelp() {
    final byte[] Html = ProgramHelp.get();
    if (Html != null) {
      ShowHelp("program.html", Html);
    } else {
      Message("Sorry, no help available for this program");
    }
  }

  void CardClicked() {
    /* as the app's LabelCard: the program help, else the card editor of the
       user program, else no help */
    if (ProgramHelp.get() != null) {
      ShowProgramHelp();
    } else if (Saved.CanEditCard()) {
      EditCard.run();
    } else {
      Message("Sorry, no help available for this program");
    }
  }

  void CardLongPressed() {
    if (Saved.CanEditCard()) {
      EditCard.run();
    }
  }

  /* status and messages */

  static String StatusText
     (
        Calculator Engine
     ) {
    /* as Global.setStatusDisplay in the app */
    final String SP = " ";
    String StatStr = "";
    switch (Engine.Calc.CurAng) {
      case State.ANG_GRAD:
        StatStr = "Grad";
        break;
      case State.ANG_RAD:
        StatStr = "Rad ";
        break;
      default: // Degrees, do not display
        break;
    }
    StatStr = StatStr + " ";
    StatStr = StatStr + (Engine.Keys.AltState ? "2nd" : SP.repeat(3));
    StatStr = StatStr + " ";
    StatStr = StatStr + (Engine.Calc.InvState ? "Inv" : SP.repeat(3));
    /* classic mode (Op 95): the computations of the previous versions */
    if (!Number.RomMode()) {
      StatStr = StatStr + " ~";
    }
    return StatStr;
  }

  void UpdateStatus() {
    /* after each key (Keys.OnStatusChange) */
    if (!MessageTimer.isRunning()) {
      Status.setText(StatusText(Engine));
    }
  }

  void Message
     (
        String Text
     ) {
    Status.setText(Text);
    MessageTimer.restart();
  }

  private void Error
     (
        String Title,
        String Detail
     ) {
    JOptionPane.showMessageDialog(Frame, Detail, Title, JOptionPane.ERROR_MESSAGE);
  }

  /* file dialogs: the native ones (GTK on GNU/Linux, the Windows dialog) */

  private static final boolean Windows =
     System.getProperty("os.name", "").startsWith("Windows");

  private File Choose
     (
        LastDirs.Kind Kind,
        String Title,
        int Mode, /* FileDialog.LOAD or SAVE */
        String... Exts /* shown files, e.g. ".ti5p"; the first is the default */
     ) {
    final FileDialog Dialog = new FileDialog(Frame, Title, Mode);
    Dialog.setDirectory(Dirs.Get(Kind).getPath());
    /* the filter works on GNU/Linux; Windows uses the name pattern */
    Dialog.setFilenameFilter
       (
          (Dir, Name) -> {
            for (String Ext : Exts) {
              if (Name.toLowerCase(Locale.US).endsWith(Ext))
                return true;
            }
            return false;
          }
       );
    if (Windows) {
      final StringBuilder Pattern = new StringBuilder();
      for (String Ext : Exts) {
        Pattern.append(Pattern.length() > 0 ? ";" : "").append('*').append(Ext);
      }
      Dialog.setFile(Pattern.toString());
    }
    Dialog.setVisible(true);
    if (Dialog.getFile() == null)
      return null; /* cancelled */
    final File Chosen = new File(Dialog.getDirectory(), Dialog.getFile());
    Dirs.Set(Kind, Chosen);
    return Chosen;
  }

  private File ChooseToOpen
     (
        LastDirs.Kind Kind,
        String Title,
        String... Exts
     ) {
    return Choose(Kind, Title, FileDialog.LOAD, Exts);
  }

  private File ChooseToSave
     (
        LastDirs.Kind Kind,
        String Title,
        String... Exts /* the first is added when the name has no extension */
     ) {
    /* the native dialog asks before replacing the chosen file, but not the
       file with the extension added */
    final File Chosen = Choose(Kind, Title, FileDialog.SAVE, Exts);
    if (Chosen == null || Chosen.getName().contains("."))
      return Chosen;
    final File WithExt = new File(Chosen.getParentFile(), Chosen.getName() + Exts[0]);
    if
       (
          WithExt.exists()
             &&
             JOptionPane.showConfirmDialog
                (
                   Frame,
                   WithExt.getName() + " already exists. Replace it?",
                   Title,
                   JOptionPane.YES_NO_OPTION,
                   JOptionPane.WARNING_MESSAGE
                )
                != JOptionPane.YES_OPTION
       )
      return null;
    return WithExt;
  }

  /* actions */

  private void LoadProgram
     (
        InputStream From, /* null if not available */
        String Name
     ) {
    try {
      if (From == null)
        throw new DataFormatException("not available");
      Saved.LoadProgram(From, Name);
      Message("Program loaded: " + Name);
    } catch (DataFormatException Failed) {
      Error("Load Program", "Cannot load " + Name + ":\n" + Failed.getMessage());
    }
  }

  private void LoadModule
     (
        InputStream From, /* null if not available */
        String Name
     ) {
    try {
      if (From == null)
        throw new DataFormatException("not available");
      Saved.LoadModule(From, Name);
      Message("Library loaded: " + Name);
    } catch (DataFormatException Failed) {
      Error("Load Module", "Cannot load " + Name + ":\n" + Failed.getMessage());
    }
  }

  private void LoadFromFile
     (
        boolean IsLib
     ) {
    final File Chosen = IsLib
       ? ChooseToOpen(LastDirs.Kind.MODULES, "Load Module", LibraryExt)
       : ChooseToOpen(LastDirs.Kind.PROGRAMS, "Load Program", ProgramExt);
    if (Chosen == null)
      return;
    InputStream From;
    try {
      From = new FileInputStream(Chosen);
    } catch (IOException Failed) {
      From = null;
    }
    if (IsLib) {
      LoadModule(From, Chosen.getName());
    } else {
      LoadProgram(From, Chosen.getName());
    }
  }

  private void SaveProgram() {
    final File Chosen = ChooseToSave(LastDirs.Kind.PROGRAMS, "Save Program", ProgramExt);
    if (Chosen == null)
      return;
    try {
      Saved.SaveProgram(Chosen);
      Message("Program saved: " + Chosen.getName());
    } catch (IOException | RuntimeException Failed) {
      Error("Save Program", "Cannot save " + Chosen + ":\n" + Failed.getMessage());
    }
  }

  private void ExportProgram() {
    final File Chosen = ChooseToSave(LastDirs.Kind.PROGRAMS, "Export Program as Text", TextExt);
    if (Chosen == null)
      return;
    try {
      Saved.ExportProgramText(Chosen);
      Message("Program exported: " + Chosen.getName());
    } catch (IOException | RuntimeException Failed) {
      Error("Export Program", "Cannot export " + Chosen + ":\n" + Failed.getMessage());
    }
  }

  private void ImportData() {
    final File Chosen = ChooseToOpen(LastDirs.Kind.DATA, "Import Data", Constants.DataExt, TextExt);
    if (Chosen == null)
      return;
    try {
      Engine.Calc.ClearImport();
      Engine.Import.ImportData(Chosen.getAbsolutePath());
      Message("Import started: " + Chosen.getName());
    } catch (DataFormatException Failed) {
      Error("Import Data", Failed.getMessage());
    }
  }

  private void ExportData
     (
        boolean Append /* add to an existing file, as the app picker switch */
     ) {
    final File Chosen = Append
       ? ChooseToOpen(LastDirs.Kind.DATA, "Export Data (Append)", Constants.DataExt, TextExt)
       : ChooseToSave(LastDirs.Kind.DATA, "Export Data", Constants.DataExt, TextExt);
    if (Chosen == null)
      return;
    Engine.Export.Close();
    try {
      Engine.Export.Open(Chosen.getAbsolutePath(), Append, true);
      Message("Export started: " + Chosen.getName());
    } catch (RuntimeException Failed) {
      Error("Export Data", "Cannot export to " + Chosen + ":\n" + Failed.getMessage());
    }
  }

  private void About() {
    final String Version = MenuBar.class.getPackage().getImplementationVersion();
    final String ThisYear = String.valueOf(Year.now().getValue());
    JOptionPane.showMessageDialog
       (
          Frame,
          "<html><b>TI5X Calculator Emulator</b> version " + (Version != null ? Version : "(development)")
             + "<br><br>Copyright © 2011-2014 Lawrence D’Oliveiro."
             + "<br>Copyright © 2016-2018 Steven Zoppi."
             + "<br>Copyright © 2014-" + ThisYear + " Pascal Obry."
             + "<br><br>This program is free software: you can redistribute it and/or modify it"
             + "<br>under the terms of the GNU General Public License as published by the Free"
             + "<br>Software Foundation, either version 3 of the License, or (at your option)"
             + "<br>any later version."
             + "<br><br>This program is distributed in the hope that it will be useful, but"
             + "<br>WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY"
             + "<br>or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License"
             + "<br>for more details."
             + "<br><br>Source code: https://github.com/TurboGit/ti5x_android</html>",
          "About ti5x",
          JOptionPane.INFORMATION_MESSAGE,
          Frame.getIconImage() != null ? new javax.swing.ImageIcon(Frame.getIconImage()) : null
       );
  }

  /* menus */

  private static JMenuItem Item
     (
        String Text,
        java.awt.event.ActionListener Action
     ) {
    final JMenuItem Result = new JMenuItem(Text);
    Result.addActionListener(Action);
    return Result;
  }

  private JMenu FileMenu() {
    final JMenu Menu = new JMenu("File");
    Menu.setMnemonic(KeyEvent.VK_F);
    final boolean Builtins = DesktopState.HasBuiltins();

    final JMenu Programs = new JMenu("Load Program");
    for (BuiltinModules.Entry E : BuiltinModules.Programs) {
      final JMenuItem It = Item(E.Name, Event -> LoadProgram(DesktopState.Builtin(E, false), E.Name));
      It.setEnabled(Builtins);
      Programs.add(It);
    }
    Programs.addSeparator();
    final JMenuItem ProgFile = Item("From File…", Event -> LoadFromFile(false));
    ProgFile.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
    Programs.add(ProgFile);
    Menu.add(Programs);

    final JMenu Modules = new JMenu("Load Module");
    for (BuiltinModules.Entry E : BuiltinModules.Libraries) {
      final JMenuItem It = Item(E.Name, Event -> LoadModule(DesktopState.Builtin(E, true), E.Name));
      It.setEnabled(Builtins);
      if (!Builtins) {
        It.setToolTipText("not available: built without the modules");
      }
      Modules.add(It);
    }
    Modules.addSeparator();
    Modules.add(Item("From File…", Event -> LoadFromFile(true)));
    Menu.add(Modules);

    final JMenuItem Save = Item("Save Program…", Event -> SaveProgram());
    Save.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
    Menu.add(Save);
    Menu.add(Item("Export Program as Text…", Event -> ExportProgram()));
    LabelCard.addActionListener(Event -> EditCard.run());
    Menu.add(LabelCard);
    Menu.addSeparator();
    Menu.add(Item("Import Data…", Event -> ImportData()));
    Menu.add(Item("Export Data…", Event -> ExportData(false)));
    Menu.add(Item("Export Data (Append)…", Event -> ExportData(true)));
    Menu.addSeparator();
    final JMenuItem PrefsItem = Item("Preferences…", Event -> ShowPreferences.run());
    PrefsItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, InputEvent.CTRL_DOWN_MASK));
    Menu.add(PrefsItem);
    Menu.addSeparator();
    final JMenuItem QuitItem = Item("Quit", Event -> Quit.run());
    QuitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
    Menu.add(QuitItem);

    /* the app ignores its menu while a program runs */
    Menu.addMenuListener(new MenuListener() {
      @Override
      public void menuSelected(MenuEvent E) {
        final boolean Idle = !Engine.Calc.TaskRunning;
        for (int i = 0; i < Menu.getItemCount() - 1; ++i) {
          final JMenuItem It = Menu.getItem(i);
          if (It != null) {
            It.setEnabled(Idle);
          }
        }
        /* the card of the user program only (Pgm 00) */
        LabelCard.setEnabled(Saved.CanEditCard());
      }

      @Override
      public void menuDeselected(MenuEvent E) {
      }

      @Override
      public void menuCanceled(MenuEvent E) {
      }
    });
    return Menu;
  }

  private JMenu ViewMenu() {
    final JMenu Menu = new JMenu("View");
    Menu.setMnemonic(KeyEvent.VK_V);
    ShowCodes.addActionListener(Event -> Keypad.SetOverlayVisible(ShowCodes.isSelected()));
    Menu.add(ShowCodes);
    ShowPrinter.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK));
    ShowPrinter.addActionListener(Event -> {
      if (Printer != null) {
        Printer.SetVisible(ShowPrinter.isSelected());
      }
    });
    Menu.add(ShowPrinter);
    Menu.addMenuListener(new MenuListener() {
      @Override
      public void menuSelected(MenuEvent E) {
        /* also changed by the right-click menu and the printer window */
        ShowCodes.setSelected(Keypad.GetOverlayVisible());
        ShowPrinter.setSelected(Printer != null && Printer.IsVisible());
      }

      @Override
      public void menuDeselected(MenuEvent E) {
      }

      @Override
      public void menuCanceled(MenuEvent E) {
      }
    });
    return Menu;
  }

  private JMenu HelpMenu() {
    final JMenu Menu = new JMenu("Help");
    Menu.setMnemonic(KeyEvent.VK_H);
    Menu.add(Item("ti5x Help", Event -> ShowGeneralHelp()));
    Menu.add(Item("Module Help", Event -> ShowModuleHelp()));
    Menu.add(Item("Program Help", Event -> ShowProgramHelp()));
    Menu.addSeparator();
    Menu.add(Item("Keyboard…", Event -> ShowKeyboardHelp(Frame)));
    Menu.add(Item("About ti5x…", Event -> About()));
    return Menu;
  }

  static void ShowKeyboardHelp
     (
        JFrame Frame
     ) {
    final StringBuilder Text = new StringBuilder("<html><table>");
    for (String[] Line : KeyboardInput.Help) {
      Text.append("<tr><td><b>").append(Line[0]).append("</b></td><td>")
         .append(Line[1]).append("</td></tr>");
    }
    Text.append("</table></html>");
    JOptionPane.showMessageDialog(Frame, Text.toString(), "Keyboard", JOptionPane.PLAIN_MESSAGE);
  }
}
