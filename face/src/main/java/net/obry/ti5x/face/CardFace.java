/*
    ti5x calculator face -- label card drawing

    Copyright 2011      Lawrence D'Oliveiro <ldo@geek-central.gen.nz>.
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

public final class CardFace {
  /* the label card slot under the display. The hosts decode the card image
     and animate the card sliding in and out (by translating the drawing). */

  private CardFace() {
  }

  public static void Draw
     (
        Painter Draw,
        float Width,
        float Height,
        Object CardImage, /* host image, null if none */
        int ImageWidth,
        int ImageHeight
     ) {
    Draw.FillRect(0.0f, 0.0f, Width, Height, Colors.Dark);
    /* the red band under the display, behind the card: the card keeps its
       own colour up to its top (extended to the left for the slide
       animation) */
    Draw.FillRect(-Width, 0.0f, Width, Height * 0.25f, Colors.LEDOff);
    if (CardImage != null) {
      /* scale to fit, centred (Matrix.ScaleToFit.CENTER), the right-hand
         edge of the card disappears in the entry slot */
      final float SrcWidth = ImageWidth * 70.0f / 72.0f;
      final float SrcHeight = ImageHeight;
      final float Scale = Math.min(Width / SrcWidth, Height / SrcHeight);
      Draw.DrawImage
         (
            CardImage,
            (Width - SrcWidth * Scale) / 2.0f,
            (Height - SrcHeight * Scale) / 2.0f,
            Scale
         );
    }
  }
}
