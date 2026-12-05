/*
    ti5x calculator face -- user label card rendering test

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

package net.obry.ti5x.face;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import net.obry.ti5x.engine.CardDef;
import org.junit.jupiter.api.Test;

class CardRendererTest {

  private static final class Text {
    final String S;
    final float X, Y, Size;
    final Painter.Align A;

    Text(String S, float X, float Y, float Size, Painter.Align A) {
      this.S = S;
      this.X = X;
      this.Y = Y;
      this.Size = Size;
      this.A = A;
    }

    float Left() {
      final float W = Width(S, Size);
      return A == Painter.Align.LEFT ? X : A == Painter.Align.RIGHT ? X - W : X - W / 2;
    }

    float Right() {
      return Left() + Width(S, Size);
    }
  }

  static float Width(String S, float Size) {
    return S.length() * Size * 0.6f; /* a fixed width font for the test */
  }

  private static final class Recorder implements Painter {
    final List<Text> Texts = new ArrayList<>();
    final List<float[]> Strokes = new ArrayList<>();
    int Lines = 0;
    int Polygons = 0;
    final List<float[][]> Paths = new ArrayList<>();
    final List<Integer> PathColors = new ArrayList<>();
    final List<float[]> Rects = new ArrayList<>(); /* l, t, r, b of the FillRect */
    final List<Integer> RectColors = new ArrayList<>();
    final List<float[]> PolygonPoints = new ArrayList<>();
    int Background = 0; /* of the first FillRoundRect: the card */

    public void FillRect(float l, float t, float r, float b, int c) {
      Rects.add(new float[] {l, t, r, b});
      RectColors.add(c);
    }

    public void FillRoundRect(float l, float t, float r, float b, float rad, int c) {
      if (Background == 0) {
        Background = c;
      }
    }

    public void FillPath(float[][] Subpaths, int c) {
      Paths.add(Subpaths);
      PathColors.add(c);
    }

    public void FillPolygon(float[] XY, int c) {
      ++Polygons;
      PolygonPoints.add(XY);
    }

    public void DrawText(String S, float X, float Y, FontKind F, float Size, int C, Align A) {
      Texts.add(new Text(S, X, Y, Size, A));
    }

    public void StrokeLine(float x0, float y0, float x1, float y1, float w, int c) {
      Strokes.add(new float[] {x0, y0, x1, y1, w});
      ++Lines;
    }

    public float TextWidth(String S, FontKind F, float Size) {
      return Width(S, Size);
    }

    public void TextBounds(String S, FontKind F, float Size, float[] B) {
    }

    public void DrawImage(Object I, float X, float Y, float Scale) {
    }

    Text Find(String S) {
      for (Text T : Texts) {
        if (T.S.equals(S))
          return T;
      }
      throw new AssertionError("not drawn: " + S);
    }
  }

  @Test
  void Layout() {
    final CardDef Def = new CardDef();
    Def.Title = "A VERY LONG TITLE FOR THIS SMALL CARD TO CHECK IT FITS";
    Def.Id = "ML-12";
    final String[] Prime = {"x'", "INVERSE", "", "d", "A VERY LONG LABEL"};
    final String[] Base = {"x", "y", "z", "", "e"};
    for (int i = 0; i < CardDef.NrCells; ++i) {
      Def.Prime[i] = Prime[i];
      Def.Base[i] = Base[i];
    }
    final Recorder R = new Recorder();
    CardRenderer.Draw(R, Def);

    /* the 3 row lines, the slot line and the 4 cell lines */
    assertEquals(3 + 1 + 4, R.Lines, "row, slot and cell lines");
    /* the cells stop at the part going into the card slot (70/72) */
    float SlotX = -1;
    for (float[] L : R.Strokes) {
      if (L[0] == L[2] && L[1] == CardRenderer.Height / 4.0f) {
        SlotX = L[0];
      }
    }
    assertEquals(CardRenderer.Width * 70.0f / 72.0f, SlotX, 0.01f, "the slot line");
    assertEquals(SlotX, CardRenderer.CellEdge(5), 0.01f);
    /* the TI logo and lettering in the top row */
    assertEquals(1, R.Paths.size(), "the top row art");
    float MinX = Float.MAX_VALUE, MaxX = 0, MinY = Float.MAX_VALUE, MaxY = 0;
    for (float[] XY : R.Paths.get(0)) {
      for (int i = 0; i < XY.length; i += 2) {
        MinX = Math.min(MinX, XY[i]);
        MaxX = Math.max(MaxX, XY[i]);
        MinY = Math.min(MinY, XY[i + 1]);
        MaxY = Math.max(MaxY, XY[i + 1]);
      }
    }
    assertTrue(MinY >= 0 && MaxY <= CardRenderer.Height / 4.0f, "the art is in the top row");
    assertTrue(MinX > 0 && MaxX < SlotX, "the art is on the card");
    assertTrue(MaxX - MinX > CardRenderer.Width / 4.0f, "the lettering is there");
    /* at the same place on all the cards (util/rendercard draws it there too) */
    assertEquals(CardRenderer.Width * CardRenderer.ArtLeft, MinX, 1.0f, "the logo starts there");
    assertEquals(CardRenderer.Height * CardRenderer.ArtHeight, MaxY - MinY, 0.5f, "its height (the logo)");
    assertTrue(MaxX > CardRenderer.Width * CardRenderer.TextLeft + 150, "the lettering after it");
    assertEquals(CardRenderer.Height / 8.0f, (MinY + MaxY) / 2.0f, 0.5f, "centred in the top row");
    final Text Title = R.Find(Def.Title), Id = R.Find(Def.Id);
    assertEquals(CardRenderer.Baseline(1), Title.Y);
    assertEquals(CardRenderer.Baseline(1), Id.Y);
    assertTrue(Title.Right() < Id.Left(), "the title stops before the id");
    assertTrue(Title.Size < CardRenderer.FontSize, "the long title is reduced");
    assertTrue(Id.Right() <= CardRenderer.Width, "the id is on the card");

    for (int Col = 0; Col < CardDef.NrCells; ++Col) {
      for (int Row = 2; Row <= 3; ++Row) {
        final String S = Row == 2 ? Prime[Col] : Base[Col];
        if (S.isEmpty())
          continue;
        final Text T = R.Find(S);
        assertEquals(CardRenderer.Baseline(Row), T.Y, S);
        assertTrue(T.Left() >= CardRenderer.CellEdge(Col) - 0.01f, S + " in its cell");
        assertTrue(T.Right() <= CardRenderer.CellEdge(Col + 1) + 0.01f, S + " in its cell");
      }
    }
    /* empty labels are not drawn */
    assertEquals(2 + 4 + 4, R.Texts.size());
  }

  @Test
  void White() {
    final CardDef Def = new CardDef();
    Def.CardStyle = CardDef.Style.WHITE;
    Def.Title = "TITLE";
    Def.Id = "AB-01";
    for (int i = 0; i < CardDef.NrCells; ++i) {
      Def.Prime[i] = "P" + i;
      Def.Base[i] = "B" + i;
    }
    final Recorder R = new Recorder();
    CardRenderer.Draw(R, Def);
    final CardDef.Style W = CardDef.Style.WHITE;
    final float Band = CardRenderer.RowTop(W, 1);
    final float Slot = CardRenderer.CellEdge(W, 5);

    assertEquals(CardRenderer.WhiteBackground, R.Background, "an off-white card");
    /* the 2 row lines (none at the bottom) and the 4 cell lines, none in
       the black band or the strip */
    assertEquals(2 + 4, R.Lines);
    for (float[] L : R.Strokes) {
      assertTrue(Math.min(L[1], L[3]) >= Band - 0.01f, "under the band");
      assertTrue(Math.max(L[0], L[2]) <= Slot + 0.01f, "before the strip");
      assertEquals(CardRenderer.WhiteGridWidth, L[4], "thicker lines");
      assertTrue(L[1] != L[3] || L[1] < CardRenderer.RowTop(W, 4), "no bottom line");
    }
    /* the two arrow boxes in the band, each with its arrow */
    int Boxes = 0;
    for (int i = 0; i < R.Rects.size(); ++i) {
      final float[] B = R.Rects.get(i);
      if (B[3] <= Band) {
        ++Boxes;
        assertEquals(CardRenderer.WhiteBackground, (int) R.RectColors.get(i));
      }
    }
    assertEquals(2, Boxes, "the arrow boxes");
    assertEquals(2, R.Polygons, "the arrows");
    final float LeftTip = R.PolygonPoints.get(0)[0], LeftBase = R.PolygonPoints.get(0)[2];
    final float RightTip = R.PolygonPoints.get(1)[0], RightBase = R.PolygonPoints.get(1)[2];
    assertTrue(LeftTip < LeftBase && RightTip > RightBase, "the arrows point outwards");
    /* the logo and the lettering in white, in the band */
    assertEquals(1, R.Paths.size());
    assertEquals(CardRenderer.WhiteBackground, (int) R.PathColors.get(0));
    float MinX = Float.MAX_VALUE, MaxX = 0, MinY = Float.MAX_VALUE, MaxY = 0;
    for (float[] XY : R.Paths.get(0)) {
      for (int i = 0; i < XY.length; i += 2) {
        MinX = Math.min(MinX, XY[i]);
        MaxX = Math.max(MaxX, XY[i]);
        MinY = Math.min(MinY, XY[i + 1]);
        MaxY = Math.max(MaxY, XY[i + 1]);
      }
    }
    assertTrue(MinY > 0 && MaxY < Band, "the art is in the band");
    assertTrue
       (
          MinX > CardRenderer.Width * CardRenderer.WhiteBoxes[1]
             && MaxX < CardRenderer.Width * CardRenderer.WhiteBoxes[2],
          "between the boxes"
       );
    /* the labels in their rows and cells, smaller in the lower rows */
    assertEquals(CardRenderer.Baseline(W, 1), R.Find("TITLE").Y);
    for (int Col = 0; Col < CardDef.NrCells; ++Col) {
      final Text P = R.Find("P" + Col), B = R.Find("B" + Col);
      assertEquals(CardRenderer.Baseline(W, 2), P.Y);
      assertEquals(CardRenderer.Baseline(W, 3), B.Y);
      assertTrue(B.Size < CardRenderer.FontSize);
      assertTrue(P.Left() >= CardRenderer.CellEdge(W, Col) && P.Right() <= CardRenderer.CellEdge(W, Col + 1));
      assertTrue(B.Y < CardRenderer.RowTop(W, 4), "in the last row");
    }
    assertTrue(R.Find("AB-01").Right() <= Slot, "the id before the strip");
  }

  @Test
  void Markup() {
    final CardDef Def = new CardDef();
    Def.Prime[0] = "x<sub>i</sub>";
    Def.Prime[1] = "<button>SBR</button>";
    Def.Base[0] = "a<ArrowR/>b";
    Def.Base[1] = "<sqrt/>x";
    Def.Base[2] = "y<sup>2<pi/></sup>";
    Def.Base[4] = "<Sigma/>x<sub>i</sub>y<sup>2</sup><sqrt/><ArrowLR/>z<bar>q</bar>w";
    final Recorder R = new Recorder();
    CardRenderer.Draw(R, Def);

    final Text X = R.Find("x"), I = R.Find("i");
    assertTrue(I.Size < X.Size, "a subscript is smaller");
    assertTrue(I.Y > X.Y, "a subscript is lower");
    assertTrue(I.X >= X.Right() - 0.01f, "after its base");
    R.Find("SBR");
    R.Find("√");
    R.Find("Σ");
    R.Find("2π"); /* a symbol inside a format */
    /* row, cell and button lines; the arrows (1 + 2) have a line and a head each */
    assertEquals(3 + 1 + 4 + 4 + 3 + 1, R.Lines);
    assertEquals(3, R.Polygons);

    /* the long label is reduced to fit its cell */
    float Right = 0;
    for (Text T : R.Texts) {
      if (T.Y == CardRenderer.Baseline(3) || Math.abs(T.Y - CardRenderer.Baseline(3)) < CardRenderer.FontSize) {
        if (T.S.equals("w")) {
          Right = T.Right();
        }
      }
    }
    assertTrue(Right > CardRenderer.CellEdge(4), "drawn in the last cell");
    assertTrue(Right <= CardRenderer.CellEdge(5) + 0.01f, "fits its cell");
  }

  @Test
  void BarsInsideTheirCell() {
    /* the overbar lines stay below the line above the row */
    for (String Label : new String[] {"<Bar>X</Bar>", "<bar>x</bar>"}) {
      for (int Row = 2; Row <= 3; ++Row) {
        final CardDef Def = new CardDef();
        (Row == 2 ? Def.Prime : Def.Base)[0] = Label;
        final Recorder R = new Recorder();
        CardRenderer.Draw(R, Def);
        final float RowTop = CardRenderer.Height * Row / 4.0f;
        final float[] Bar = R.Strokes.get(R.Strokes.size() - 1); /* drawn last */
        assertEquals(Bar[1], Bar[3], Label + " horizontal");
        assertTrue(Bar[1] - Bar[4] / 2 > RowTop, Label + " inside its row " + Row);
      }
    }
  }
}
