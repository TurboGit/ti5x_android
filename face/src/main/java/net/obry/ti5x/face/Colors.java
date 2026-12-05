/*
    ti5x calculator face -- colours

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

public final class Colors {
  /* the face colours (ARGB). They must stay equal to the Android resources
     in app/src/main/res/values/colors.xml, checked by ColorsTest. */

  private Colors() {
  }

  /* background */
  public static final int Dark = 0xff131515;
  public static final int White = 0xffd0cdb5;

  /* display */
  public static final int LEDLight = 0xfff10a34; /* normal colour */
  public static final int LEDDim = 0xffb20727; /* dimmer version of above */
  public static final int LEDOff = 0x8031010a; /* dimmest of all, translucent */

  /* buttons */
  public static final int ButtonBrown = 0xff372826;
  public static final int ButtonYellow = 0xfffcd171;
  public static final int OverlayBlue = 0xff4d92a9;
  public static final int AltButtonColor = 0xffcca141;
  public static final int AltButtonDimColor = 0xff665020;
}
