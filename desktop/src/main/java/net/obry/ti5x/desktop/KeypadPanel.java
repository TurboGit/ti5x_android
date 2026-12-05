/*
    ti5x desktop -- keypad

    Copyright 2011-2014 Lawrence D'Oliveiro <ldo@geek-central.gen.nz>.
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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.UiState;
import net.obry.ti5x.face.Colors;
import net.obry.ti5x.face.KeypadFace;

final class KeypadPanel extends JComponent implements UiState {
  /* the keypad, handling the mouse as ButtonGrid handles a finger: pressing
     a button presses the key, sliding onto another button presses that one,
     letting go releases the key. */

  private Calculator Engine; /* set once the engine exists */
  private boolean OverlayVisible = false;
  private int SelectedButton = -1; /* key code of the button being pressed */
  private Runnable Click; /* plays the key click, null if none */
  private java.util.function.BooleanSupplier ClickOn = () -> false; /* the setting */
  private long LastClick = 0;

  KeypadPanel() {
    final MouseAdapter Mouse = new MouseAdapter() {
      @Override
      public void mousePressed(MouseEvent E) {
        if (SwingUtilities.isLeftMouseButton(E)) {
          PointerAt(E.getX(), E.getY());
        }
      }

      @Override
      public void mouseDragged(MouseEvent E) {
        if (SwingUtilities.isLeftMouseButton(E)) {
          PointerAt(E.getX(), E.getY());
        }
      }

      @Override
      public void mouseReleased(MouseEvent E) {
        if (SwingUtilities.isLeftMouseButton(E)) {
          PointerUp();
        }
      }
    };
    addMouseListener(Mouse);
    addMouseMotionListener(Mouse);
  }

  void SetClick
     (
        Runnable Click,
        java.util.function.BooleanSupplier On
     ) {
    /* the key click on each press, as ButtonGrid.DoFeedback */
    this.Click = Click;
    this.ClickOn = On;
  }

  private void Feedback() {
    if (Click != null && ClickOn.getAsBoolean()) {
      Click.run();
    }
  }

  void SetEngine
     (
        Calculator Engine
     ) {
    this.Engine = Engine;
  }

  private void PointerAt
     (
        int X,
        int Y
     ) {
    final long ThisClick = System.currentTimeMillis();
    if (ThisClick - LastClick <= 100) /* debounce */
      return;
    final int NewSelectedButton = KeypadFace.HitTest(X, Y, getWidth(), getHeight());
    if (SelectedButton != NewSelectedButton) {
      SelectedButton = NewSelectedButton;
      if (SelectedButton != -1) {
        Feedback();
        if (Engine != null) {
          Engine.Keys.Press(SelectedButton);
        }
      }
      repaint();
    }
    LastClick = ThisClick;
  }

  private void PointerUp() {
    if (SelectedButton != -1) {
      if (Engine != null) {
        Engine.Keys.Release(SelectedButton);
      }
      SelectedButton = -1;
      repaint();
    }
  }

  void KeyDown
     (
        int KeyCode /* 11 .. 95 */
     ) {
    /* a PC key is pressed: show the button down and press it */
    PointerUp(); /* if a button was held with the mouse */
    SelectedButton = KeyCode;
    Feedback();
    if (Engine != null) {
      Engine.Keys.Press(KeyCode);
    }
    repaint();
  }

  void KeyUp() {
    /* the PC key is released */
    PointerUp();
  }

  @Override
  protected void paintComponent
     (
        Graphics G
     ) {
    final Graphics2D G2 = (Graphics2D) G.create();
    try {
      G2.setColor(new java.awt.Color(Colors.Dark));
      G2.fillRect(0, 0, getWidth(), getHeight());
      KeypadFace.Draw(new Java2DPainter(G2), getWidth(), getHeight(), SelectedButton, OverlayVisible);
    } finally {
      G2.dispose();
    }
  }

  /* UiState: keypad display state saved with the calculator state */

  @Override
  public boolean GetOverlayVisible() {
    return OverlayVisible;
  }

  @Override
  public void SetOverlayVisible(boolean Visible) {
    OverlayVisible = Visible;
    repaint();
  }

  @Override
  public int GetSelectedButton() {
    return SelectedButton;
  }

  @Override
  public void SetSelectedButton(int KeyCode) {
    SelectedButton = KeyCode;
    repaint();
  }

  @Override
  public String GetFeedback() {
    /* the desktop click setting, saved with the state as the app's feedback */
    return ClickOn.getAsBoolean() ? FEEDBACK_KIND_CLICK : FEEDBACK_KIND_NONE;
  }

  @Override
  public void SetFeedback(String Kind) {
    /* ignored: the desktop setting (File > Preferences) rules */
  }
}
