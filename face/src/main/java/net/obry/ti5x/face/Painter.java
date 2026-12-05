/*
    ti5x calculator face -- drawing interface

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

public interface Painter {
  /* the few drawing operations the calculator face needs. The Android app
     implements them on android.graphics.Canvas, the desktop on Java2D, so
     both draw the same face from the same code. Coordinates are in pixels,
     colours are ARGB. */

  enum FontKind {
    BOLD,   /* dejavusans-bold.ttf: button labels */
    REGULAR /* dejavusans.ttf: 2nd functions and overlay codes */
  }

  enum Align {
    LEFT,   /* text starts at x */
    CENTER, /* text is centred horizontally on x */
    RIGHT   /* text ends at x */
  }

  void FillRect
     (
        float Left,
        float Top,
        float Right,
        float Bottom,
        int Color
     ); /* not antialiased, as an Android Paint with default flags */

  void FillRoundRect
     (
        float Left,
        float Top,
        float Right,
        float Bottom,
        float Radius,
        int Color
     ); /* antialiased */

  void FillPolygon
     (
        float[] XY, /* x0, y0, x1, y1, ... */
        int Color
     ); /* antialiased, closed path */

  void DrawText
     (
        String Text,
        float X,
        float Y, /* baseline */
        FontKind Font,
        float Size, /* pixels, as Paint.setTextSize */
        int Color,
        Align HAlign
     ); /* antialiased */

  void FillPath
     (
        float[][] Subpaths, /* closed polygons, each x0, y0, x1, y1, ... */
        int Color
     ); /* antialiased, even-odd rule (the holes of letters stay open) */

  void StrokeLine
     (
        float X0,
        float Y0,
        float X1,
        float Y1,
        float Width,
        int Color
     ); /* antialiased, butt ends */

  float TextWidth
     (
        String Text,
        FontKind Font,
        float Size
     ); /* the advance width, as Paint.measureText */

  void TextBounds
     (
        String Text,
        FontKind Font,
        float Size,
        float[] Bounds /* out: left, top, right, bottom relative to the origin
                          on the baseline, as Paint.getTextBounds */
     );

  void DrawImage
     (
        Object Image, /* host image (Bitmap, BufferedImage) */
        float X,
        float Y,
        float Scale
     ); /* draws the whole image with its top-left corner at X, Y, scaled and
           filtered */
}
