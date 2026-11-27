/*
    ti5x calculator emulator -- terminal in non canonical mode (key by key input)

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

package net.obry.ti5x.cli;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class TerminalMode {
  /* switches the terminal to non canonical mode without echo with stty,
     so that the keys are read one by one (see LineEditor). The previous
     settings are restored by Restore, or when the program exits (Ctrl+C
     included). Not available without stty (e.g. on Windows): the input
     is then read line by line. */

  private static final File Tty = new File("/dev/tty");

  private String Saved = null; /* stty -g output, null when not switched */
  private Thread Hook = null;

  private static String Stty
     (
        String... Args
     )
     throws IOException, InterruptedException {
    /* runs stty on the terminal, returns its output */
    final String[] Command = new String[Args.length + 1];
    Command[0] = "stty";
    System.arraycopy(Args, 0, Command, 1, Args.length);
    final Process P = new ProcessBuilder(Command)
       .redirectInput(ProcessBuilder.Redirect.from(Tty))
       .redirectError(ProcessBuilder.Redirect.DISCARD)
       .start();
    final ByteArrayOutputStream Output = new ByteArrayOutputStream();
    try (InputStream From = P.getInputStream()) {
      final byte[] Buffer = new byte[256];
      for (int n; (n = From.read(Buffer)) > 0; ) {
        Output.write(Buffer, 0, n);
      }
    }
    if (P.waitFor() != 0) {
      throw new IOException("stty failed");
    }
    return Output.toString(StandardCharsets.UTF_8.name()).trim();
  }

  synchronized boolean Enter() {
    /* true when the terminal is now in non canonical mode */
    if (Saved != null)
      return true;
    if (!Tty.exists())
      return false;
    try {
      final String Settings = Stty("-g");
      Stty("-icanon", "-echo", "min", "1", "time", "0");
      Saved = Settings;
    } catch (IOException Failed) {
      return false;
    } catch (InterruptedException Stopped) {
      Thread.currentThread().interrupt();
      return false;
    }
    Hook = new Thread(this::RestoreSettings, "ti5x-tty");
    Runtime.getRuntime().addShutdownHook(Hook);
    return true;
  }

  private synchronized void RestoreSettings() {
    if (Saved == null)
      return;
    try {
      Stty(Saved);
    } catch (IOException Failed) {
      /* nothing more can be done */
    } catch (InterruptedException Stopped) {
      Thread.currentThread().interrupt();
    }
    Saved = null;
  }

  synchronized void Restore() {
    RestoreSettings();
    if (Hook != null) {
      try {
        Runtime.getRuntime().removeShutdownHook(Hook);
      } catch (IllegalStateException Exiting) {
        /* already running */
      }
      Hook = null;
    }
  }
}
