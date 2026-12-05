/*
    ti5x desktop -- label card editor of the user program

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
import java.awt.Color;
import java.awt.FileDialog;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import net.obry.ti5x.engine.CardDef;
import net.obry.ti5x.engine.CardMarkup;
import net.obry.ti5x.engine.State;

final class CardEditorDialog extends JDialog {
  /* creates or edits the label card of the user program (bank 0), as the
     app's CardEditor: the card is saved as Card/inapp.png with its source in
     Card/inapp.xml, and kept in Bank[0] so that it is shown on the calculator
     and saved with the program. Any Card/*.png can also be selected. */

  private final DesktopState Saved;
  private final State Calc;
  private final LastDirs Dirs;
  private final Consumer<String> Message; /* the status messages of the main window */
  private final JLabel Preview = new JLabel();
  private final JLabel Note =
     new JLabel("This card can’t be edited. Fill the fields to make a new one.");
  private final JLabel IdError =
     new JLabel("Two letters, a dash and two digits (e.g. ML-12)");
  /* the blank TI card the labels are written on */
  private final JRadioButton UserStyle = new JRadioButton("Tan", true);
  private final JRadioButton WhiteStyle = new JRadioButton("White");
  private final JTextField TitleField = new HintField("Title", 30);
  private final JTextField IdField = new HintField("Id (ML-12)", 6);
  private final JTextField[] PrimeFields = new JTextField[CardDef.NrCells];
  private final JTextField[] BaseFields = new JTextField[CardDef.NrCells];
  private boolean Filling = false; /* setting the fields, don't update the preview */
  private JTextField LastLabelField; /* where the Insert palette inserts */

  private static final class HintField extends JTextField {
    /* a text field showing a hint when empty, as the app's EditText */
    private final String Hint;

    HintField(String Hint, int Columns) {
      super(Columns);
      this.Hint = Hint;
    }

    @Override
    protected void paintComponent(Graphics G) {
      super.paintComponent(G);
      if (getText().isEmpty()) {
        final Graphics2D G2 = (Graphics2D) G.create();
        G2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        G2.setColor(Color.GRAY);
        G2.setFont(getFont());
        final java.awt.Insets In = getInsets();
        G2.drawString(Hint, In.left + 2, In.top + G2.getFontMetrics().getAscent());
        G2.dispose();
      }
    }
  }

  private static final class IdFilter extends DocumentFilter {
    /* capitals, at most 5 characters, as the app's InputFilters */
    private static final int MaxLength = 5;

    private String Fit(FilterBypass Fb, String Text, int Replaced) {
      if (Text == null)
        return null;
      final int Room = MaxLength - (Fb.getDocument().getLength() - Replaced);
      final String Upper = Text.toUpperCase(Locale.US);
      return Room <= 0 ? "" : Upper.length() > Room ? Upper.substring(0, Room) : Upper;
    }

    @Override
    public void insertString(FilterBypass Fb, int Offset, String Text, AttributeSet A) throws BadLocationException {
      super.insertString(Fb, Offset, Fit(Fb, Text, 0), A);
    }

    @Override
    public void replace(FilterBypass Fb, int Offset, int Length, String Text, AttributeSet A) throws BadLocationException {
      super.replace(Fb, Offset, Length, Fit(Fb, Text, Length), A);
    }
  }

  CardEditorDialog
     (
        JFrame Owner,
        DesktopState Saved,
        State Calc,
        Consumer<String> Message
     ) {
    super(Owner, "Label Card", false);
    this.Saved = Saved;
    this.Calc = Calc;
    this.Message = Message;
    Dirs = new LastDirs(java.util.prefs.Preferences.userNodeForPackage(CardEditorDialog.class), Saved.BaseDir);
    ((AbstractDocument) IdField.getDocument()).setDocumentFilter(new IdFilter());

    final DocumentListener Changed = new DocumentListener() {
      private void Update() {
        if (!Filling) {
          IdError.setVisible(false);
          UpdatePreview();
        }
      }

      public void insertUpdate(DocumentEvent E) {
        Update();
      }

      public void removeUpdate(DocumentEvent E) {
        Update();
      }

      public void changedUpdate(DocumentEvent E) {
        Update();
      }
    };

    final JPanel Content = new JPanel();
    Content.setLayout(new BoxLayout(Content, BoxLayout.Y_AXIS));
    Content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

    Preview.setAlignmentX(LEFT_ALIGNMENT);
    Content.add(Preview);
    Note.setAlignmentX(LEFT_ALIGNMENT);
    Note.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
    Content.add(Note);
    Content.add(Box.createVerticalStrut(8));

    final ButtonGroup Styles = new ButtonGroup();
    Styles.add(UserStyle);
    Styles.add(WhiteStyle);
    final JPanel StyleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    StyleRow.add(new JLabel("Card:  "));
    StyleRow.add(UserStyle);
    StyleRow.add(WhiteStyle);
    StyleRow.setAlignmentX(LEFT_ALIGNMENT);
    Content.add(StyleRow);
    final ActionListener StyleChanged = Event -> {
      if (!Filling) {
        UpdatePreview();
      }
    };
    UserStyle.addActionListener(StyleChanged);
    WhiteStyle.addActionListener(StyleChanged);
    Content.add(Box.createVerticalStrut(8));

    final JPanel TitleRow = new JPanel(new BorderLayout(8, 0));
    TitleRow.add(TitleField, BorderLayout.CENTER);
    TitleRow.add(IdField, BorderLayout.EAST);
    TitleRow.setAlignmentX(LEFT_ALIGNMENT);
    Content.add(TitleRow);
    IdError.setForeground(new Color(0xB00020)); /* the Material error colour */
    IdError.setAlignmentX(LEFT_ALIGNMENT);
    Content.add(IdError);
    Content.add(Box.createVerticalStrut(8));

    final String[] Keys = {"A", "B", "C", "D", "E"};
    final JPanel PrimeRow = new JPanel(new GridLayout(1, 0, 8, 0));
    final JPanel BaseRow = new JPanel(new GridLayout(1, 0, 8, 0));
    for (int i = 0; i < CardDef.NrCells; ++i) {
      PrimeFields[i] = new HintField(Keys[i] + "'", 6);
      BaseFields[i] = new HintField(Keys[i], 6);
      PrimeRow.add(PrimeFields[i]);
      BaseRow.add(BaseFields[i]);
    }
    PrimeRow.setAlignmentX(LEFT_ALIGNMENT);
    BaseRow.setAlignmentX(LEFT_ALIGNMENT);
    Content.add(PrimeRow);
    Content.add(Box.createVerticalStrut(8));
    Content.add(BaseRow);
    Content.add(Box.createVerticalStrut(12));

    TitleField.getDocument().addDocumentListener(Changed);
    IdField.getDocument().addDocumentListener(Changed);
    for (int i = 0; i < CardDef.NrCells; ++i) {
      PrimeFields[i].getDocument().addDocumentListener(Changed);
      BaseFields[i].getDocument().addDocumentListener(Changed);
    }

    /* the Insert palette: the util/rendercard items, inserted in the label
       field that had the focus last (not the id, which is plain) */
    final java.awt.event.FocusAdapter Track = new java.awt.event.FocusAdapter() {
      @Override
      public void focusGained(java.awt.event.FocusEvent E) {
        LastLabelField = (JTextField) E.getComponent();
      }
    };
    TitleField.addFocusListener(Track);
    for (int i = 0; i < CardDef.NrCells; ++i) {
      PrimeFields[i].addFocusListener(Track);
      BaseFields[i].addFocusListener(Track);
    }
    LastLabelField = TitleField;

    final JButton Insert = new JButton("Insert…");
    Insert.setToolTipText("Insert a symbol or a format (as util/rendercard)");
    final javax.swing.JPopupMenu Palette = new javax.swing.JPopupMenu();
    final JPanel Grid = new JPanel(new GridLayout(0, 10, 2, 2));
    Grid.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
    for (CardMarkup.Item It : CardMarkup.Palette) {
      final JButton B = new JButton(It.Label);
      B.setMargin(new java.awt.Insets(2, 2, 2, 2));
      B.setFocusable(false); /* keep the selection of the field */
      B.setToolTipText(It.Wraps ? "<" + It.Tag + ">…</" + It.Tag + ">" : "<" + It.Tag + "/>");
      B.addActionListener(Event -> {
        Palette.setVisible(false);
        InsertItem(It);
      });
      Grid.add(B);
    }
    Palette.add(Grid);
    Insert.addActionListener(Event -> Palette.show(Insert, 0, Insert.getHeight()));

    final JButton New = new JButton("New");
    final JButton Select = new JButton("Select…");
    final JButton Remove = new JButton("Remove");
    final JButton Save = new JButton("Save");
    New.addActionListener(Event -> {
      SetFields(new CardDef());
      UpdatePreview();
    });
    Select.addActionListener(Event -> SelectCard());
    Remove.addActionListener(Event -> {
      Saved.RemoveCard();
      Message.accept("Card removed.");
      dispose();
    });
    Save.addActionListener(Event -> SaveCard());
    final JPanel Buttons = new JPanel(new GridLayout(1, 0, 8, 0));
    Buttons.add(Insert);
    Buttons.add(New);
    Buttons.add(Select);
    Buttons.add(Remove);
    Buttons.add(Save);
    Buttons.setAlignmentX(LEFT_ALIGNMENT);
    Content.add(Buttons);
    getRootPane().setDefaultButton(Save);

    setContentPane(Content);
    Load();
    pack();
    setResizable(false);
    setLocationRelativeTo(Owner);
  }

  static void Insert
     (
        JTextField Field,
        CardMarkup.Item It
     ) {
    /* inserts the item at the caret; a format goes around the selection */
    final int Start = Field.getSelectionStart(), End = Field.getSelectionEnd();
    final String Selected = Field.getText().substring(Start, End);
    final String Text = Field.getText();
    Field.setText(Text.substring(0, Start) + It.Markup(Selected) + Text.substring(End));
    Field.setCaretPosition(Start + It.CaretOffset(Selected));
  }

  private void InsertItem
     (
        CardMarkup.Item It
     ) {
    Insert(LastLabelField, It);
    LastLabelField.requestFocusInWindow();
  }

  private void Load() {
    /* edit the current user program card if it was made by a card editor */
    final State.ProgBank Bank = Calc.Bank[0];
    final CardDef Current = CardDef.Parse(Bank.CardSource);
    IdError.setVisible(false);
    if (Current != null) {
      SetFields(Current);
      UpdatePreview();
    } else if (Bank.Card != null) {
      /* only the image is known, show it until a field is changed */
      BufferedImage Image = null;
      try {
        Image = ImageIO.read(new ByteArrayInputStream(Bank.Card));
      } catch (IOException Failed) {
        Image = null;
      }
      if (Image != null) {
        Preview.setIcon(new ImageIcon(Image));
        Note.setVisible(true);
      } else {
        UpdatePreview();
      }
    } else {
      UpdatePreview();
    }
  }

  private void SetFields
     (
        CardDef Def
     ) {
    Filling = true;
    (Def.CardStyle == CardDef.Style.WHITE ? WhiteStyle : UserStyle).setSelected(true);
    TitleField.setText(Def.Title);
    IdField.setText(Def.Id);
    IdError.setVisible(false);
    for (int i = 0; i < CardDef.NrCells; ++i) {
      PrimeFields[i].setText(Def.Prime[i]);
      BaseFields[i].setText(Def.Base[i]);
    }
    Filling = false;
  }

  CardDef GetFields() {
    final CardDef Def = new CardDef();
    Def.CardStyle = WhiteStyle.isSelected() ? CardDef.Style.WHITE : CardDef.Style.USER;
    Def.Title = TitleField.getText().trim();
    Def.Id = IdField.getText().trim();
    for (int i = 0; i < CardDef.NrCells; ++i) {
      Def.Prime[i] = PrimeFields[i].getText().trim();
      Def.Base[i] = BaseFields[i].getText().trim();
    }
    return Def;
  }

  private void UpdatePreview() {
    Note.setVisible(false);
    Preview.setIcon(new ImageIcon(DesktopState.RenderCard(GetFields())));
  }

  private void SaveCard() {
    final CardDef Def = GetFields();
    if (!CardDef.ValidId(Def.Id)) {
      IdError.setVisible(true);
      IdField.requestFocusInWindow();
      pack();
      return;
    }
    final String Name = DesktopState.CardDir + "/" + DesktopState.InAppCard + DesktopState.CardImageExt;
    try {
      Saved.SaveUserCard(Def);
      Message.accept("Card saved as “" + Name + "”.");
    } catch (IOException Failed) {
      Message.accept("Couldn’t save the card file “" + Name + "”, the card is only kept with the program.");
    }
    dispose();
  }

  private void SelectCard() {
    final FileDialog Dialog = new FileDialog(this, "Select a card", FileDialog.LOAD);
    Dialog.setDirectory(Dirs.Get(LastDirs.Kind.CARDS).getPath());
    Dialog.setFilenameFilter((Dir, Name) -> Name.toLowerCase(Locale.US).endsWith(DesktopState.CardImageExt));
    if (System.getProperty("os.name", "").startsWith("Windows")) {
      Dialog.setFile("*" + DesktopState.CardImageExt);
    }
    Dialog.setVisible(true);
    if (Dialog.getFile() == null)
      return;
    final File Chosen = new File(Dialog.getDirectory(), Dialog.getFile());
    Dirs.Set(LastDirs.Kind.CARDS, Chosen);
    try {
      Saved.SelectCard(Chosen);
      final String Name = Chosen.getName();
      Message.accept("Loaded card “" + Name.substring(0, Name.length() - DesktopState.CardImageExt.length()) + "”.");
      dispose();
    } catch (IOException Failed) {
      Message.accept("Couldn’t load card “" + Chosen.getName() + "”.");
    }
  }
}
