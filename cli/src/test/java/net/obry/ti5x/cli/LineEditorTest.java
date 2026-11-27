/*
    ti5x calculator emulator -- tests of the key by key line edition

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

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LineEditorTest {

  private final LineEditor Editor = new LineEditor();

  private int Type
     (
        String Keys
     ) {
    /* feeds Keys, returns the result of the last one */
    int Result = LineEditor.NONE;
    for (char Ch : Keys.toCharArray()) {
      Result = Editor.Feed(Ch);
    }
    return Result;
  }

  @Test
  void enterSendsTheLine() {
    assertEquals(LineEditor.CHANGED, Type("75 sto 01"));
    assertEquals("75 sto 01", Editor.Current());
    assertEquals(LineEditor.SEND, Type("\r"));
    assertEquals("75 sto 01", Editor.Sent());
    assertEquals("", Editor.Current());
    assertEquals(LineEditor.SEND, Type("\n"));
    assertEquals("", Editor.Sent());
  }

  @Test
  void tabAddsRunStop() {
    assertEquals(LineEditor.SEND, Type("75\t"));
    assertEquals("75 r/s", Editor.Sent());
    assertEquals(LineEditor.SEND, Type("  \t"));
    assertEquals("r/s", Editor.Sent());
  }

  @Test
  void backspaceAndClear() {
    Type("752");
    assertEquals(LineEditor.CHANGED, Type("\u007f"));
    assertEquals("75", Editor.Current());
    Type("\b\b");
    assertEquals(LineEditor.NONE, Type("\u007f"));
    Type("12");
    assertEquals(LineEditor.CHANGED, Type("\u0015"));
    assertEquals("", Editor.Current());
  }

  @Test
  void escapeSequencesIgnored() {
    Type("7\u001b[A\u001b[1;5C\u001bOP5");
    assertEquals("75", Editor.Current());
  }

  @Test
  void ctrlDEndsOnEmptyLine() {
    Type("7");
    assertEquals(LineEditor.NONE, Type("\u0004"));
    Type("\b");
    assertEquals(LineEditor.END, Type("\u0004"));
  }
}
