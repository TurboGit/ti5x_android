/*
    ti5x desktop -- icons from the Android vector drawables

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
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Icon;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

final class VectorIcon implements Icon {
  /* draws an Android vector drawable (res/drawable/*.xml, bundled as
     icons/*.xml): its paths filled in the tint colour, so the desktop shows
     the same icons as the app. Only the path commands used by the Material
     icons are handled (M L H V C S Z, absolute and relative). */

  private final Path2D.Float Shape = new Path2D.Float(Path2D.WIND_NON_ZERO);
  private final float ViewportWidth, ViewportHeight;
  private final int Size; /* pixels */
  private final Color Tint;

  private VectorIcon
     (
        float ViewportWidth,
        float ViewportHeight,
        int Size,
        Color Tint
     ) {
    this.ViewportWidth = ViewportWidth;
    this.ViewportHeight = ViewportHeight;
    this.Size = Size;
    this.Tint = Tint;
  }

  static Icon Load
     (
        String Name, /* e.g. "ic_arrow_up" */
        int Size /* pixels, 24 as the app's 24dp */
     ) {
    /* null if the icon is not bundled or cannot be read */
    try (InputStream In = VectorIcon.class.getClassLoader().getResourceAsStream("icons/" + Name + ".xml")) {
      if (In == null)
        return null;
      final DocumentBuilderFactory Factory = DocumentBuilderFactory.newInstance();
      Factory.setNamespaceAware(true); /* the attributes are android:... */
      final Element Vector = Factory.newDocumentBuilder().parse(In).getDocumentElement();
      final String Ns = "http://schemas.android.com/apk/res/android";
      final String TintAttr = Vector.getAttributeNS(Ns, "tint");
      final VectorIcon Result = new VectorIcon
         (
            Float.parseFloat(Vector.getAttributeNS(Ns, "viewportWidth")),
            Float.parseFloat(Vector.getAttributeNS(Ns, "viewportHeight")),
            Size,
            TintAttr.startsWith("#") ? Color.decode(TintAttr) : Color.BLACK
         );
      final NodeList Paths = Vector.getElementsByTagName("path");
      for (int i = 0; i < Paths.getLength(); ++i) {
        Result.AddPath(((Element) Paths.item(i)).getAttributeNS(Ns, "pathData"));
      }
      return Result;
    } catch (Exception Failed) {
      return null;
    }
  }

  static Icon FromPath
     (
        String PathData, /* in a 24 x 24 viewport, as the Material icons */
        int Size
     ) {
    /* an icon the app does not have (black, as the app icons tint) */
    final VectorIcon Result = new VectorIcon(24.0f, 24.0f, Size, Color.BLACK);
    Result.AddPath(PathData);
    return Result;
  }

  private static List<Object> Tokens
     (
        String Data
     ) {
    /* commands (Character) and numbers (Float) */
    final List<Object> Result = new ArrayList<>();
    int i = 0;
    while (i < Data.length()) {
      final char c = Data.charAt(i);
      if (Character.isLetter(c) && c != 'e' && c != 'E') {
        Result.add(c);
        ++i;
      } else if (c == '-' || c == '.' || Character.isDigit(c)) {
        int j = i + 1;
        boolean Dot = c == '.';
        while (j < Data.length()) {
          final char d = Data.charAt(j);
          if (Character.isDigit(d)) {
            ++j;
          } else if (d == '.' && !Dot) {
            Dot = true;
            ++j;
          } else if ((d == 'e' || d == 'E') && j + 1 < Data.length()) {
            j += Data.charAt(j + 1) == '-' ? 2 : 1;
          } else {
            break;
          }
        }
        Result.add(Float.parseFloat(Data.substring(i, j)));
        i = j;
      } else {
        ++i; /* separators */
      }
    }
    return Result;
  }

  private void AddPath
     (
        String Data
     ) {
    final List<Object> T = Tokens(Data);
    float x = 0, y = 0, StartX = 0, StartY = 0, CtrlX = 0, CtrlY = 0;
    char Cmd = 'M';
    int i = 0;
    while (i < T.size()) {
      if (T.get(i) instanceof Character) {
        Cmd = (Character) T.get(i++);
        if (Cmd == 'Z' || Cmd == 'z') {
          Shape.closePath();
          x = StartX;
          y = StartY;
          continue;
        }
      }
      final boolean Rel = Character.isLowerCase(Cmd);
      final float Ox = Rel ? x : 0, Oy = Rel ? y : 0;
      switch (Character.toUpperCase(Cmd)) {
        case 'M':
          x = Ox + (Float) T.get(i++);
          y = Oy + (Float) T.get(i++);
          Shape.moveTo(x, y);
          StartX = x;
          StartY = y;
          Cmd = Rel ? 'l' : 'L'; /* more pairs are line-tos */
          break;
        case 'L':
          x = Ox + (Float) T.get(i++);
          y = Oy + (Float) T.get(i++);
          Shape.lineTo(x, y);
          break;
        case 'H':
          x = Ox + (Float) T.get(i++);
          Shape.lineTo(x, y);
          break;
        case 'V':
          y = Oy + (Float) T.get(i++);
          Shape.lineTo(x, y);
          break;
        case 'C': {
          final float X1 = Ox + (Float) T.get(i++), Y1 = Oy + (Float) T.get(i++);
          CtrlX = Ox + (Float) T.get(i++);
          CtrlY = Oy + (Float) T.get(i++);
          x = Ox + (Float) T.get(i++);
          y = Oy + (Float) T.get(i++);
          Shape.curveTo(X1, Y1, CtrlX, CtrlY, x, y);
          continue; /* keep the control point for S */
        }
        case 'S': {
          final float X1 = 2 * x - CtrlX, Y1 = 2 * y - CtrlY;
          CtrlX = Ox + (Float) T.get(i++);
          CtrlY = Oy + (Float) T.get(i++);
          x = Ox + (Float) T.get(i++);
          y = Oy + (Float) T.get(i++);
          Shape.curveTo(X1, Y1, CtrlX, CtrlY, x, y);
          continue;
        }
        default:
          return; /* not used by the icons */
      }
      CtrlX = x;
      CtrlY = y;
    }
  }

  @Override
  public void paintIcon(Component C, Graphics G, int X, int Y) {
    final Graphics2D G2 = (Graphics2D) G.create();
    try {
      G2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      G2.translate(X, Y);
      G2.scale(Size / ViewportWidth, Size / ViewportHeight);
      G2.setColor(C != null && !C.isEnabled() ? new Color(Tint.getRed(), Tint.getGreen(), Tint.getBlue(), 0x60) : Tint);
      G2.fill(Shape);
    } finally {
      G2.dispose();
    }
  }

  @Override
  public int getIconWidth() {
    return Size;
  }

  @Override
  public int getIconHeight() {
    return Size;
  }
}
