/*
    Calculator display area

    Copyright 2011-2012 Lawrence D'Oliveiro <ldo@geek-central.gen.nz>.
    Copyright 2015-2018 Pascal Obry <pascal@obry.net>.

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

import java.util.Arrays;

import net.obry.ti5x.face.DisplayFace;

class Display extends android.view.View implements net.obry.ti5x.engine.DisplaySink {
  private static final int NrDigits = DisplayFace.NrDigits;
  private final int LEDLight, LEDDim;
  private int[] Showing;
  private int[] OtherShowing;
  private int ShowingColor, OtherColor;
  private float AnimDelay;
  private final android.os.Handler Idler;
  private Runnable IdleTask = null;
  private final AndroidPainter Face;

  public Display
     (
        android.content.Context TheContext,
        android.util.AttributeSet TheAttributes
     ) {
    super(TheContext, TheAttributes);
    final android.content.res.Resources Res = TheContext.getResources();
    LEDLight = Res.getColor(R.color.led_light);
    LEDDim = Res.getColor(R.color.led_dim);
    Showing = new int[NrDigits];
    for (int i = 0; i < NrDigits; ++i) {
      Showing[i] = 0;
    }
    OtherShowing = Showing.clone();
    Idler = new android.os.Handler();
    Face = new AndroidPainter(TheContext);
  }

  private void SetShowing
     (
        int[] ToShow /* sequence of segment codes */
     ) {
    ClearAnimShowing();
    DisplayFace.FromCodes(ToShow, Showing);
    ShowingColor = LEDLight;
    invalidate();
  }

  public void SetShowing
     (
        String ToShow /* sequence of digits, possibly also minus signs and spaces */
     ) {
    ClearAnimShowing();
    DisplayFace.FromString(ToShow, Showing);
    ShowingColor = LEDLight;
    invalidate();
  }

  class Flashing implements Runnable {
    public void run() {
      final int[] SwapShowing = Showing;
      Showing = OtherShowing;
      OtherShowing = SwapShowing;
      final int SwapColor = ShowingColor;
      ShowingColor = OtherColor;
      OtherColor = SwapColor;
      invalidate();
      if (IdleTask != null) {
        Idler.postDelayed(IdleTask, (int) (AnimDelay * 1000.0f));
      }
    }
  }

  private void ClearAnimShowing() {
    if (IdleTask != null) {
      Idler.removeCallbacks(IdleTask);
      IdleTask = null;
    }
  }

  public void SetShowingRunning
     (
        char Ch
     ) {
    ClearAnimShowing();
    for (int i = 0; i < OtherShowing.length; ++i) {
      OtherShowing[i] = DisplayFace.SegmentCode(i == 0 ? Ch : ' ');
    }
    SetShowing(OtherShowing);
    ShowingColor = LEDLight;
    OtherColor = LEDDim;
    AnimDelay = 0.25f;
    IdleTask = new Flashing();
    Idler.postDelayed(IdleTask, (int) (AnimDelay * 1000.0f));
  }

  public void SetShowingError
     (
        String ToShow
     ) {
    SetShowing(ToShow);
    Arrays.fill(OtherShowing, 0);
    ShowingColor = LEDLight;
    OtherColor = LEDLight;
    AnimDelay = 0.5f;
    IdleTask = new Flashing();
    Idler.postDelayed(IdleTask, (int) (AnimDelay * 1000.0f));
  }

  @Override
  public void onDraw
     (
        android.graphics.Canvas Draw
     ) {
    super.onDraw(Draw);
    DisplayFace.Draw(Face.On(Draw), getWidth(), getHeight(), Showing, ShowingColor);
  }
}
