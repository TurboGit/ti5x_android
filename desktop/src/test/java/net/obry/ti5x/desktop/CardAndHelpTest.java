/*
    ti5x desktop -- label card and help tests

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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.CardDef;
import net.obry.ti5x.engine.DisplaySink;
import net.obry.ti5x.engine.HelpSink;
import net.obry.ti5x.face.CardRenderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CardAndHelpTest {

  private static final class Shown implements HelpSink {
    byte[] Card;
    boolean Called;

    public void SetHelp(byte[] Card, byte[] Help) {
      this.Card = Card;
      Called = true;
    }
  }

  private static final DisplaySink NoDisplay = new DisplaySink() {
    public void SetShowing(String S) {
    }

    public void SetShowingError(String S) {
    }

    public void SetShowingRunning(char C) {
    }
  };

  private static <T> T OnEdt(java.util.function.Supplier<T> Task) throws Exception {
    final AtomicReference<T> Result = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> Result.set(Task.get()));
    return Result.get();
  }

  private static CardDef Sample() {
    final CardDef Def = new CardDef();
    Def.Title = "SOLAR SYSTEM";
    Def.Id = "SS-01";
    for (int i = 0; i < CardDef.NrCells; ++i) {
      Def.Prime[i] = "p" + i;
      Def.Base[i] = "b" + i;
    }
    return Def;
  }

  @Test
  void SaveSelectRemoveCard(@TempDir Path Dir) throws Exception {
    final File Base = Dir.toFile();
    final String Error = OnEdt(() -> {
      try {
        final Shown Card = new Shown();
        final DesktopHost Host = new DesktopHost();
        final Calculator Engine = new Calculator(new SwingScheduler(), NoDisplay, Card, Host, Host, Host);
        Host.SetEngine(Engine, null);
        final DesktopState Saved = new DesktopState(Engine, null, Base);
        Engine.Calc.SelectProgram(0, false);
        assertTrue(Saved.CanEditCard());

        /* save: inapp.png and inapp.xml, the card of Pgm 00, shown at once */
        final CardDef Def = Sample();
        final File Png = Saved.SaveUserCard(Def);
        assertEquals(new File(new File(Base, DesktopState.CardDir), "inapp.png"), Png);
        final BufferedImage Image = ImageIO.read(Png);
        assertEquals(CardRenderer.Width, Image.getWidth());
        assertEquals(CardRenderer.Height, Image.getHeight());
        final CardDef Back = CardDef.Parse(Files.readAllBytes(new File(Png.getParentFile(), "inapp.xml").toPath()));
        assertNotNull(Back);
        assertEquals(Def.Title, Back.Title);
        assertEquals(Def.Id, Back.Id);
        assertArrayEquals(Def.Prime, Back.Prime);
        assertArrayEquals(Def.Base, Back.Base);
        assertArrayEquals(Files.readAllBytes(Png.toPath()), Engine.Calc.Bank[0].Card);
        assertNotNull(Engine.Calc.Bank[0].CardSource);
        assertArrayEquals(Engine.Calc.Bank[0].Card, Card.Card);

        /* remove */
        Saved.RemoveCard();
        assertNull(Engine.Calc.Bank[0].Card);
        assertNull(Engine.Calc.Bank[0].CardSource);
        assertNull(Card.Card);

        /* select with its source */
        Saved.SelectCard(Png);
        assertNotNull(Engine.Calc.Bank[0].Card);
        assertNotNull(Engine.Calc.Bank[0].CardSource);

        /* select without source: only the image */
        final File Other = new File(Base, "other.png");
        Files.copy(Png.toPath(), Other.toPath());
        Saved.SelectCard(Other);
        assertNotNull(Engine.Calc.Bank[0].Card);
        assertNull(Engine.Calc.Bank[0].CardSource);

        /* not an image */
        final File Bad = new File(Base, "bad.png");
        Files.write(Bad.toPath(), "no".getBytes(StandardCharsets.US_ASCII));
        try {
          Saved.SelectCard(Bad);
          return "a bad image was accepted";
        } catch (java.io.IOException Expected) {
          /* as expected */
        }
        return null;
      } catch (Exception Failed) {
        return Failed.toString();
      }
    });
    assertNull(Error);
  }

  private static final class FakeLauncher implements HelpViewer.Launcher {
    final List<List<String>> Started = new ArrayList<>();
    final boolean Works;
    boolean Running = true; /* the started browser window is open */
    URI Browsed;

    FakeLauncher(boolean Works) {
      this.Works = Works;
    }

    public java.util.function.BooleanSupplier Start(List<String> Command) {
      Started.add(Command);
      return Works ? () -> Running : null;
    }

    public boolean Browse(URI Page) {
      Browsed = Page;
      return true;
    }
  }

  @Test
  void HelpOpensBesideTheCalculator(@TempDir Path Dir) throws Exception {
    final Rectangle Calc = new Rectangle(100, 50, 393, 760);
    final List<String> OnPath = Arrays.asList("google-chrome", "firefox");
    final FakeLauncher L = new FakeLauncher(true);
    final HelpViewer Help = new HelpViewer
       (
          Dir.toFile(), () -> Calc, L,
          Name -> OnPath.contains(Name) ? "/usr/bin/" + Name : null,
          () -> null
       );
    assertTrue(Help.Show("module.html", "<html>ML</html>".getBytes(StandardCharsets.UTF_8)));
    final File HelpDir = new File(Dir.toFile(), HelpViewer.HelpDir);
    final File Page = new File(HelpDir, "module.html");
    assertEquals("<html>ML</html>", new String(Files.readAllBytes(Page.toPath()), StandardCharsets.UTF_8));
    assertEquals(1, L.Started.size(), "the first browser that starts");
    assertEquals
       (
          Arrays.asList
             (
                "/usr/bin/google-chrome",
                "--user-data-dir=" + new File(HelpDir, "browser-chromium"),
                "--no-first-run",
                "--no-default-browser-check",
                "--app=" + new File(HelpDir, HelpViewer.ViewerPage).toURI(),
                "--window-position=501,50",
                "--window-size=393,760"
             ),
          L.Started.get(0)
       );
    assertNull(L.Browsed);
    assertTrue(new File(HelpDir, HelpViewer.ViewerPage).isFile());
    assertTrue
       (
          new String(Files.readAllBytes(new File(HelpDir, HelpViewer.CurrentScript).toPath()), StandardCharsets.UTF_8)
             .startsWith("ti5xShow(\"module.html\", ")
       );
  }

  @Test
  void HelpWindowBesideThePrinter(@TempDir Path Dir) throws Exception {
    final FakeLauncher L = new FakeLauncher(true);
    final Rectangle[] Calc = {new Rectangle(500, 50, 393, 760)};
    final Rectangle[] Paper = {null};
    final HelpViewer Help = new HelpViewer
       (
          Dir.toFile(), () -> Calc[0], () -> Paper[0], L, Name -> "/usr/bin/" + Name, () -> "chromium"
       );
    /* no printer: right of the calculator */
    assertEquals(901, Help.Left());
    /* printer right of the calculator: left of the calculator */
    Paper[0] = new Rectangle(901, 50, 400, 760);
    assertEquals(99, Help.Left());
    Help.Show("index.html", new byte[0]);
    assertTrue(L.Started.get(0).contains("--window-position=99,50"), L.Started.toString());
    /* no room on the left: right of the printer */
    Calc[0] = new Rectangle(100, 50, 393, 760);
    Paper[0] = new Rectangle(501, 50, 400, 760);
    assertEquals(909, Help.Left());
  }

  @Test
  void HelpWindowIsReused(@TempDir Path Dir) throws Exception {
    final FakeLauncher L = new FakeLauncher(true);
    final HelpViewer Help = new HelpViewer
       (
          Dir.toFile(), () -> new Rectangle(0, 0, 393, 760), L,
          Name -> Name.equals("chromium") ? "/usr/bin/chromium" : null, () -> null
       );
    final File Current = new File(new File(Dir.toFile(), HelpViewer.HelpDir), HelpViewer.CurrentScript);
    assertTrue(Help.Show("index.html", new byte[0]));
    /* the help window is still open: the page is shown in it */
    assertTrue(Help.Show("program.html", new byte[0]));
    assertEquals(1, L.Started.size());
    assertTrue(new String(Files.readAllBytes(Current.toPath()), StandardCharsets.UTF_8).startsWith("ti5xShow(\"program.html\", "));
    /* closed: a new window */
    L.Running = false;
    assertTrue(Help.Show("module.html", new byte[0]));
    assertEquals(2, L.Started.size());
    assertNull(L.Browsed);
  }

  @Test
  void HelpFallsBack(@TempDir Path Dir) throws Exception {
    final Rectangle Calc = new Rectangle(0, 0, 393, 760);
    /* Firefox only, then the default browser when it fails */
    final FakeLauncher Failing = new FakeLauncher(false);
    final HelpViewer Help = new HelpViewer
       (
          Dir.toFile(), () -> Calc, Failing,
          Name -> Name.equals("firefox") ? "/usr/bin/firefox" : null,
          () -> null
       );
    assertTrue(Help.Show("index.html", HelpViewer.GeneralHelp()));
    assertEquals(1, Failing.Started.size());
    assertEquals("--no-remote", Failing.Started.get(0).get(1));
    assertEquals("--new-window", Failing.Started.get(0).get(4));
    assertNotNull(Failing.Browsed, "the default browser after Firefox failed");

    /* forced to the default browser */
    final FakeLauncher Default = new FakeLauncher(true);
    final HelpViewer Forced = new HelpViewer(Dir.toFile(), () -> Calc, Default, Name -> "/usr/bin/" + Name, () -> "default");
    assertTrue(Forced.Show("program.html", new byte[0]));
    assertTrue(Default.Started.isEmpty());
    assertNotNull(Default.Browsed);

    /* forced to a browser command */
    final FakeLauncher Command = new FakeLauncher(true);
    new HelpViewer(Dir.toFile(), () -> Calc, Command, Name -> "/opt/" + Name, () -> "firefox-esr")
       .Show("program.html", new byte[0]);
    assertEquals(Arrays.asList("/opt/firefox-esr", "--no-remote", "--profile"), Command.Started.get(0).subList(0, 3));
    assertTrue(Command.Started.get(0).get(5).endsWith(HelpViewer.ViewerPage));
  }

  private static net.obry.ti5x.engine.CardMarkup.Item Item(String Tag) {
    for (net.obry.ti5x.engine.CardMarkup.Item I : net.obry.ti5x.engine.CardMarkup.Palette) {
      if (I.Tag.equals(Tag))
        return I;
    }
    throw new AssertionError(Tag);
  }

  @Test
  void InsertMarkup() throws Exception {
    final String[] Result = OnEdt(() -> {
      final javax.swing.JTextField F = new javax.swing.JTextField("xy");
      /* a symbol at the caret */
      F.setCaretPosition(1);
      CardEditorDialog.Insert(F, Item("sqrt"));
      final String Symbol = F.getText() + "|" + F.getCaretPosition();
      /* a format around the selection */
      F.setText("ab");
      F.select(1, 2);
      CardEditorDialog.Insert(F, Item("sub"));
      final String Wrapped = F.getText() + "|" + F.getCaretPosition();
      /* an empty format: the caret inside */
      F.setText("");
      CardEditorDialog.Insert(F, Item("sup"));
      final String Empty = F.getText() + "|" + F.getCaretPosition();
      return new String[] {Symbol, Wrapped, Empty};
    });
    assertEquals("x<sqrt/>y|8", Result[0]);
    assertEquals("a<sub>b</sub>|13", Result[1]);
    assertEquals("<sup></sup>|5", Result[2]);
  }
}
