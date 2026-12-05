/*
    ti5x desktop -- LED display

    Copyright 2011 Lawrence D'Oliveiro <ldo@geek-central.gen.nz>.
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

package net.obry.ti5x.desktop;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.Arrays;
import javax.swing.JComponent;
import javax.swing.Timer;

import net.obry.ti5x.engine.DisplaySink;
import net.obry.ti5x.face.Colors;
import net.obry.ti5x.face.DisplayFace;

final class DisplayPanel extends JComponent implements DisplaySink {
  /* the LED display, flashing as in the Android app (Display.java) */

  private int[] Showing = new int[DisplayFace.NrDigits];
  private int[] OtherShowing = Showing.clone();
  private int ShowingColor = Colors.LEDLight, OtherColor = Colors.LEDLight;
  private final Timer Flasher;

  DisplayPanel() {
    Flasher = new Timer(0, Event -> Flash());
    Flasher.setRepeats(false);
  }

  private void Flash() {
    final int[] SwapShowing = Showing;
    Showing = OtherShowing;
    OtherShowing = SwapShowing;
    final int SwapColor = ShowingColor;
    ShowingColor = OtherColor;
    OtherColor = SwapColor;
    repaint();
    Flasher.restart();
  }

  private void StartFlashing
     (
        float AnimDelay /* seconds */
     ) {
    Flasher.setInitialDelay((int) (AnimDelay * 1000.0f));
    Flasher.restart();
  }

  private void ClearAnimShowing() {
    Flasher.stop();
  }

  private void SetShowing
     (
        int[] ToShow /* sequence of segment codes */
     ) {
    ClearAnimShowing();
    DisplayFace.FromCodes(ToShow, Showing);
    ShowingColor = Colors.LEDLight;
    repaint();
  }

  @Override
  public void SetShowing
     (
        String ToShow
     ) {
    ClearAnimShowing();
    DisplayFace.FromString(ToShow, Showing);
    ShowingColor = Colors.LEDLight;
    repaint();
  }

  @Override
  public void SetShowingRunning
     (
        char Ch
     ) {
    ClearAnimShowing();
    for (int i = 0; i < OtherShowing.length; ++i) {
      OtherShowing[i] = DisplayFace.SegmentCode(i == 0 ? Ch : ' ');
    }
    SetShowing(OtherShowing);
    ShowingColor = Colors.LEDLight;
    OtherColor = Colors.LEDDim;
    StartFlashing(0.25f);
  }

  @Override
  public void SetShowingError
     (
        String ToShow
     ) {
    SetShowing(ToShow);
    Arrays.fill(OtherShowing, 0);
    ShowingColor = Colors.LEDLight;
    OtherColor = Colors.LEDLight;
    StartFlashing(0.5f);
  }

  @Override
  protected void paintComponent
     (
        Graphics G
     ) {
    final Graphics2D G2 = (Graphics2D) G.create();
    try {
      /* the parent background shows through the translucent display */
      G2.setColor(new java.awt.Color(Colors.Dark));
      G2.fillRect(0, 0, getWidth(), getHeight());
      DisplayFace.Draw(new Java2DPainter(G2), getWidth(), getHeight(), Showing, ShowingColor);
    } finally {
      G2.dispose();
    }
  }
}
