/*
    ti5x desktop -- printer window tests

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

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;

import net.obry.ti5x.engine.Printer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PrinterWindowTest {
  /* the paper logic of the printer window (no window: headless) */

  private static Printer PrinterWith
     (
        String... Lines
     ) {
    final Printer Print = new Printer(null);
    for (String L : Lines) {
      final byte[] Reg = new byte[Printer.CharColumns];
      Print.Translate(L, Reg);
      Print.Render(L, Reg, false);
    }
    return Print;
  }

  @Test
  void TextOfThePaper(@TempDir Path Dir) throws Exception {
    final Printer Print = PrinterWith("123.", "000  01   1");
    final List<String> Text = PrinterWindow.PaperText(Print);
    assertEquals(2, Text.size());
    assertEquals(Print.BackToText(Print.Content.get(1)).replaceAll("\\s+$", ""), Text.get(0));
    assertTrue(Text.get(0).contains("123."), Text.get(0));
    final File Out = new File(Dir.toFile(), "paper.txt");
    PrinterWindow.WriteText(Print, Out);
    assertEquals
       (
          String.join(System.lineSeparator(), Text) + System.lineSeparator(),
          new String(Files.readAllBytes(Out.toPath()), StandardCharsets.UTF_8)
       );
  }

  @Test
  void ClearKeepsTheFirstLine() {
    final Printer Print = PrinterWith("1", "2", "3");
    assertEquals(4, Print.Content.size());
    PrinterWindow.ClearContent(Print);
    assertEquals(1, Print.Content.size());
    assertEquals(0, Print.Content.get(0).length);
  }

  @Test
  void TearOffInColumns(@TempDir Path Dir) throws Exception {
    /* one image, the lines in columns of PageLines lines */
    final int Lines = 2 * PrinterWindow.PageLines + 50;
    final String[] Text = new String[Lines];
    for (int i = 0; i < Lines; ++i) {
      Text[i] = Integer.toString(i);
    }
    final Printer Print = PrinterWith(Text);
    final File F = PrinterWindow.TearOff(Print, Dir.toFile());
    assertEquals(1, Dir.toFile().listFiles().length);
    final BufferedImage Image = ImageIO.read(F);
    assertEquals(3 * Print.PaperWidth + 2 * PrinterWindow.ColumnGap, Image.getWidth());
    assertEquals(PrinterWindow.PageLines * Print.LineHeight, Image.getHeight());
    for (int Col = 0; Col < 3; ++Col) {
      final int X0 = Col * (Print.PaperWidth + PrinterWindow.ColumnGap);
      boolean Ink = false;
      for (int y = 0; y < Image.getHeight(); ++y) {
        for (int x = X0; x < X0 + Print.PaperWidth; ++x) {
          final int RGB = Image.getRGB(x, y) & 0xFFFFFF;
          if (Col == 2 && y >= 50 * Print.LineHeight) {
            /* below the last line of the last column: no paper */
            assertEquals(0xFFFFFF, RGB);
          } else {
            assertTrue(RGB == 0xFFFFFF || RGB == 0x000000, "only black and white on the paper");
          }
          Ink |= RGB == 0;
        }
      }
      assertTrue(Ink, "column " + (Col + 1) + " has dots");
      if (Col < 2) {
        assertEquals(PrinterWindow.GapColor, Image.getRGB(X0 + Print.PaperWidth + 1, 0) & 0xFFFFFF);
      }
    }
  }
}
