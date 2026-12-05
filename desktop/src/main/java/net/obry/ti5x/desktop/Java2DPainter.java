/*
    ti5x desktop -- calculator face drawing on Java2D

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

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;

import net.obry.ti5x.face.Painter;

final class Java2DPainter implements Painter {
  /* draws the face as android.graphics.Canvas does: pixel sizes, grayscale
     antialiasing, fractional text metrics, filtered bitmaps. */

  private static final Font Bold = LoadFont("fonts/dejavusans-bold.ttf");
  private static final Font Regular = LoadFont("fonts/dejavusans.ttf");

  private final Graphics2D G;

  Java2DPainter
     (
        Graphics2D G
     ) {
    this.G = G;
    G.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    G.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    G.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    G.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    G.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
  }

  private static Font LoadFont
     (
        String Name
     ) {
    try (InputStream In = Java2DPainter.class.getClassLoader().getResourceAsStream(Name)) {
      if (In != null) {
        return Font.createFont(Font.TRUETYPE_FONT, In);
      }
    } catch (Exception Failed) {
      System.err.println("ti5x: cannot load font " + Name + ": " + Failed);
    }
    return new Font(Font.SANS_SERIF, Name.contains("bold") ? Font.BOLD : Font.PLAIN, 1);
  }

  private static Font FontOf
     (
        FontKind Kind,
        float Size
     ) {
    return (Kind == FontKind.BOLD ? Bold : Regular).deriveFont(Size);
  }

  private void SetAntialias
     (
        boolean On
     ) {
    G.setRenderingHint
       (
          RenderingHints.KEY_ANTIALIASING,
          On ? RenderingHints.VALUE_ANTIALIAS_ON : RenderingHints.VALUE_ANTIALIAS_OFF
       );
  }

  private static Color ColorOf
     (
        int ARGB
     ) {
    return new Color(ARGB, true);
  }

  @Override
  public void FillRect(float Left, float Top, float Right, float Bottom, int Color) {
    SetAntialias(false);
    G.setColor(ColorOf(Color));
    G.fill(new Rectangle2D.Float(Left, Top, Right - Left, Bottom - Top));
  }

  @Override
  public void FillRoundRect(float Left, float Top, float Right, float Bottom, float Radius, int Color) {
    SetAntialias(true);
    G.setColor(ColorOf(Color));
    /* Java2D takes the arc diameters, Android the radii */
    G.fill(new RoundRectangle2D.Float(Left, Top, Right - Left, Bottom - Top, 2 * Radius, 2 * Radius));
  }

  @Override
  public void FillPolygon(float[] XY, int Color) {
    SetAntialias(true);
    final Path2D.Float P = new Path2D.Float();
    P.moveTo(XY[0], XY[1]);
    for (int i = 2; i < XY.length; i += 2) {
      P.lineTo(XY[i], XY[i + 1]);
    }
    P.closePath();
    G.setColor(ColorOf(Color));
    G.fill(P);
  }

  @Override
  public void DrawText(String Text, float X, float Y, FontKind Kind, float Size, int Color, Align HAlign) {
    if (Text.isEmpty())
      return;
    SetAntialias(true);
    final Font F = FontOf(Kind, Size);
    G.setFont(F);
    G.setColor(ColorOf(Color));
    if (HAlign != Align.LEFT) {
      /* Android aligns on the advance width */
      final float Advance = (float) F.getStringBounds(Text, G.getFontRenderContext()).getWidth();
      X -= HAlign == Align.CENTER ? Advance / 2.0f : Advance;
    }
    G.drawString(Text, X, Y);
  }

  @Override
  public void FillPath(float[][] Subpaths, int Color) {
    SetAntialias(true);
    final Path2D.Float P = new Path2D.Float(Path2D.WIND_EVEN_ODD);
    for (float[] XY : Subpaths) {
      P.moveTo(XY[0], XY[1]);
      for (int i = 2; i < XY.length; i += 2) {
        P.lineTo(XY[i], XY[i + 1]);
      }
      P.closePath();
    }
    G.setColor(ColorOf(Color));
    G.fill(P);
  }

  @Override
  public void StrokeLine(float X0, float Y0, float X1, float Y1, float Width, int Color) {
    SetAntialias(true);
    G.setColor(ColorOf(Color));
    final java.awt.Stroke Old = G.getStroke();
    G.setStroke(new java.awt.BasicStroke(Width, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER));
    G.draw(new java.awt.geom.Line2D.Float(X0, Y0, X1, Y1));
    G.setStroke(Old);
  }

  @Override
  public float TextWidth(String Text, FontKind Kind, float Size) {
    if (Text.isEmpty())
      return 0.0f;
    return (float) FontOf(Kind, Size).getStringBounds(Text, G.getFontRenderContext()).getWidth();
  }

  @Override
  public void TextBounds(String Text, FontKind Kind, float Size, float[] Bounds) {
    if (Text.isEmpty()) {
      Bounds[0] = Bounds[1] = Bounds[2] = Bounds[3] = 0.0f;
      return;
    }
    final FontRenderContext Frc = G.getFontRenderContext();
    final Rectangle2D R = FontOf(Kind, Size).createGlyphVector(Frc, Text).getVisualBounds();
    /* Paint.getTextBounds gives an integer Rect rounded outwards */
    Bounds[0] = (float) Math.floor(R.getMinX());
    Bounds[1] = (float) Math.floor(R.getMinY());
    Bounds[2] = (float) Math.ceil(R.getMaxX());
    Bounds[3] = (float) Math.ceil(R.getMaxY());
  }

  @Override
  public void DrawImage(Object Image, float X, float Y, float Scale) {
    final AffineTransform Place = new AffineTransform();
    Place.translate(X, Y);
    Place.scale(Scale, Scale);
    G.drawImage((BufferedImage) Image, Place, null);
  }
}
