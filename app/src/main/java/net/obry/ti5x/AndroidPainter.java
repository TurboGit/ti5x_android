/*
    Calculator face drawing on an Android Canvas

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
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Typeface;

import net.obry.ti5x.face.Painter;

class AndroidPainter implements Painter {
  /* the shared face code (net.obry.ti5x.face) draws through this. */

  private static Typeface Bold, Regular;

  private Canvas Draw;
  private final Paint FillPaint = new Paint(); /* not antialiased */
  private final Paint SmoothPaint = new Paint(); /* antialiased shapes and text */
  private final Paint BitmapPaint = new Paint();
  private final Paint LinePaint = new Paint(Paint.ANTI_ALIAS_FLAG); /* strokes */
  private final Rect TextBounds = new Rect();

  AndroidPainter
     (
        android.content.Context TheContext
     ) {
    if (Bold == null) {
      Bold = Typeface.createFromAsset(TheContext.getAssets(), "fonts/dejavusans-bold.ttf");
      Regular = Typeface.createFromAsset(TheContext.getAssets(), "fonts/dejavusans.ttf");
    }
    FillPaint.setStyle(Paint.Style.FILL);
    SmoothPaint.setStyle(Paint.Style.FILL);
    SmoothPaint.setAntiAlias(true);
    BitmapPaint.setFilterBitmap(true);
    LinePaint.setStyle(Paint.Style.STROKE);
  }

  AndroidPainter On
     (
        Canvas Draw
     ) {
    /* draws on this canvas until the next call */
    this.Draw = Draw;
    return this;
  }

  private Paint TextPaint
     (
        FontKind Font,
        float Size
     ) {
    SmoothPaint.setTypeface(Font == FontKind.BOLD ? Bold : Regular);
    SmoothPaint.setTextSize(Size);
    return SmoothPaint;
  }

  @Override
  public void FillRect(float Left, float Top, float Right, float Bottom, int Color) {
    FillPaint.setColor(Color);
    Draw.drawRect(Left, Top, Right, Bottom, FillPaint);
  }

  @Override
  public void FillRoundRect(float Left, float Top, float Right, float Bottom, float Radius, int Color) {
    SmoothPaint.setColor(Color);
    Draw.drawRoundRect(new android.graphics.RectF(Left, Top, Right, Bottom), Radius, Radius, SmoothPaint);
  }

  @Override
  public void FillPolygon(float[] XY, int Color) {
    final Path P = new Path();
    P.moveTo(XY[0], XY[1]);
    for (int i = 2; i < XY.length; i += 2) {
      P.lineTo(XY[i], XY[i + 1]);
    }
    P.close();
    SmoothPaint.setColor(Color);
    Draw.drawPath(P, SmoothPaint);
  }

  @Override
  public void DrawText(String Text, float X, float Y, FontKind Font, float Size, int Color, Align HAlign) {
    final Paint P = TextPaint(Font, Size);
    P.setColor(Color);
    P.setTextAlign
       (
          HAlign == Align.CENTER ? Paint.Align.CENTER
             : HAlign == Align.RIGHT ? Paint.Align.RIGHT
             : Paint.Align.LEFT
       );
    Draw.drawText(Text, X, Y, P);
  }

  @Override
  public void FillPath(float[][] Subpaths, int Color) {
    final Path P = new Path();
    P.setFillType(Path.FillType.EVEN_ODD);
    for (float[] XY : Subpaths) {
      P.moveTo(XY[0], XY[1]);
      for (int i = 2; i < XY.length; i += 2) {
        P.lineTo(XY[i], XY[i + 1]);
      }
      P.close();
    }
    SmoothPaint.setColor(Color);
    Draw.drawPath(P, SmoothPaint);
  }

  @Override
  public void StrokeLine(float X0, float Y0, float X1, float Y1, float Width, int Color) {
    LinePaint.setColor(Color);
    LinePaint.setStrokeWidth(Width);
    Draw.drawLine(X0, Y0, X1, Y1, LinePaint);
  }

  @Override
  public float TextWidth(String Text, FontKind Font, float Size) {
    return TextPaint(Font, Size).measureText(Text);
  }

  @Override
  public void TextBounds(String Text, FontKind Font, float Size, float[] Bounds) {
    TextPaint(Font, Size).getTextBounds(Text, 0, Text.length(), TextBounds);
    Bounds[0] = TextBounds.left;
    Bounds[1] = TextBounds.top;
    Bounds[2] = TextBounds.right;
    Bounds[3] = TextBounds.bottom;
  }

  @Override
  public void DrawImage(Object Image, float X, float Y, float Scale) {
    final Matrix Place = new Matrix();
    Place.setScale(Scale, Scale);
    Place.postTranslate(X, Y);
    Draw.drawBitmap((Bitmap) Image, Place, BitmapPaint);
  }
}
