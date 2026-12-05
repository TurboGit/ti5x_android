/*
    ti5x desktop -- PC-100C printer window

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
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.prefs.Preferences;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.WindowConstants;

import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.Printer;

final class PrinterWindow {
  /* the PC-100C printer paper, as the app's PrinterActivity: the lines
     scaled to the window width, and the Top, Clear, Tear Off, Trace and
     Bottom buttons, plus Save as Text. It follows the printing live (see
     Printer.OnChange) and opens by itself the first time something is
     printed. Closing it only hides it: the paper stays. */

  static final String PaperDir = "Paper"; /* torn off pages, as the app */
  static final int PageLines = 200; /* lines per torn off page, as the app */
  private static final int MessageDelay = 3000; /* milliseconds */

  final JFrame Frame = new JFrame("PC-100C Printer");
  private final Calculator Engine;
  private final Printer Print;
  private final File BaseDir;
  private final LastDirs Dirs;
  private final Preferences Prefs;
  private final PaperPanel Paper;
  private final JScrollPane Scroll;
  /* the buttons of the app, with its icons (res/drawable) */
  private final JButton Top = IconButton("ic_arrow_up", "▲", "Go to the top of the paper");
  private final JButton Clear = IconButton("ic_delete", "Clear", "Clear the paper");
  private final JButton TearOff = IconButton("ic_tearoff", "Tear Off", "Save the paper as a PNG image in " + PaperDir + "/");
  private final JToggleButton Trace = new JToggleButton();
  private final JButton Bottom = IconButton("ic_arrow_down", "▼", "Go to the last line");
  private final JButton SaveText = IconButton(null, "Text…", "Save the paper as text");
  /* the Material "subject" icon (lines of text) for the desktop only button */
  private static final String TextIconPath =
     "M14,17H4v2h10v-2zM20,9H4v2h16V9zM4,15h16v-2H4v2zM4,5v2h16V5H4z";
  private final JLabel Status = new JLabel(" ");
  private final Timer MessageTimer;
  private boolean OpenedOnce = false; /* auto-open only the first time */
  private Runnable OnVisibility; /* the View menu check box follows the window */

  private static JButton IconButton
     (
        String IconName, /* null for a text button */
        String Text, /* if the icon is not available */
        String Tip
     ) {
    final javax.swing.Icon Icon = IconName != null
       ? VectorIcon.Load(IconName, 24)
       : VectorIcon.FromPath(TextIconPath, 24);
    final JButton Result = Icon != null ? new JButton(Icon) : new JButton(Text);
    Result.setToolTipText(Tip);
    Result.setMargin(new java.awt.Insets(0, 0, 0, 0));
    return Result;
  }

  /* the paper */

  static BufferedImage LineImage
     (
        Printer Print,
        int Line
     ) {
    /* line Line of the paper at 1:1 (Print.PaperWidth x Print.LineHeight),
       placed as the app does: shifted right by the padding */
    final int Width = Print.PaperWidth, Height = Print.LineHeight;
    final BufferedImage Image = new BufferedImage(Width, Height, BufferedImage.TYPE_INT_RGB);
    final int[] Pixels = Print.getLineContent(Line);
    final Graphics2D G = Image.createGraphics();
    G.setColor(Color.WHITE);
    G.fillRect(0, 0, Width, Height);
    G.dispose();
    if (Pixels.length > 0) {
      final int Shown = Width - Printer.PaddingWidth;
      for (int y = 0; y < Height; ++y) {
        Image.setRGB(Printer.PaddingWidth, y, Shown, 1, Pixels, y * Width, Width);
      }
    }
    return Image;
  }

  private final class PaperPanel extends JComponent implements Scrollable {
    /* only the visible lines are drawn; their images are kept in a cache */
    private final Map<Integer, BufferedImage> Cache =
       new LinkedHashMap<Integer, BufferedImage>(256, 0.75f, true) {
         @Override
         protected boolean removeEldestEntry(Map.Entry<Integer, BufferedImage> Eldest) {
           return size() > 400;
         }
       };

    PaperPanel() {
      setOpaque(true);
      setBackground(Color.WHITE);
    }

    void ClearCache() {
      Cache.clear();
    }

    float LineHeight() {
      /* a line scaled to the width */
      return Print.LineHeight * (float) Math.max(1, getWidth()) / Print.PaperWidth;
    }

    @Override
    public Dimension getPreferredSize() {
      final int Width = getParent() != null ? getParent().getWidth() : Print.PaperWidth;
      final float LineH = Print.LineHeight * (float) Math.max(1, Width) / Print.PaperWidth;
      return new Dimension(Width, (int) Math.ceil(Print.Content.size() * LineH));
    }

    @Override
    protected void paintComponent(Graphics G) {
      final Graphics2D G2 = (Graphics2D) G.create();
      try {
        G2.setColor(Color.WHITE);
        final Rectangle Clip = G2.getClipBounds();
        G2.fill(Clip);
        G2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        final float LineH = LineHeight();
        final int First = Math.max(0, (int) (Clip.y / LineH));
        final int Last = Math.min(Print.Content.size() - 1, (int) ((Clip.y + Clip.height) / LineH));
        for (int i = First; i <= Last; ++i) {
          final int Line = i;
          final BufferedImage Image = Cache.computeIfAbsent(Line, K -> LineImage(Print, K));
          final int y0 = Math.round(i * LineH), y1 = Math.round((i + 1) * LineH);
          G2.drawImage(Image, 0, y0, getWidth(), y1 - y0, null);
        }
      } finally {
        G2.dispose();
      }
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle Visible, int Orientation, int Direction) {
      return Math.max(1, Math.round(LineHeight()));
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle Visible, int Orientation, int Direction) {
      return Math.max(1, Visible.height - Math.round(LineHeight()));
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
      return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
      return false;
    }
  }

  PrinterWindow
     (
        Calculator Engine,
        File BaseDir,
        Image Icon /* null if none */
     ) {
    this.Engine = Engine;
    this.Print = Engine.Print;
    this.BaseDir = BaseDir;
    Prefs = java.util.prefs.Preferences.userNodeForPackage(PrinterWindow.class);
    Dirs = new LastDirs(Prefs, BaseDir);
    Paper = new PaperPanel();
    Scroll = new JScrollPane(Paper, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    Scroll.getViewport().setBackground(Color.WHITE);
    Scroll.getViewport().setScrollMode(JViewport.BACKINGSTORE_SCROLL_MODE);
    MessageTimer = new Timer(MessageDelay, Event -> Status.setText(" "));
    MessageTimer.setRepeats(false);

    Top.addActionListener(Event -> ScrollTo(0));
    Bottom.addActionListener(Event -> ScrollTo(Print.Content.size() - 1));
    Clear.addActionListener(Event -> ClearPaper());
    TearOff.addActionListener(Event -> {
      try {
        Message(TearOffPaper(new File(BaseDir, PaperDir)));
      } catch (IOException Failed) {
        Message("Cannot save the paper: " + Failed.getMessage());
      }
    });
    Trace.addActionListener(Event -> {
      Engine.Calc.TracePrintActivated = Trace.isSelected();
      UpdateButtons();
    });
    SaveText.addActionListener(Event -> SaveAsText());

    /* one row of equal buttons, as the app (activity_printer.xml: an 8dp
       padding round 50dp high buttons of the same width); they shrink with
       the window */
    final JPanel Buttons = new JPanel(new java.awt.GridLayout(1, 0, 4, 0));
    Buttons.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
    Trace.setMargin(new java.awt.Insets(0, 0, 0, 0));
    Trace.setToolTipText("Print each key or step (trace)");
    for (javax.swing.AbstractButton B : new javax.swing.AbstractButton[] {Top, Clear, TearOff, Trace, Bottom, SaveText}) {
      B.setPreferredSize(new Dimension(40, 50));
      B.setMinimumSize(new Dimension(20, 50));
      Buttons.add(B);
    }
    Status.setHorizontalAlignment(SwingConstants.CENTER);
    Status.setBorder(BorderFactory.createEmptyBorder(0, 4, 4, 4));
    final JPanel South = new JPanel(new BorderLayout());
    South.add(Buttons, BorderLayout.CENTER);
    South.add(Status, BorderLayout.SOUTH);

    DarkFrame.Apply(Frame); /* a dark title bar, as the calculator */
    /* no close button in the title bar: Escape hides the paper (as
       View > Printer) */
    Frame.getRootPane().registerKeyboardAction
       (
          Event -> SetVisible(false),
          javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
          JComponent.WHEN_IN_FOCUSED_WINDOW
       );
    Frame.setDefaultCloseOperation(WindowConstants.HIDE_ON_CLOSE);
    Frame.setMinimumSize(new Dimension(200, 240));
    if (Icon != null) {
      Frame.setIconImage(Icon);
    }
    Frame.getContentPane().add(Scroll, BorderLayout.CENTER);
    Frame.getContentPane().add(South, BorderLayout.SOUTH);
    Frame.addComponentListener(new java.awt.event.ComponentAdapter() {
      @Override
      public void componentResized(java.awt.event.ComponentEvent E) {
        SaveBounds();
        Paper.revalidate();
      }

      @Override
      public void componentMoved(java.awt.event.ComponentEvent E) {
        SaveBounds();
      }

      @Override
      public void componentShown(java.awt.event.ComponentEvent E) {
        UpdateButtons();
        if (OnVisibility != null) OnVisibility.run();
      }

      @Override
      public void componentHidden(java.awt.event.ComponentEvent E) {
        if (OnVisibility != null) OnVisibility.run();
      }
    });
    UpdateButtons();
  }

  void SetOnVisibility
     (
        Runnable Action
     ) {
    OnVisibility = Action;
  }

  /* placement */

  void Place
     (
        Window Calculator
     ) {
    /* the last bounds, else beside the calculator window */
    final String Saved = Prefs.get("printer.bounds", null);
    if (Saved != null) {
      try {
        final String[] B = Saved.split(",");
        Frame.setBounds
           (
              Integer.parseInt(B[0]), Integer.parseInt(B[1]),
              Integer.parseInt(B[2]), Integer.parseInt(B[3])
           );
        return;
      } catch (RuntimeException Bad) {
        /* use the default */
      }
    }
    Frame.setSize(400, Math.max(480, Calculator.getHeight()));
    Frame.setLocation(Calculator.getX() + Calculator.getWidth() + 8, Calculator.getY());
  }

  private void SaveBounds() {
    if (Frame.isVisible()) {
      final Rectangle B = Frame.getBounds();
      Prefs.put("printer.bounds", B.x + "," + B.y + "," + B.width + "," + B.height);
    }
  }

  void SetVisible
     (
        boolean Visible
     ) {
    if (Visible) {
      Paper.revalidate();
      Frame.setVisible(true);
      ScrollTo(Print.Content.size() - 1);
    } else {
      Frame.setVisible(false);
    }
  }

  boolean IsVisible() {
    return Frame.isVisible();
  }

  /* live update */

  private boolean AtBottom() {
    final Rectangle View = Scroll.getViewport().getViewRect();
    return View.y + View.height >= Paper.getHeight() - Paper.LineHeight();
  }

  void LinesChanged() {
    /* Print.OnChange: a line was printed or the paper advanced */
    if (!Frame.isVisible() && !OpenedOnce) {
      /* the first print of the session shows the paper, the keys stay
         with the calculator */
      OpenedOnce = true;
      Frame.setFocusableWindowState(false);
      SetVisible(true);
      javax.swing.SwingUtilities.invokeLater(() -> Frame.setFocusableWindowState(true));
      return;
    }
    if (!Frame.isVisible())
      return;
    final boolean Follow = AtBottom();
    Paper.revalidate();
    Paper.repaint();
    UpdateButtons();
    if (Follow) {
      javax.swing.SwingUtilities.invokeLater(() -> ScrollTo(Print.Content.size() - 1));
    }
  }

  private void ScrollTo
     (
        int Line
     ) {
    Paper.revalidate();
    Scroll.validate();
    final float LineH = Paper.LineHeight();
    Paper.scrollRectToVisible
       (
          new Rectangle(0, Math.round(Math.max(0, Line) * LineH), 1, Math.max(1, Math.round(LineH)))
       );
  }

  private void UpdateButtons() {
    /* the first line is always empty */
    final boolean HasData = Print.Content.size() > 1;
    Top.setEnabled(HasData);
    Bottom.setEnabled(HasData);
    Clear.setEnabled(HasData);
    TearOff.setEnabled(HasData);
    SaveText.setEnabled(HasData);
    Trace.setSelected(Engine.Calc.TracePrintActivated);
    /* as the app toggle (trace_print_on/off) */
    Trace.setText("<html><center>Trace<br>(" + (Trace.isSelected() ? "On" : "Off") + ")</center></html>");
  }

  private void Message
     (
        String Text
     ) {
    Status.setText(Text);
    MessageTimer.restart();
  }

  /* actions */

  static void ClearContent
     (
        Printer Print
     ) {
    /* as the app: the paper keeps its first, empty, line */
    Print.Content.clear();
    Print.Content.add(new byte[0]);
  }

  void ClearPaper() {
    ClearContent(Print);
    Paper.ClearCache();
    Paper.revalidate();
    Paper.repaint();
    UpdateButtons();
  }

  static List<String> PaperText
     (
        Printer Print
     ) {
    /* the paper as text, one string per line (the first, empty, line skipped) */
    final List<String> Lines = new ArrayList<>();
    for (int i = 1; i < Print.Content.size(); ++i) {
      Lines.add(Print.BackToText(Print.Content.get(i)).replaceAll("\\s+$", ""));
    }
    return Lines;
  }

  static void WriteText
     (
        Printer Print,
        File To
     )
     throws IOException {
    try (OutputStream Out = new FileOutputStream(To)) {
      for (String Line : PaperText(Print)) {
        Out.write((Line + System.lineSeparator()).getBytes(StandardCharsets.UTF_8));
      }
    }
  }

  private void SaveAsText() {
    final java.awt.FileDialog Dialog = new java.awt.FileDialog(Frame, "Save Paper as Text", java.awt.FileDialog.SAVE);
    Dialog.setDirectory(Dirs.Get(LastDirs.Kind.DATA).getPath());
    Dialog.setFile("paper.txt");
    Dialog.setVisible(true);
    if (Dialog.getFile() == null)
      return;
    File Chosen = new File(Dialog.getDirectory(), Dialog.getFile());
    if (!Chosen.getName().contains(".")) {
      Chosen = new File(Chosen.getParentFile(), Chosen.getName() + ".txt");
    }
    Dirs.Set(LastDirs.Kind.DATA, Chosen);
    try {
      WriteText(Print, Chosen);
      Message("Saved to " + Chosen.getName());
    } catch (IOException Failed) {
      Message("Cannot save " + Chosen.getName() + ": " + Failed.getMessage());
    }
  }

  static final int ColumnGap = 24; /* between the columns of a torn off image */
  static final int GapColor = 0xDDDDDD;

  static File TearOff
     (
        Printer Print,
        File Dir
     )
     throws IOException {
    /* saves the whole paper in one PNG image, named by the time as the app
       does: the lines (the first, empty, one skipped) at 1:1, black on white,
       in columns of PageLines lines side by side, separated by a grey gap.
       Returns the file. */
    Dir.mkdirs();
    final int Lines = Print.Content.size() - 1;
    final int Columns = Math.max(1, (Lines + PageLines - 1) / PageLines);
    final int Width = Columns * Print.PaperWidth + (Columns - 1) * ColumnGap;
    final int Height = Math.max(1, Math.min(Lines, PageLines)) * Print.LineHeight;
    final BufferedImage Image = new BufferedImage(Width, Height, BufferedImage.TYPE_INT_RGB);
    final Graphics2D G = Image.createGraphics();
    G.setColor(new Color(GapColor));
    G.fillRect(0, 0, Width, Height);
    for (int Col = 0; Col < Columns; ++Col) {
      final int X = Col * (Print.PaperWidth + ColumnGap);
      G.setColor(Color.WHITE);
      G.fillRect(X, 0, Print.PaperWidth, Height);
      for (int k = 0; k < PageLines; ++k) {
        final int Line = 1 + Col * PageLines + k;
        if (Line > Lines)
          break;
        G.drawImage(LineImage(Print, Line), X, k * Print.LineHeight, null);
      }
    }
    G.dispose();
    final File F = new File(Dir, new SimpleDateFormat("yyyy-MM-dd hh-mm-ss.SSS").format(new Date()) + ".png");
    ImageIO.write(Image, "png", F);
    return F;
  }

  private String TearOffPaper
     (
        File Dir
     )
     throws IOException {
    return "Saved to " + TearOff(Print, Dir).getName();
  }
}
