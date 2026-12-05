/*
    Draws a simple user label card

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

package net.obry.ti5x;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import net.obry.ti5x.engine.CardDef;

/* The user label card (see net.obry.ti5x.face.CardRenderer, shared with the
   desktop) as an Android bitmap. */

class CardRenderer {
  static final int Width = net.obry.ti5x.face.CardRenderer.Width;
  static final int Height = net.obry.ti5x.face.CardRenderer.Height;

  static Bitmap Render
     (
        android.content.Context ctx,
        CardDef Def
     ) {
    final Bitmap Result = Bitmap.createBitmap(Width, Height, Bitmap.Config.ARGB_8888);
    net.obry.ti5x.face.CardRenderer.Draw(new AndroidPainter(ctx).On(new Canvas(Result)), Def);
    return Result;
  }

  static byte[] ToPng
     (
        Bitmap Image
     ) {
    final java.io.ByteArrayOutputStream Out = new java.io.ByteArrayOutputStream();
    Image.compress(Bitmap.CompressFormat.PNG, 100, Out);
    return Out.toByteArray();
  }
}
