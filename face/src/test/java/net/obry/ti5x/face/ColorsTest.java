/*
    ti5x calculator face -- colours test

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

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

class ColorsTest {
  /* the face colours must be those of the Android resources */

  private static Map<String, Integer> AndroidColors() throws Exception {
    final File Xml = new File("../app/src/main/res/values/colors.xml");
    assertTrue(Xml.isFile(), "missing " + Xml);
    final NodeList Nodes = DocumentBuilderFactory.newInstance()
       .newDocumentBuilder().parse(Xml).getElementsByTagName("color");
    final Map<String, Integer> Result = new HashMap<>();
    for (int i = 0; i < Nodes.getLength(); ++i) {
      final Element E = (Element) Nodes.item(i);
      String Hex = E.getTextContent().trim().substring(1);
      if (Hex.length() == 6) {
        Hex = "ff" + Hex;
      }
      Result.put(E.getAttribute("name"), (int) Long.parseLong(Hex, 16));
    }
    return Result;
  }

  @Test
  void SameAsAndroid() throws Exception {
    final Map<String, Integer> C = AndroidColors();
    assertEquals(C.get("dark"), Colors.Dark);
    assertEquals(C.get("white"), Colors.White);
    assertEquals(C.get("led_light"), Colors.LEDLight);
    assertEquals(C.get("led_dim"), Colors.LEDDim);
    assertEquals(C.get("led_off"), Colors.LEDOff);
    assertEquals(C.get("button_brown"), Colors.ButtonBrown);
    assertEquals(C.get("button_yellow"), Colors.ButtonYellow);
    assertEquals(C.get("overlay_blue"), Colors.OverlayBlue);
    assertEquals(C.get("alt_button_color"), Colors.AltButtonColor);
    assertEquals(C.get("alt_button_dim_color"), Colors.AltButtonDimColor);
  }
}
