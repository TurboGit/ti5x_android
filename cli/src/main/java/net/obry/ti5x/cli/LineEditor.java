/*
    ti5x calculator emulator -- edition of a key script line, key by key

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

final class LineEditor {
  /* edits a key script line from the characters typed on a terminal in
     non canonical mode:

       Enter       sends the line
       Tab         sends the line followed by R/S: "75" Tab is "75 r/s",
                   handy to answer a program waiting for a number
       Backspace   deletes the last character
       Ctrl+D      on an empty line: end of input
       Ctrl+U      clears the line

     The escape sequences (arrow and function keys) are ignored. */

  static final String RunStop = "r/s";

  /* result of Feed */
  static final int NONE = 0; /* nothing to do */
  static final int CHANGED = 1; /* the line changed: redraw it */
  static final int SEND = 2; /* the line is complete: Sent() */
  static final int END = 3; /* end of input */

  private final StringBuilder Line = new StringBuilder();
  private String Sent = "";
  private int Escape = 0; /* 0 none, 1 after ESC, 2 in a CSI/SS3 sequence */

  String Current() {
    return Line.toString();
  }

  String Sent() {
    /* the line sent by the last SEND */
    return Sent;
  }

  private int Send
     (
        String Script
     ) {
    Sent = Script;
    Line.setLength(0);
    return SEND;
  }

  int Feed
     (
        char Ch
     ) {
    if (Escape == 1) {
      Escape = (Ch == '[' || Ch == 'O') ? 2 : 0;
      return NONE;
    }
    if (Escape == 2) {
      if (Ch >= 0x40 && Ch <= 0x7e)
        Escape = 0; /* final byte of the sequence */
      return NONE;
    }
    switch (Ch) {
      case '\r':
      case '\n':
        return Send(Line.toString());
      case '\t': {
        final String L = Line.toString().trim();
        return Send(L.isEmpty() ? RunStop : L + " " + RunStop);
      }
      case 0x7f: /* Backspace (DEL) */
      case 0x08: /* Ctrl+H */
        if (Line.length() == 0)
          return NONE;
        Line.setLength(Line.length() - 1);
        return CHANGED;
      case 0x15: /* Ctrl+U */
        if (Line.length() == 0)
          return NONE;
        Line.setLength(0);
        return CHANGED;
      case 0x04: /* Ctrl+D */
        return Line.length() == 0 ? END : NONE;
      case 0x1b:
        Escape = 1;
        return NONE;
      default:
        if (Ch < ' ')
          return NONE; /* other control characters */
        Line.append(Ch);
        return CHANGED;
    }
  }
}
