/*
    ti5x desktop -- preferences dialog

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

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

final class PreferencesDialog extends JDialog {
  /* File > Preferences: the key click, the help browser, the calculator
     size and the data folder (see Settings). The click and the browser apply
     at once, the size when OK is pressed, the data folder at the next start. */

  private final Settings Prefs;
  private final IntConsumer ApplyScale; /* resizes the calculator window */
  private final JCheckBox Click = new JCheckBox("Key click");
  private final JRadioButton Auto = new JRadioButton("Automatic (a browser window beside the calculator)");
  private final JRadioButton Default = new JRadioButton("Default browser");
  private final JRadioButton Firefox = new JRadioButton("Firefox");
  private final JRadioButton Command = new JRadioButton("Command:");
  private final JTextField CommandField = new JTextField(20);
  private final JComboBox<String> Size = new JComboBox<>();
  private final JTextField DataField = new JTextField(28);
  private final JLabel DataNote = new JLabel("Used at the next start.");
  private final String DataAtStart;

  PreferencesDialog
     (
        JFrame Owner,
        Settings Prefs,
        File DataInUse, /* the data folder of this run */
        IntConsumer ApplyScale
     ) {
    super(Owner, "Preferences", true);
    this.Prefs = Prefs;
    this.ApplyScale = ApplyScale;
    DataAtStart = DataInUse.getPath();

    final JPanel Form = new JPanel(new GridBagLayout());
    Form.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
    int Row = 0;

    Click.setSelected(Prefs.ClickSound());
    Add(Form, Row++, null, Click);

    final ButtonGroup Browsers = new ButtonGroup();
    final JPanel BrowserPanel = new JPanel(new GridBagLayout());
    int B = 0;
    for (JRadioButton R : new JRadioButton[] {Auto, Default, Firefox}) {
      Browsers.add(R);
      AddLeft(BrowserPanel, B++, R);
    }
    Browsers.add(Command);
    final JPanel CommandRow = new JPanel(new BorderLayout(6, 0));
    CommandRow.add(Command, BorderLayout.WEST);
    CommandRow.add(CommandField, BorderLayout.CENTER);
    AddLeft(BrowserPanel, B, CommandRow);
    final String Browser = Prefs.HelpBrowser();
    if (Browser.equals(Settings.BrowserAuto)) {
      Auto.setSelected(true);
    } else if (Browser.equals(Settings.BrowserDefault)) {
      Default.setSelected(true);
    } else if (Browser.equals(Settings.BrowserFirefox)) {
      Firefox.setSelected(true);
    } else {
      Command.setSelected(true);
      CommandField.setText(Browser);
    }
    CommandField.setEnabled(Command.isSelected());
    for (JRadioButton R : new JRadioButton[] {Auto, Default, Firefox, Command}) {
      R.addActionListener(Event -> CommandField.setEnabled(Command.isSelected()));
    }
    Add(Form, Row++, "Help browser:", BrowserPanel);

    for (int Scale : Settings.Scales) {
      Size.addItem(Scale + "%");
    }
    Size.setSelectedItem(Prefs.FaceScale() + "%");
    final JPanel SizeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    SizeRow.add(Size);
    Add(Form, Row++, "Calculator size:", SizeRow);

    DataField.setText(Prefs.DataDir().isEmpty() ? Settings.DefaultDataDir().getPath() : Prefs.DataDir());
    final JButton Browse = new JButton("Browse…");
    Browse.addActionListener(Event -> BrowseData());
    final JButton DefaultData = new JButton("Default");
    DefaultData.addActionListener(Event -> DataField.setText(Settings.DefaultDataDir().getPath()));
    final JPanel DataRow = new JPanel(new BorderLayout(6, 0));
    DataRow.add(DataField, BorderLayout.CENTER);
    final JPanel DataButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    DataButtons.add(Browse);
    DataButtons.add(DefaultData);
    DataRow.add(DataButtons, BorderLayout.EAST);
    DataRow.add(DataNote, BorderLayout.SOUTH);
    DataField.getDocument().addDocumentListener(new DocumentListener() {
      public void insertUpdate(DocumentEvent E) {
        UpdateNote();
      }

      public void removeUpdate(DocumentEvent E) {
        UpdateNote();
      }

      public void changedUpdate(DocumentEvent E) {
        UpdateNote();
      }
    });
    UpdateNote();
    Add(Form, Row++, "Data folder:", DataRow);

    final JButton Ok = new JButton("OK");
    final JButton Cancel = new JButton("Cancel");
    Ok.addActionListener(Event -> {
      Apply();
      dispose();
    });
    Cancel.addActionListener(Event -> dispose());
    final JPanel Buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    Buttons.add(Cancel);
    Buttons.add(Ok);
    getRootPane().setDefaultButton(Ok);

    getContentPane().add(Form, BorderLayout.CENTER);
    getContentPane().add(Buttons, BorderLayout.SOUTH);
    pack();
    setLocationRelativeTo(Owner);
  }

  private static void Add
     (
        JPanel Form,
        int Row,
        String Label, /* null for none */
        JComponent Field
     ) {
    final GridBagConstraints C = new GridBagConstraints();
    C.gridy = Row;
    C.insets = new Insets(4, 4, 8, 4);
    C.anchor = GridBagConstraints.NORTHWEST;
    if (Label != null) {
      C.gridx = 0;
      Form.add(new JLabel(Label), C);
    }
    C.gridx = 1;
    C.weightx = 1.0;
    C.fill = GridBagConstraints.HORIZONTAL;
    Form.add(Field, C);
  }

  private static void AddLeft
     (
        JPanel Panel,
        int Row,
        JComponent Field
     ) {
    final GridBagConstraints C = new GridBagConstraints();
    C.gridx = 0;
    C.gridy = Row;
    C.weightx = 1.0;
    C.anchor = GridBagConstraints.WEST;
    C.fill = GridBagConstraints.HORIZONTAL;
    Panel.add(Field, C);
  }

  private void UpdateNote() {
    DataNote.setVisible(!new File(DataField.getText().trim()).getPath().equals(DataAtStart));
  }

  private void BrowseData() {
    /* the native AWT dialog cannot choose folders on all systems */
    final JFileChooser Chooser = new JFileChooser(DataField.getText().trim());
    Chooser.setDialogTitle("Data folder");
    Chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
    if (Chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
      DataField.setText(Chooser.getSelectedFile().getPath());
    }
  }

  private void Apply() {
    Prefs.SetClickSound(Click.isSelected());
    Prefs.SetHelpBrowser
       (
          Auto.isSelected() ? Settings.BrowserAuto
             : Default.isSelected() ? Settings.BrowserDefault
             : Firefox.isSelected() ? Settings.BrowserFirefox
             : CommandField.getText()
       );
    final String Data = DataField.getText().trim();
    Prefs.SetDataDir(Data.isEmpty() || new File(Data).equals(Settings.DefaultDataDir()) ? "" : Data);
    final int Scale = Integer.parseInt(((String) Size.getSelectedItem()).replace("%", ""));
    if (Scale != Prefs.FaceScale()) {
      Prefs.SetFaceScale(Scale);
      ApplyScale.accept(Scale);
    }
  }
}
