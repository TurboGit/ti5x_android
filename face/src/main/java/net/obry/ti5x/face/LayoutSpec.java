/*
    ti5x calculator face -- layout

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

public final class LayoutSpec {
  /* heights of the face parts in dp, as in the Android layouts
     (res/layout/main.xml and res/layout-large/main.xml). The keypad takes
     the rest of the height and the whole width. */

  public final float DisplayHeight;
  public final float CardHeight;

  private LayoutSpec
     (
        float DisplayHeight,
        float CardHeight
     ) {
    this.DisplayHeight = DisplayHeight;
    this.CardHeight = CardHeight;
  }

  public static final LayoutSpec Phone = new LayoutSpec(50.0f, 80.0f);
  public static final LayoutSpec Large = new LayoutSpec(90.0f, 140.0f);
}
