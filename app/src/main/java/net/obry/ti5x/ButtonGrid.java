/*
    Display and interaction with calculator buttons

    Copyright 2011-2014 Lawrence D'Oliveiro <ldo@geek-central.gen.nz>.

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

import android.view.MotionEvent;

import net.obry.ti5x.face.KeypadFace;

class ButtonGrid extends android.view.View implements net.obry.ti5x.engine.UiState {
  private final android.media.SoundPool MakeNoise;
  private final android.os.Vibrator Vibrate;
  /* it appears SoundPool allocates loaded sound IDs starting from 1 */
  private int ButtonDown = 0;
  private final AndroidPainter Face;

  public int FeedbackType;
  public static final int FEEDBACK_NONE = 0;
  public static final int FEEDBACK_CLICK = 1;
  public static final int FEEDBACK_VIBRATE = 2;
  public static final int FEEDBACK_BOTH = 3;

  public boolean OverlayVisible;

  public int SelectedButton = -1; /* key code of the button being pressed */
  private boolean SecondPress = false;

  private long LastClick = 0;

  public void Reset() {
    /* resets to power-up state. */
    if (Global.Engine != null) {
      Global.Engine.Keys.Reset();
    }
    OverlayVisible = false;
    invalidate();
  }

  public void SetFeedbackType
     (
        int NewFeedbackType
     ) {
    FeedbackType = NewFeedbackType;
    /* everything else has to be set up in constructor which has access to Context object */
  }

  private void DoFeedback() {
    if (FeedbackType == FEEDBACK_CLICK || FeedbackType == FEEDBACK_BOTH) {
      if (MakeNoise != null && ButtonDown != 0) {
        MakeNoise.play(ButtonDown, 1.0f, 1.0f, 0, 0, 1.0f);
      }
    }
    if (FeedbackType == FEEDBACK_VIBRATE || FeedbackType == FEEDBACK_BOTH) {
      if (Vibrate != null) {
        Vibrate.vibrate(50);
      }
    }
  }

  public ButtonGrid
     (
        android.content.Context TheContext,
        android.util.AttributeSet TheAttributes
     ) {
    super(TheContext, TheAttributes);
    Face = new AndroidPainter(TheContext);
    MakeNoise = new android.media.SoundPool(1, android.media.AudioManager.STREAM_MUSIC, 0);
    ButtonDown = MakeNoise.load(TheContext, R.raw.button_down, 1);
    Vibrate = (android.os.Vibrator) TheContext.getSystemService(android.content.Context.VIBRATOR_SERVICE);

    setOnTouchListener
       (
          new android.view.View.OnTouchListener() {
            public boolean onTouch
               (
                  android.view.View TheView,
                  MotionEvent TheEvent
               ) {
              boolean Handled = false;
              if (!Global.BGTaskInProgress()) {
                final int EventAction = TheEvent.getAction() & (1 << MotionEvent.ACTION_POINTER_ID_SHIFT) - 1;
                switch (EventAction) {
                  case MotionEvent.ACTION_DOWN:
                    TheView.performClick();
                  case MotionEvent.ACTION_POINTER_DOWN:
                  case MotionEvent.ACTION_MOVE:
                    final long ThisClick = java.lang.System.currentTimeMillis();
                    if
                       (
                       (
                          ThisClick - LastClick > 100 /* debounce */
                             ||
                             !SecondPress && EventAction == MotionEvent.ACTION_POINTER_DOWN
                          /* no need to debounce second touch */
                       )
                          &&
                          (EventAction != MotionEvent.ACTION_MOVE || !SecondPress)
                          /* ignore move events once second finger goes down */
                       ) {
                      if (EventAction == MotionEvent.ACTION_POINTER_DOWN) {
                        SecondPress = true;
                      }
                      final int PointerIndex =
                         EventAction == MotionEvent.ACTION_POINTER_DOWN ?
                            (TheEvent.getAction() & MotionEvent.ACTION_POINTER_ID_MASK)
                               >>
                               MotionEvent.ACTION_POINTER_ID_SHIFT
                            :
                            -1;
                      final android.graphics.PointF ClickWhere =
                         EventAction == MotionEvent.ACTION_POINTER_DOWN ?
                            new android.graphics.PointF
                               (
                                  TheEvent.getX(PointerIndex),
                                  TheEvent.getY(PointerIndex)
                               )
                            :
                            new android.graphics.PointF(TheEvent.getX(), TheEvent.getY());
                      final int NewSelectedButton = KeypadFace.HitTest
                         (
                            ClickWhere.x,
                            ClickWhere.y,
                            TheView.getWidth(),
                            TheView.getHeight()
                         );
                      if (SelectedButton != NewSelectedButton) {
                        SelectedButton = NewSelectedButton;
                        if (SelectedButton != -1) {
                          DoFeedback();
                          Invoke();
                        } else {
                          SecondPress = false;
                        }
                        TheView.invalidate();
                      }
                      Handled = true;
                      LastClick = ThisClick;
                    }
                    break;
                  case MotionEvent.ACTION_UP:
                    TheView.performClick();
                  case MotionEvent.ACTION_CANCEL:
                    if (SelectedButton != -1) {
                      if (Global.Engine != null) {
                        Global.Engine.Keys.Release(SelectedButton);
                      }
                      SelectedButton = -1;
                      SecondPress = false;
                      TheView.invalidate();
                    }
                    Handled = true;
                    break;
                }
              }
              return
                 Handled;
            } /*onClick*/
          }
       );
    /* need to set myself focusable because volume up/down buttons are keys */
    setFocusable(true);
    setFocusableInTouchMode(true);
    setOnKeyListener
       (
          new android.view.View.OnKeyListener() {
            public boolean onKey
               (
                  android.view.View TheView,
                  int KeyCode,
                  android.view.KeyEvent TheEvent
               ) {
              boolean Handled = false;
              switch (TheEvent.getAction()) {
                case android.view.KeyEvent.ACTION_DOWN:
                  switch (KeyCode) {
                    case android.view.KeyEvent.KEYCODE_VOLUME_DOWN:
                      if (FeedbackType != FEEDBACK_NONE) {
                        SetFeedbackType
                           (
                              FeedbackType == FEEDBACK_CLICK ?
                                 FEEDBACK_VIBRATE
                                 :
                                 FEEDBACK_NONE
                           );
                        DoFeedback();
                        Handled = true;
                      }
                      break;
                    case android.view.KeyEvent.KEYCODE_VOLUME_UP:
                      if (FeedbackType != FEEDBACK_CLICK) {
                        SetFeedbackType
                           (
                              FeedbackType == FEEDBACK_NONE ?
                                 FEEDBACK_VIBRATE
                                 :
                                 FEEDBACK_CLICK
                           );
                        DoFeedback();
                        Handled = true;
                      }
                      break;
                  }
                  break;
                case android.view.KeyEvent.ACTION_UP:
                  switch (KeyCode) {
                    case android.view.KeyEvent.KEYCODE_VOLUME_DOWN:
                    case android.view.KeyEvent.KEYCODE_VOLUME_UP:
                      Handled = true;
                      break;
                  }
                  break;
              }
              return
                 Handled;
            } /*onKey*/
          }
       );
    OverlayVisible = false; /* the keypad state is reset by the engine */
  }

  @Override
  public void onDraw
     (
        android.graphics.Canvas Draw
     ) {
    super.onDraw(Draw);
    KeypadFace.Draw(Face.On(Draw), getWidth(), getHeight(), SelectedButton, OverlayVisible);
  }

  /* UiState: keypad display state saved with the calculator state */

  @Override
  public boolean GetOverlayVisible() {
    return OverlayVisible;
  }

  @Override
  public void SetOverlayVisible(boolean Visible) {
    OverlayVisible = Visible;
  }

  @Override
  public int GetSelectedButton() {
    return SelectedButton;
  }

  @Override
  public void SetSelectedButton(int KeyCode) {
    SelectedButton = KeyCode;
  }

  @Override
  public String GetFeedback() {
    switch (FeedbackType) {
      case FEEDBACK_VIBRATE:
        return FEEDBACK_KIND_VIBRATE;
      case FEEDBACK_BOTH:
        return FEEDBACK_KIND_BOTH;
      case FEEDBACK_NONE:
        return FEEDBACK_KIND_NONE;
      default:
        return FEEDBACK_KIND_CLICK;
    }
  }

  @Override
  public void SetFeedback(String Kind) {
    /* only records the kind, SetFeedbackType is called once loading is done */
    if (Kind.equals(FEEDBACK_KIND_NONE)) {
      FeedbackType = FEEDBACK_NONE;
    } else if (Kind.equals(FEEDBACK_KIND_VIBRATE)) {
      FeedbackType = FEEDBACK_VIBRATE;
    } else if (Kind.equals(FEEDBACK_KIND_BOTH)) {
      FeedbackType = FEEDBACK_BOTH;
    } else {
      FeedbackType = FEEDBACK_CLICK;
    }
  }

  private void Invoke() {
    if (Global.Engine != null && SelectedButton > 0) {
      Global.Engine.Keys.Press(SelectedButton);
    }
  }
}
