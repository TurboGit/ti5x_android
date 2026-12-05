/*
    ti5x calculator face -- LED display drawing

    Copyright 2011 Lawrence D'Oliveiro <ldo@geek-central.gen.nz>.
    Copyright 2015-2026 Pascal Obry <pascal@obry.net>.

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

public final class DisplayFace {
  /* the 12-digit seven-segment LED display. The hosts keep what is shown
     (segment codes per digit) and the flashing; this draws it. */

  private DisplayFace() {
  }

  /* rendering parameters */
  private static final float DigitWidth = 0.5f; /* as fraction of size */
  private static final float SegmentHalfWidth = 0.05f; /* as fraction of size */
  private static final float SegmentMargin = 0.025f; /* as fraction of size */
  private static final float Slant = 0.1f; /* tangent of slant angle to right from vertical */
  private static final float DotScale = 1.5f; /* make dot bigger than line thickness */
  public static final int NrDigits = 12;

  /*
      Segment masks are
           --- 0x001
      | 0x002    | 0x004
           --- 0x008
      | 0x010    | 0x020
           --- 0x040  . 0x100
  */
  public static int SegmentCode
     (
        char ForChar
     ) {
    /* generates a code indicating which LED segments to light up. */
    switch (ForChar) {
      case '0':
        return 0x077;
      case '1':
        return 0x024;
      case '2':
        return 0x05D;
      case '3':
        return 0x06D;
      case '4':
        return 0x02E;
      case '5':
        return 0x06B;
      case '6':
        return 0x07B;
      case '7':
        return 0x025;
      case '8':
        return 0x07F;
      case '9':
        return 0x06F;
      case '-':
        return 0x008;
      case '.':
        return 0x100;
      case ' ':
        return 0x000;
      case 'C':
        return 0x053;
      case 'E':
        return 0x05B;
      case 'c':
        return 0x058;
      case 'o':
        return 0x078;
      case 'r':
        return 0x018;
      default:
        return 0x05B; /* "E" for error */
    }
  }

  public static void FromString
     (
        String ToShow, /* sequence of digits, possibly also minus signs and spaces */
        int[] Showing /* out: NrDigits segment codes */
     ) {
    /* right-aligns the text, a dot is merged into the digit before it. */
    int j = NrDigits;
    boolean Decrement = true;
    for (int i = ToShow.length(); ; ) {
      if (i == 0 || Decrement && j == 0)
        break;
      --i;
      final char ThisCh = ToShow.charAt(i);
      if (Decrement) {
        --j;
        Showing[j] = 0;
      }
      Decrement = ThisCh != '.';
      Showing[j] |= SegmentCode(ThisCh);
    }
    while (j > 0) {
      Showing[--j] = 0;
    }
  }

  public static void FromCodes
     (
        int[] ToShow, /* sequence of segment codes */
        int[] Showing /* out: NrDigits segment codes */
     ) {
    /* right-aligns the codes. */
    final int NrToShow = Math.min(ToShow.length, NrDigits);
    final int Offset = NrDigits - NrToShow;
    for (int i = NrToShow; ; ) {
      if (i == 0)
        break;
      --i;
      Showing[i + Offset] = ToShow[i];
    }
    for (int i = Offset; ; ) {
      if (i == 0)
        break;
      --i;
      Showing[i] = SegmentCode(' ');
    }
  }

  private static void RenderSegments
     (
        Painter Draw,
        int Segments,
        float XOrigin,
        float YOrigin,
        float Size,
        int Color
     ) {
    /* renders the specified combination of LED segments and dots at the specified
       size and position, in the specified color. */
    XOrigin += Size * SegmentHalfWidth; /* so there is no overhang to the left */
    YOrigin -= Size * SegmentHalfWidth; /* so there is no overhang below */
    final float[][] ControlPoint = new float[][]
       {
           /* control points for positioning digit segments: */
          {XOrigin + Size * Slant, YOrigin - Size},
          {XOrigin + Size * (Slant + DigitWidth), YOrigin - Size},
          {XOrigin + Size * Slant / 2.0f, YOrigin - Size / 2.0f},
          {XOrigin + Size * (Slant / 2.0f + DigitWidth), YOrigin - Size / 2.0f},
          {XOrigin, YOrigin},
          {XOrigin + Size * DigitWidth, YOrigin},
           /* control point for positioning dot: */
          {XOrigin + Size * (DigitWidth * 1.2f + Slant * 0.25f), YOrigin},
       };
    final float Margin = Size * SegmentMargin;
    final float Bevel = Size * SegmentHalfWidth;
    final float XOffset1 = Slant * SegmentMargin * Size;
    final float XOffset2 = Slant * SegmentHalfWidth * Size;
    for (int i = 1; i <= 3; ++i) {
      /* render horizontal segments */
      if ((Segments & 1 << 3 * (i - 1)) != 0) {
        final float[] Left = ControlPoint[2 * i - 2];
        final float[] Right = ControlPoint[2 * i - 1];
        Draw.FillPolygon
           (
              new float[]
                 {
                    Left[0] + Margin, Left[1],
                    Left[0] + Margin + Bevel + XOffset2, Left[1] - Bevel,
                    Right[0] - Margin - Bevel + XOffset2, Right[1] - Bevel,
                    Right[0] - Margin, Right[1],
                    Right[0] - Margin - Bevel - XOffset2, Right[1] + Bevel,
                    Left[0] + Margin + Bevel - XOffset2, Left[1] + Bevel,
                 },
              Color
           );
      }
    }
    for (int Row = 1; Row <= 2; ++Row) {
      /* render vertical segments */
      for (int Col = 1; Col <= 2; ++Col) {
        if ((Segments & 1 << 3 * Row + Col - 3) != 0) {
          final float[] Top = ControlPoint[2 * Row + Col - 3];
          final float[] Bottom = ControlPoint[2 * Row + Col - 1];
          Draw.FillPolygon
             (
                new float[]
                   {
                      Top[0] - XOffset1, Top[1] + Margin,
                      Top[0] + Bevel - XOffset1 - XOffset2, Top[1] + Margin + Bevel,
                      Bottom[0] + Bevel + XOffset1 + XOffset2, Bottom[1] - Margin - Bevel,
                      Bottom[0] + XOffset1, Bottom[1] - Margin,
                      Bottom[0] - Bevel + XOffset1 + XOffset2, Bottom[1] - Margin - Bevel,
                      Top[0] - Bevel - XOffset1 - XOffset2, Top[1] + Margin + Bevel,
                   },
                Color
             );
        }
      }
    }
    /* render dot */
    if ((Segments & 1 << 8) != 0) {
      final float[] Where = ControlPoint[6];
      Draw.FillPolygon
         (
            new float[]
               {
                  Where[0] - DotScale * Bevel, Where[1],
                  Where[0] + XOffset1, Where[1] - DotScale * Bevel,
                  Where[0] + DotScale * Bevel, Where[1],
                  Where[0] - XOffset1, Where[1] + DotScale * Bevel,
               },
            Color
         );
    }
  }

  public static void Draw
     (
        Painter Draw,
        float Width,
        float Height,
        int[] Showing, /* NrDigits segment codes */
        int Color
     ) {
    Draw.FillRect(0.0f, 0.0f, Width, Height, Colors.LEDOff);
    for (int i = 0; i < Showing.length; ++i) {
      RenderSegments
         (
            Draw,
            Showing[i],
            i * Width / NrDigits,
            Height * 0.8f,
            Height * 0.6f,
            Color
         );
    }
  }
}
