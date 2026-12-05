/*
    ti5x desktop -- key click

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

import java.io.BufferedInputStream;
import java.io.InputStream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

final class ClickSound {
  /* plays the key click of the app (res/raw/button_down.wav, bundled as
     sounds/button_down.wav): any PCM WAV file Java can play, so the sound
     can be replaced without changing this. The clip is opened once at start,
     so the first click is not late; each press restarts it. Silent, without
     error, when there is no audio device or no sound file, as the app when
     its SoundPool fails. */

  static final String Resource = "sounds/button_down.wav";

  private final Clip Sound; /* null if silent */

  ClickSound() {
    Clip Opened = null;
    try (InputStream In = ClickSound.class.getClassLoader().getResourceAsStream(Resource)) {
      if (In != null) {
        try (AudioInputStream Audio = AudioSystem.getAudioInputStream(new BufferedInputStream(In))) {
          Opened = AudioSystem.getClip();
          Opened.open(Audio);
        }
      }
    } catch (Exception | LinkageError NoSound) {
      if (Opened != null) {
        Opened.close();
      }
      Opened = null;
    }
    Sound = Opened;
  }

  boolean Available() {
    return Sound != null;
  }

  void Play() {
    if (Sound == null)
      return;
    Sound.stop();
    Sound.setFramePosition(0);
    Sound.start();
  }
}
