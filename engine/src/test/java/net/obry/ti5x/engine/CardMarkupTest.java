/*
    ti5x calculator emulator -- label card markup tests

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

package net.obry.ti5x.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class CardMarkupTest {

  private static CardMarkup.Run T(String S) {
    return new CardMarkup.Run(CardMarkup.Run.Kind.TEXT, null, S);
  }

  @Test
  void Runs() {
    assertEquals
       (
          Arrays.asList
             (
                T("x"),
                new CardMarkup.Run(CardMarkup.Run.Kind.FORMAT, "sup", "2"),
                T(" "),
                new CardMarkup.Run(CardMarkup.Run.Kind.SYMBOL, "sqrt", "√"),
                T("y"),
                new CardMarkup.Run(CardMarkup.Run.Kind.DRAWN, "ArrowR", ""),
                new CardMarkup.Run(CardMarkup.Run.Kind.FORMAT, "button", "SBR")
             ),
          CardMarkup.Parse("x<sup>2</sup> <sqrt/>y<ArrowR/><button>SBR</button>")
       );
    /* not markup: kept as text */
    assertEquals(Arrays.asList(T("a<b c<sub>d")), CardMarkup.Parse("a<b c<sub>d"));
    assertEquals(Arrays.asList(T("<foo/>")), CardMarkup.Parse("<foo/>"));
  }

  @Test
  void Xml() {
    assertEquals("a&lt;b x<sub>1</sub><alpha/>", CardMarkup.ToXml("a<b x<sub>1</sub><alpha/>"));
    assertEquals("x1α→", CardMarkup.Plain("x<sub>1</sub><alpha/><ArrowR/>"));
    /* a symbol inside a format: kept as a tag, shown as its character */
    assertEquals("x<sup>2<sqrt/></sup>", CardMarkup.ToXml("x<sup>2<sqrt/></sup>"));
    assertEquals("x2√", CardMarkup.Plain("x<sup>2<sqrt/></sup>"));
  }

  @Test
  void CardRoundTrip() {
    final CardDef Def = new CardDef();
    Def.Title = "SUM <Sigma/>x<sub>i</sub> & a<b";
    Def.Id = "ST-01";
    Def.Prime[0] = "<sqrt/>x";
    Def.Prime[4] = "x<sup>2</sup>";
    Def.Base[0] = "<bar>x</bar>";
    Def.Base[1] = "<button>R/S</button>";
    Def.Base[2] = "<ArrowR/>y";
    Def.Base[3] = "<noverr/>";
    final CardDef Copy = CardDef.Parse(Def.ToXml());
    assertNotNull(Copy);
    assertEquals(Def.Title, Copy.Title);
    assertEquals(Def.Id, Copy.Id);
    for (int i = 0; i < CardDef.NrCells; ++i) {
      assertEquals(Def.Prime[i], Copy.Prime[i]);
      assertEquals(Def.Base[i], Copy.Base[i]);
    }
  }

  @Test
  void PaletteCoversTheCards() throws Exception {
    /* every item used by the cards of the modules and programs is known,
       and in the Insert palette */
    final TreeSet<String> Used = new TreeSet<>();
    final Pattern Tag = Pattern.compile("<([A-Za-z]+)/?>");
    for (String Dir : new String[] {"../modules", "../programs"}) {
      for (File Sub : new File(Dir).listFiles(File::isDirectory)) {
        for (File F : Sub.listFiles((D, N) -> N.matches("card([0-9]+\\.xml)?"))) {
          final Matcher M = Tag.matcher(new String(Files.readAllBytes(F.toPath()), "UTF-8"));
          while (M.find()) {
            Used.add(M.group(1));
          }
        }
      }
    }
    Used.removeAll(Arrays.asList("carddef", "label"));
    assertTrue(Used.size() > 20, "card files found: " + Used);
    final List<String> Palette = new java.util.ArrayList<>();
    CardMarkup.Palette.forEach(I -> Palette.add(I.Tag));
    for (String T : Used) {
      assertTrue(CardMarkup.IsKnown(T), "unknown item " + T);
      assertTrue(Palette.contains(T) || T.equals("khi"), "not in the palette " + T);
    }
    assertEquals(42, CardMarkup.Symbols.size(), "the symbols of util/rendercard");
  }
}
