/*
    ti5x desktop -- dark window frame tests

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class DarkFrameTest {
  /* the parsing of the xprop outputs */

  @Test
  void Outputs() {
    assertEquals
       (
          Arrays.asList("0x1800148", "0x2200006"),
          DarkFrame.ClientIds("_NET_CLIENT_LIST(WINDOW): window id # 0x1800148, 0x2200006\n")
       );
    assertTrue(DarkFrame.ClientIds("_NET_CLIENT_LIST:  not found.\n").isEmpty());
    final String Props = "_NET_WM_PID(CARDINAL) = 12345\nWM_NAME(STRING) = \"ti5x\"\n";
    assertEquals(12345, DarkFrame.WindowPid(Props));
    assertEquals("ti5x", DarkFrame.WindowName(Props));
    assertEquals("PC-100C Printer", DarkFrame.WindowName("WM_NAME(UTF8_STRING) = \"PC-100C Printer\"\n"));
    assertEquals(-1, DarkFrame.WindowPid("_NET_WM_PID:  not found.\n"));
    assertNull(DarkFrame.WindowName("WM_NAME:  not found.\n"));
  }
}
