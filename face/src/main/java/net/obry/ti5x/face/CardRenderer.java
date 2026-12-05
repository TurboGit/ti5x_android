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

import java.util.List;

import net.obry.ti5x.engine.CardDef;
import net.obry.ti5x.engine.CardMarkup;

public final class CardRenderer {
  /* Renders a CardDef the same way as util/rendercard does for the "user"
     and "white" styles: a 112 x 18 mm card at 144 dpi, split in 4 rows. The
     top row holds the fixed "TEXAS INSTRUMENTS" text of the blank TI cards,
     the second the title and the program id, the third the A' to E' labels
     and the last the A to E labels.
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
  private static final float LineWidth = 0.5f * Scale; /* buttons, bars, arrows */
  private static final Painter.FontKind Font = Painter.FontKind.REGULAR;

  /* as a real blank TI user card (and util/rendercard, user style): the
     colour of the card, its lines, the cells over the 70/72 of the width
     seen in the calculator (the rest goes into the card slot, after a line),
     and the TI logo and lettering on top (traced from a photo of a card,
     see util/trace-card-top) */
  static final int Background = 0xff9e7a52;
  private static final int Foreground = 0xff050505;
  static final float GridWidth = 0.9f * Scale; /* the lines of the card */
  static final float CellsWidth = Width * 70.0f / 72.0f;
  /* the place of the art, the same on all the cards (util/rendercard draws
     the logo of the module cards there too): its height a part of the top
     row, centred in it, the logo from a part of the width */
  static final float ArtHeight = 0.175f; /* the logo, of the card height (the row is 0.25) */
  static final float ArtLeft = 0.10f; /* the logo, of the card width */
  static final float TextHeight = 0.13f; /* the lettering, of the card height */
  static final float TextLeft = 0.2006f; /* the lettering, of the card width */

  /* the white blank TI card (style "white"): off-white, a black top band
     with the logo and the lettering in white between two boxes holding a
     left and a right arrow, a black strip for the part going into the card
     slot, and thicker lines. The places are parts of the card width or
     height, measured on a photo of the card (util/card-white.png); its rows
     are not the quarters of the tan card. util/rendercard uses the same
     values (white_*). */
  static final int WhiteBackground = 0xffece4e4;
  static final float WhiteGridWidth = 2.0f; /* 0.02 of the card height */
  /* the tops of the rows (the black band, the title, the A' to E' labels,
     the A to E labels) and the bottom of the last row (its labels, the
     cells go down to the bottom of the card), of the card height */
  static final float[] WhiteRows = {0.0f, 0.297f, 0.516f, 0.745f, 0.967f};
  /* the cell edges up to the black strip, of the card width (the first cell
     is narrower) */
  static final float[] WhiteCells = {0.0f, 0.1757f, 0.370f, 0.5612f, 0.7536f, 0.950f};
  /* the arrow boxes in the band: the left one, then the right one */
  static final float[] WhiteBoxes = {0.026f, 0.141f, 0.837f, 0.958f}; /* left, right of the width */
  static final float WhiteBoxTop = 0.065f, WhiteBoxBottom = 0.235f; /* of the height */
  /* the arrows: the tip and the base of the left one, then of the right one
     (of the width), and their half height (of the card height) */
  static final float[] WhiteArrows = {0.106f, 0.134f, 0.873f, 0.845f};
  static final float WhiteArrowHalf = 0.072f;
  /* the logo and the lettering, centred in the band and together between
     the boxes: their heights and the gap between them, of the card height */
  static final float WhiteLogoHeight = 0.216f;
  static final float WhiteTextHeight = 0.131f;
  static final float WhiteArtGap = 0.281f;

  static float CellEdge
     (
        int Col
     ) {
    return CellsWidth * Col / 5.0f;
  }

  static float CellEdge
     (
        CardDef.Style Style,
        int Col
     ) {
    return Style == CardDef.Style.WHITE ? Width * WhiteCells[Col] : CellEdge(Col);
  }

  static float RowTop
     (
        CardDef.Style Style,
        int Row /* 0 .. 3 from the top, 4 for the bottom of the last row */
     ) {
    return Style == CardDef.Style.WHITE ? Height * WhiteRows[Row] : Height * Row / 4.0f;
  }

  /* the traced art (util/trace-card-top): the logo and the lettering, in
     units of the card height from the top-left corner of the art box;
     loaded once */
  private static float[][] Logo, Lettering;
  private static float ArtBoxHeight;

  private static synchronized void LoadArt() {
    if (Logo != null)
      return;
    final java.util.List<float[]> LogoPaths = new java.util.ArrayList<>();
    final java.util.List<float[]> TextPaths = new java.util.ArrayList<>();
    float BoxHeight = 0.0f;
    try (java.io.InputStream In = CardRenderer.class.getResourceAsStream("card-top.txt")) {
      if (In != null) {
        final java.io.BufferedReader R =
           new java.io.BufferedReader(new java.io.InputStreamReader(In, "UTF-8"));
        java.util.List<float[]> Group = LogoPaths;
        for (String Line; (Line = R.readLine()) != null; ) {
          Line = Line.trim();
          if (Line.isEmpty() || Line.startsWith("#"))
            continue;
          final String[] F = Line.split("\\s+");
          if (F[0].equals("box")) {
            BoxHeight = Float.parseFloat(F[2]);
            continue;
          }
          if (F[0].equals("group")) {
            Group = F[1].equals("logo") ? LogoPaths : TextPaths;
            continue;
          }
          final float[] XY = new float[F.length];
          for (int i = 0; i < F.length; ++i) {
            XY[i] = Float.parseFloat(F[i]);
          }
          Group.add(XY);
        }
      }
    } catch (java.io.IOException | NumberFormatException Failed) {
      LogoPaths.clear(); /* no art rather than a broken one */
      TextPaths.clear();
    }
    Logo = LogoPaths.toArray(new float[0][]);
    Lettering = TextPaths.toArray(new float[0][]);
    ArtBoxHeight = BoxHeight;
  }

  static float[][] Art() {
    /* the logo and the lettering */
    LoadArt();
    final float[][] All = new float[Logo.length + Lettering.length][];
    System.arraycopy(Logo, 0, All, 0, Logo.length);
    System.arraycopy(Lettering, 0, All, Logo.length, Lettering.length);
    return All;
  }

  private static float[][] Place
     (
        float[][] Paths,
        float Left, /* where the left of the group goes, pixels */
        float Top, /* where the top of the group goes, pixels */
        float Scale /* pixels per unit of the art */
     ) {
    /* the group moved and scaled, keeping its proportions */
    float MinX = Float.MAX_VALUE, MinY = Float.MAX_VALUE;
    for (float[] XY : Paths) {
      for (int i = 0; i < XY.length; i += 2) {
        MinX = Math.min(MinX, XY[i]);
        MinY = Math.min(MinY, XY[i + 1]);
      }
    }
    final float[][] Placed = new float[Paths.length][];
    for (int p = 0; p < Paths.length; ++p) {
      final float[] XY = Paths[p];
      final float[] Out = new float[XY.length];
      for (int i = 0; i < XY.length; i += 2) {
        Out[i] = Left + (XY[i] - MinX) * Scale;
        Out[i + 1] = Top + (XY[i + 1] - MinY) * Scale;
      }
      Placed[p] = Out;
    }
    return Placed;
  }

  private static float GroupHeight
     (
        float[][] Paths
     ) {
    float MinY = Float.MAX_VALUE, MaxY = -Float.MAX_VALUE;
    for (float[] XY : Paths) {
      for (int i = 1; i < XY.length; i += 2) {
        MinY = Math.min(MinY, XY[i]);
        MaxY = Math.max(MaxY, XY[i]);
      }
    }
    return MaxY - MinY;
  }

  private static float GroupWidth
     (
        float[][] Paths
     ) {
    float MinX = Float.MAX_VALUE, MaxX = -Float.MAX_VALUE;
    for (float[] XY : Paths) {
      for (int i = 0; i < XY.length; i += 2) {
        MinX = Math.min(MinX, XY[i]);
        MaxX = Math.max(MaxX, XY[i]);
      }
    }
    return MaxX - MinX;
  }

  private static void DrawArt
     (
        Painter Draw,
        CardDef.Style Style
     ) {
    /* the logo and the lettering, each scaled to its height and centred in
       the top row, keeping their proportions */
    LoadArt();
    if (Logo.length == 0 || Lettering.length == 0)
      return;
    final boolean White = Style == CardDef.Style.WHITE;
    final float Row = RowTop(Style, 1);
    final float LogoH = (White ? WhiteLogoHeight : ArtHeight) * Height;
    final float TextH = (White ? WhiteTextHeight : TextHeight) * Height;
    final float LogoScale = LogoH / GroupHeight(Logo), TextScale = TextH / GroupHeight(Lettering);
    float LogoLeft = Width * ArtLeft, TextLeftX = Width * TextLeft;
    if (White) {
      /* the logo, the gap and the lettering centred between the boxes */
      final float Total =
         GroupWidth(Logo) * LogoScale + WhiteArtGap * Height + GroupWidth(Lettering) * TextScale;
      LogoLeft = Width * (WhiteBoxes[1] + WhiteBoxes[2]) / 2.0f - Total / 2.0f;
      TextLeftX = LogoLeft + GroupWidth(Logo) * LogoScale + WhiteArtGap * Height;
    }
    final float[][] LogoPlaced = Place(Logo, LogoLeft, (Row - LogoH) / 2.0f, LogoScale);
    final float[][] TextPlaced = Place(Lettering, TextLeftX, (Row - TextH) / 2.0f, TextScale);
    final float[][] All = new float[LogoPlaced.length + TextPlaced.length][];
    System.arraycopy(LogoPlaced, 0, All, 0, LogoPlaced.length);
    System.arraycopy(TextPlaced, 0, All, LogoPlaced.length, TextPlaced.length);
    /* white on the band: the card shows through the ink */
    Draw.FillPath(All, White ? WhiteBackground : Foreground);
  }

  static float Baseline
     (
        int Row /* 0 .. 3 from the top */
     ) {
    return Height * (Row + 0.75f) / 4.0f;
  }

  static float Baseline
     (
        CardDef.Style Style,
        int Row /* 0 .. 3 from the top */
     ) {
    final float Top = RowTop(Style, Row);
    return Top + 0.75f * (RowTop(Style, Row + 1) - Top);
  }

  static float RowFontSize
     (
        CardDef.Style Style,
        int Row
     ) {
    /* the font size of the labels: smaller in the lower rows of the white
       card, in proportion */
    final float RowHeight = RowTop(Style, Row + 1) - RowTop(Style, Row);
    return FontSize * Math.min(1.0f, RowHeight / (Height / 4.0f));
  }

  /* the util/rendercard items of a label (see CardMarkup): the sizes and
     offsets are relative to the font size, as in util/rendercard */
  private static final float SubSupScale = 0.75f;
  private static final float SubOffset = 0.2f; /* down */
  private static final float SupOffset = 0.3f; /* up */
  private static final float SupBeforeOffset = 0.4f; /* up */
  private static final float ArrowLength = 0.5f;
  private static final float ArrowHead = 0.25f;
  private static final float ButtonPad = 0.25f; /* each side */
  private static final float NOverRScale = 0.6f;

  static float RunWidth
     (
        Painter Draw,
        CardMarkup.Run R,
        float Size
     ) {
    switch (R.Type) {
      case TEXT:
      case SYMBOL:
        return Draw.TextWidth(R.Text, Font, Size);
      case FORMAT: {
        final String Text = CardMarkup.Plain(R.Text); /* symbols inside as characters */
        switch (R.Tag) {
          case "sub":
          case "sup":
            return Draw.TextWidth(Text, Font, Size * SubSupScale);
          case "supb":
            /* the next character moves back under it */
            return Math.max(0.0f, Draw.TextWidth(Text, Font, Size * SubSupScale) - Size / 3.0f * SubSupScale);
          case "button":
            return Draw.TextWidth(Text, Font, Size) + 2 * ButtonPad * Size;
          default: /* bar, Bar */
            return Draw.TextWidth(Text, Font, Size);
        }
      }
      default: /* DRAWN */
        if (R.Tag.equals("noverr"))
          return Draw.TextWidth("n", Font, Size * NOverRScale) + 0.2f * Size;
        return ArrowLength * Size + ArrowHead * Size;
    }
  }

  static float LabelWidth
     (
        Painter Draw,
        List<CardMarkup.Run> Runs,
        float Size
     ) {
    float Width = 0.0f;
    for (CardMarkup.Run R : Runs) {
      Width += RunWidth(Draw, R, Size);
    }
    return Width;
  }

  private static void Arrow
     (
        Painter Draw,
        float X0,
        float X1, /* the head is at X1 */
        float Y,
        float Size
     ) {
    final float Head = ArrowHead * Size;
    final float Dir = Math.signum(X1 - X0);
    Draw.StrokeLine(X0, Y, X1 - Dir * Head, Y, LineWidth * 2, Foreground);
    Draw.FillPolygon
       (
          new float[] {X1, Y, X1 - Dir * Head * 1.2f, Y - Head * 0.8f, X1 - Dir * Head * 1.2f, Y + Head * 0.8f},
          Foreground
       );
  }

  private static void DrawRun
     (
        Painter Draw,
        CardMarkup.Run R,
        float X,
        float Y, /* baseline */
        float Size
     ) {
    final Painter.Align L = Painter.Align.LEFT;
    switch (R.Type) {
      case TEXT:
      case SYMBOL:
        Draw.DrawText(R.Text, X, Y, Font, Size, Foreground, L);
        return;
      case FORMAT: {
        final String Text = CardMarkup.Plain(R.Text); /* symbols inside as characters */
        switch (R.Tag) {
          case "sub":
            Draw.DrawText(Text, X, Y + SubOffset * Size, Font, Size * SubSupScale, Foreground, L);
            return;
          case "sup":
            Draw.DrawText(Text, X, Y - SupOffset * Size, Font, Size * SubSupScale, Foreground, L);
            return;
          case "supb":
            Draw.DrawText(Text, X, Y - SupBeforeOffset * Size, Font, Size * SubSupScale, Foreground, L);
            return;
          case "button": {
            final float Width = RunWidth(Draw, R, Size);
            Draw.DrawText(Text, X + ButtonPad * Size, Y, Font, Size, Foreground, L);
            /* the box, as util/rendercard: from a little below the baseline,
               0.7 of the row height scaled with the text */
            final float Bottom = Y + Height * 0.03f * Size / FontSize;
            final float Top = Bottom - Height / 4.0f * 0.7f * Size / FontSize;
            final float Right = X + Width;
            Draw.StrokeLine(X, Top, Right, Top, LineWidth, Foreground);
            Draw.StrokeLine(Right, Top, Right, Bottom, LineWidth, Foreground);
            Draw.StrokeLine(Right, Bottom, X, Bottom, LineWidth, Foreground);
            Draw.StrokeLine(X, Bottom, X, Top, LineWidth, Foreground);
            return;
          }
          default: { /* bar over lower case text, Bar over capitals */
            final float Width = RunWidth(Draw, R, Size);
            Draw.DrawText(Text, X, Y, Font, Size, Foreground, L);
            /* just over the capitals (Bar) or the lower case letters (bar), inside
               the row: util/rendercard puts Bar a font size above the baseline,
               on the row line */
            final float LineY = Y - (R.Tag.equals("Bar") ? 0.8f : 0.68f) * Size;
            Draw.StrokeLine(X, LineY, X + Width, LineY, LineWidth, Foreground);
            return;
          }
        }
      }
      default: { /* DRAWN */
        final float Mid = Y - 0.3f * Size; /* middle of the text */
        final float End = X + RunWidth(Draw, R, Size);
        switch (R.Tag) {
          case "ArrowR":
            Arrow(Draw, X, End, Mid, Size);
            return;
          case "ArrowL":
            Arrow(Draw, End, X, Mid, Size);
            return;
          case "ArrowLR": /* a left arrow at the bottom and a right arrow over */
            Arrow(Draw, End, X, Mid + 0.22f * Size, Size);
            Arrow(Draw, X, End, Mid - 0.25f * Size, Size);
            return;
          case "ArrowD": /* a double arrow */
            Arrow(Draw, (X + End) / 2.0f, X, Mid, Size);
            Arrow(Draw, (X + End) / 2.0f, End, Mid, Size);
            return;
          default: { /* noverr: n over r */
            final float Small = Size * NOverRScale;
            Draw.DrawText("n", X + 0.1f * Size, Y - 0.42f * Size, Font, Small, Foreground, L);
            Draw.DrawText("r", X + 0.1f * Size, Y + 0.2f * Size, Font, Small, Foreground, L);
            return;
          }
        }
      }
    }
  }

  private static void DrawText
     (
        Painter Draw,
        String Label, /* with util/rendercard items, see CardMarkup */
        float Left,
        float Right,
        Painter.Align Align,
        CardDef.Style Style,
        int Row
     ) {
    /* draws Label on Row between Left and Right, reducing the size if it
       does not fit */
    if (Label.isEmpty())
      return;
    final List<CardMarkup.Run> Runs = CardMarkup.Parse(Label);
    final float Available = Right - Left;
    final float RowSize = RowFontSize(Style, Row);
    float Size = RowSize;
    final float LabelWidth = LabelWidth(Draw, Runs, Size);
    if (LabelWidth > Available) {
      Size = RowSize * Available / LabelWidth;
    }
    final float Width = LabelWidth(Draw, Runs, Size);
    float X =
       Align == Painter.Align.LEFT ? Left
          : Align == Painter.Align.RIGHT ? Right - Width
          : (Left + Right - Width) / 2.0f;
    for (CardMarkup.Run R : Runs) {
      DrawRun(Draw, R, X, Baseline(Style, Row), Size);
      X += RunWidth(Draw, R, Size);
    }
  }

  private static void DrawWhite
     (
        Painter Draw
     ) {
    /* the white card: the black band and slot strip, the arrow boxes and
       the lines */
    final float R = CornerRadius;
    final float Band = RowTop(CardDef.Style.WHITE, 1);
    final float Slot = CellEdge(CardDef.Style.WHITE, 5);
    Draw.FillRoundRect(0, 0, Width, Height, R, WhiteBackground);
    /* the band and the strip have the rounded corners of the card, not
       their inner corners: drawn rounded, then their inner part covered */
    Draw.FillRoundRect(0, 0, Width, Band + 2 * R, R, Foreground);
    Draw.FillRoundRect(Slot - 2 * R, 0, Width, Height, R, Foreground);
    /* one pixel more: the covers are not antialiased, the rounded rects are */
    Draw.FillRect(0, Band, Slot, Band + 2 * R + 1, WhiteBackground);
    Draw.FillRect(Slot - 2 * R - 1, Band, Slot, Height, WhiteBackground);

    final float BoxTop = WhiteBoxTop * Height, BoxBottom = WhiteBoxBottom * Height;
    final float Mid = (BoxTop + BoxBottom) / 2.0f, Half = WhiteArrowHalf * Height;
    for (int Box = 0; Box < 2; ++Box) {
      Draw.FillRect
         (
            Width * WhiteBoxes[2 * Box], BoxTop, Width * WhiteBoxes[2 * Box + 1], BoxBottom,
            WhiteBackground
         );
      final float Tip = Width * WhiteArrows[2 * Box], Base = Width * WhiteArrows[2 * Box + 1];
      Draw.FillPolygon(new float[] {Tip, Mid, Base, Mid - Half, Base, Mid + Half}, Foreground);
    }

    /* no line at the bottom: the card stops there, on the black around it */
    for (int Row = 2; Row <= 3; ++Row) {
      final float Y = RowTop(CardDef.Style.WHITE, Row);
      Draw.StrokeLine(0, Y, Slot, Y, WhiteGridWidth, Foreground);
    }
    for (int Col = 1; Col < 5; ++Col) {
      final float X = CellEdge(CardDef.Style.WHITE, Col);
      Draw.StrokeLine
         (
            X, RowTop(CardDef.Style.WHITE, 2), X, Height, WhiteGridWidth, Foreground
         );
    }
  }

  private static void DrawUser
     (
        Painter Draw
     ) {
    /* the tan card and its lines */
    Draw.FillRoundRect(0, 0, Width, Height, CornerRadius, Background);

    /* the line under the top row goes over the whole card, the others stop
       at the line before the part that goes into the card slot */
    Draw.StrokeLine(0, Height / 4.0f, Width, Height / 4.0f, GridWidth, Foreground);
    for (int Row = 2; Row < 4; ++Row) {
      Draw.StrokeLine(0, Height * Row / 4.0f, CellsWidth, Height * Row / 4.0f, GridWidth, Foreground);
    }
    Draw.StrokeLine(CellsWidth, Height / 4.0f, CellsWidth, Height, GridWidth, Foreground);
    for (int Col = 1; Col < 5; ++Col) {
      Draw.StrokeLine(CellEdge(Col), Height / 2.0f, CellEdge(Col), Height, GridWidth, Foreground);
    }
  }

  public static void Draw
     (
        Painter Draw,
        CardDef Def
     ) {
    /* draws the card at 0, 0, Width x Height pixels */
    final CardDef.Style Style = Def.CardStyle;
    if (Style == CardDef.Style.WHITE) {
      DrawWhite(Draw);
    } else {
      DrawUser(Draw);
    }

    DrawArt(Draw, Style);

    /* program id on the right, the title takes the rest of the row */
    final float Cells = CellEdge(Style, 5);
    float TitleRight = Cells - LabelMargin;
    if (!Def.Id.isEmpty()) {
      TitleRight -=
         LabelWidth(Draw, CardMarkup.Parse(Def.Id), RowFontSize(Style, 1)) + LabelMargin;
      DrawText(Draw, Def.Id, LabelMargin, Cells - LabelMargin, Painter.Align.RIGHT, Style, 1);
    }
    DrawText(Draw, Def.Title, LabelMargin, TitleRight, Painter.Align.LEFT, Style, 1);

    final float CellPad = (Style == CardDef.Style.WHITE ? WhiteGridWidth : GridWidth) * 2;
    for (int Col = 0; Col < CardDef.NrCells; ++Col) {
      final float Left = CellEdge(Style, Col) + CellPad;
      final float Right = CellEdge(Style, Col + 1) - CellPad;
      DrawText(Draw, Def.Prime[Col], Left, Right, Painter.Align.CENTER, Style, 2);
      DrawText(Draw, Def.Base[Col], Left, Right, Painter.Align.CENTER, Style, 3);
    }
  }
}
