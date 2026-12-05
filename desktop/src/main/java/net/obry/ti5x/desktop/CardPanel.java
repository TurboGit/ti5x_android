/*
    ti5x desktop -- label card

    Copyright 2011      Lawrence D'Oliveiro <ldo@geek-central.gen.nz>.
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
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.Timer;

import net.obry.ti5x.engine.HelpSink;
import net.obry.ti5x.face.CardFace;
import net.obry.ti5x.face.Colors;

final class CardPanel extends JComponent implements HelpSink {
  /* the label card of the selected program. A new card slides the old one
     out to the right, then slides in from the right (LabelCard.java). */

  private static final int SlideDuration = 500; /* milliseconds */

  private BufferedImage CardImage, NewCardImage;
  private byte[] Help;

  private final Timer Animator;
  private long AnimStart;
  private boolean SlidingIn; /* else sliding out */
  private float SlideOffset = 0.0f; /* fraction of the width, 0 when in place */

  private Runnable OnClick, OnLongPress; /* as the app's LabelCard */
  private final Timer LongPress;
  private boolean LongPressed;

  CardPanel() {
    Animator = new Timer(15, Event -> Animate());
    LongPress = new Timer(500, Event -> {
      LongPressed = true;
      if (OnLongPress != null) {
        OnLongPress.run();
      }
    });
    LongPress.setRepeats(false);
    addMouseListener(new java.awt.event.MouseAdapter() {
      @Override
      public void mousePressed(java.awt.event.MouseEvent E) {
        if (javax.swing.SwingUtilities.isLeftMouseButton(E)) {
          LongPressed = false;
          LongPress.restart();
        }
      }

      @Override
      public void mouseReleased(java.awt.event.MouseEvent E) {
        if (javax.swing.SwingUtilities.isLeftMouseButton(E)) {
          LongPress.stop();
          if (!LongPressed && contains(E.getPoint()) && OnClick != null) {
            OnClick.run();
          }
        }
      }
    });
  }

  void SetActions
     (
        Runnable OnClick, /* a click: the program help, else the card editor */
        Runnable OnLongPress /* the mouse held down: the card editor */
     ) {
    this.OnClick = OnClick;
    this.OnLongPress = OnLongPress;
  }

  byte[] GetHelp() {
    return Help;
  }

  private static float Interpolate
     (
        float t
     ) {
    /* AccelerateDecelerateInterpolator, the Android default */
    return (float) (Math.cos((t + 1) * Math.PI) / 2.0) + 0.5f;
  }

  private void Animate() {
    final float t = Math.min(1.0f, (System.nanoTime() / 1_000_000L - AnimStart) / (float) SlideDuration);
    final float Done = Interpolate(t);
    SlideOffset = SlidingIn ? 1.0f - Done : Done;
    if (t >= 1.0f) {
      if (SlidingIn) {
        Animator.stop();
        SlideOffset = 0.0f;
      } else {
        SlideInNewCard();
      }
    }
    repaint();
  }

  private void StartSlide
     (
        boolean In
     ) {
    SlidingIn = In;
    AnimStart = System.nanoTime() / 1_000_000L;
    SlideOffset = In ? 1.0f : 0.0f;
    Animator.start();
  }

  private void SlideInNewCard() {
    Animator.stop();
    CardImage = NewCardImage;
    SlideOffset = 0.0f;
    if (CardImage != null) {
      StartSlide(true);
    }
    repaint();
  }

  @Override
  public void SetHelp
     (
        byte[] NewCardData, /* PNG image, can be null */
        byte[] NewHelp
     ) {
    BufferedImage Decoded = null;
    if (NewCardData != null) {
      try {
        Decoded = ImageIO.read(new ByteArrayInputStream(NewCardData));
      } catch (IOException Failed) {
        Decoded = null;
      }
    }
    NewCardImage = Decoded;
    if (CardImage != null) {
      StartSlide(false);
    } else if (NewCardImage != null) {
      SlideInNewCard();
    }
    Help = NewHelp;
  }

  @Override
  protected void paintComponent
     (
        Graphics G
     ) {
    final Graphics2D G2 = (Graphics2D) G.create();
    try {
      /* the parent background, seen while the card slides */
      G2.setColor(new java.awt.Color(Colors.Dark));
      G2.fillRect(0, 0, getWidth(), getHeight());
      G2.translate(SlideOffset * getWidth(), 0.0);
      CardFace.Draw
         (
            new Java2DPainter(G2),
            getWidth(),
            getHeight(),
            CardImage,
            CardImage != null ? CardImage.getWidth() : 0,
            CardImage != null ? CardImage.getHeight() : 0
         );
    } finally {
      G2.dispose();
    }
  }
}
