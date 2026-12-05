/*
    ti5x desktop -- the calculator face: display, label card and keypad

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

import java.awt.Dimension;
import java.awt.Graphics;
import javax.swing.JComponent;

import net.obry.ti5x.face.Colors;
import net.obry.ti5x.face.KeypadFace;
import net.obry.ti5x.face.LayoutSpec;

final class FacePanel extends JComponent {
  /* lays out the face as res/layout/main.xml does on a phone in portrait:
     the display and the label card at the top with their heights in dp, the
     keypad below them over the rest of the height and the whole width. The
     face keeps the proportions of the reference phone (a Pixel 5: 1080 x 1994
     pixels under the action bar, at 440 dpi) and is scaled to fit the window,
     centred on the dark background. At that size it is the same, pixel for
     pixel, as the Android app on the reference phone. */

  static final int RefWidth = 1080; /* pixels */
  static final int RefHeight = 1994; /* pixels */
  static final float RefDensity = 440.0f / 160.0f; /* pixels per dp */

  /* the default window size: the reference face at 1 pixel per dp */
  static final int BaseWidth = Math.round(RefWidth / RefDensity);
  static final int BaseHeight = Math.round(RefHeight / RefDensity);

  final DisplayPanel Display = new DisplayPanel();
  final CardPanel Card = new CardPanel();
  final KeypadPanel Keypad = new KeypadPanel();
  private final LayoutSpec Spec = LayoutSpec.Phone;

  FacePanel() {
    setLayout(null);
    add(Display);
    add(Card);
    add(Keypad);
    setOpaque(true);
    setPreferredSize(new Dimension(BaseWidth, BaseHeight));
  }

  @Override
  public void doLayout() {
    final float Fit = Math.min(getWidth() / (float) RefWidth, getHeight() / (float) RefHeight);
    final int FaceWidth = Math.min(getWidth(), Math.round(RefWidth * Fit));
    final int FaceHeight = Math.min(getHeight(), Math.round(RefHeight * Fit));
    final int Left = (getWidth() - FaceWidth) / 2;
    final int Top = (getHeight() - FaceHeight) / 2;
    /* dp to pixels as Android does: (int) (dp * density + 0.5) */
    final float Density = RefDensity * Fit;
    final int DisplayHeight = (int) (Spec.DisplayHeight * Density + 0.5f);
    final int CardHeight = (int) (Spec.CardHeight * Density + 0.5f);
    /* on the phone the navigation bar is below the keypad; on the desktop
       the bottom row would touch the window border. Add a bottom margin so
       that the space under the last buttons is the space beside the first
       and last columns: with K the keypad height, a button ends at 0.95 of
       its cell, so  Pad + 0.05 K / 9 = 0.175 FaceWidth / 5,  K = Avail - Pad */
    final int Avail = FaceHeight - DisplayHeight - CardHeight;
    final float Side = KeypadFace.ButtonSideMargin * FaceWidth / KeypadFace.NrButtonCols;
    final float BottomRatio = KeypadFace.ButtonBottomMargin / KeypadFace.NrButtonRows;
    final int Pad = Math.max(0, Math.round((Side - BottomRatio * Avail) / (1.0f - BottomRatio)));
    Display.setBounds(Left, Top, FaceWidth, DisplayHeight);
    Card.setBounds(Left, Top + DisplayHeight, FaceWidth, CardHeight);
    Keypad.setBounds
       (
          Left,
          Top + DisplayHeight + CardHeight,
          FaceWidth,
          Avail - Pad
       );
  }

  @Override
  protected void paintComponent
     (
        Graphics G
     ) {
    G.setColor(new java.awt.Color(Colors.Dark));
    G.fillRect(0, 0, getWidth(), getHeight());
  }
}
