/*
    ti5x calculator face -- user label card rendering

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

import net.obry.ti5x.engine.CardDef;

public final class CardRenderer {
  /* Renders a CardDef the same way as util/rendercard does for the "user" style:
     a 112 x 18 mm card at 144 dpi, split in 4 rows. The top row holds the fixed
     "TEXAS INSTRUMENTS" text of the blank TI cards, the second the title and the
     program id, the third the A' to E' labels and the last the A to E labels.
     Used by the card editors of the app and of the desktop, with the DejaVu
     Sans font of the face so the cards are the same on both. */

  private CardRenderer() {
  }

  private static final float Scale = 144.0f / 72.0f; /* pixels per point */

  private static float mm
     (
        float Dist
     ) {
    /* returns the number of pixels for Dist in millimetres */
    return Dist * 72.0f / 25.4f * Scale;
  }

  /* 112 x 18 mm, same size in pixels as the cards made by util/rendercard */
  public static final int Width = 634;
  public static final int Height = 102;

  private static final float CornerRadius = mm(1.5f);
  private static final float LabelMargin = mm(4.0f);
  static final float FontSize = 10.5f * Scale;
  private static final float LineWidth = 0.5f * Scale;
  static final String TopText = "TEXAS INSTRUMENTS";
  private static final Painter.FontKind Font = Painter.FontKind.REGULAR;

  /* "dorange" and "black" of util/rendercard */
  private static final int Background =
     0xff000000 | (0xfc * 255 / 315) << 16 | (0xd1 * 255 / 315) << 8 | (0x71 * 255 / 315);
  private static final int Foreground = 0xff050505;

  static float CellEdge
     (
        int Col
     ) {
    return Width * Col / 5.0f;
  }

  static float Baseline
     (
        int Row /* 0 .. 3 from the top */
     ) {
    return Height * (Row + 0.75f) / 4.0f;
  }

  private static void DrawText
     (
        Painter Draw,
        String Text,
        float Left,
        float Right,
        Painter.Align Align,
        int Row
     ) {
    /* draws Text on Row between Left and Right, reducing the font size if it
       does not fit */
    if (Text.isEmpty())
      return;
    final float Available = Right - Left;
    float Size = FontSize;
    final float TextWidth = Draw.TextWidth(Text, Font, Size);
    if (TextWidth > Available) {
      Size = FontSize * Available / TextWidth;
    }
    final float X =
       Align == Painter.Align.LEFT ? Left : Align == Painter.Align.RIGHT ? Right : (Left + Right) / 2.0f;
    Draw.DrawText(Text, X, Baseline(Row), Font, Size, Foreground, Align);
  }

  public static void Draw
     (
        Painter Draw,
        CardDef Def
     ) {
    /* draws the card at 0, 0, Width x Height pixels */
    Draw.FillRoundRect(0, 0, Width, Height, CornerRadius, Background);

    for (int Row = 1; Row < 4; ++Row) {
      Draw.StrokeLine(0, Height * Row / 4.0f, Width, Height * Row / 4.0f, LineWidth, Foreground);
    }
    for (int Col = 1; Col < 5; ++Col) {
      Draw.StrokeLine(CellEdge(Col), Height / 2.0f, CellEdge(Col), Height, LineWidth, Foreground);
    }

    DrawText(Draw, TopText, 0, Width, Painter.Align.CENTER, 0);

    /* program id on the right, the title takes the rest of the row */
    float TitleRight = Width - LabelMargin;
    if (!Def.Id.isEmpty()) {
      TitleRight -= Draw.TextWidth(Def.Id, Font, FontSize) + LabelMargin;
      DrawText(Draw, Def.Id, LabelMargin, Width - LabelMargin, Painter.Align.RIGHT, 1);
    }
    DrawText(Draw, Def.Title, LabelMargin, TitleRight, Painter.Align.LEFT, 1);

    final float CellPad = LineWidth * 4;
    for (int Col = 0; Col < CardDef.NrCells; ++Col) {
      final float Left = CellEdge(Col) + CellPad;
      final float Right = CellEdge(Col + 1) - CellPad;
      DrawText(Draw, Def.Prime[Col], Left, Right, Painter.Align.CENTER, 2);
      DrawText(Draw, Def.Base[Col], Left, Right, Painter.Align.CENTER, 3);
    }
  }
}
