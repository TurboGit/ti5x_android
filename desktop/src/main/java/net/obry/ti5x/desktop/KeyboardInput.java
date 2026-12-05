/*
    ti5x desktop -- PC keyboard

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

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import javax.swing.Timer;

final class KeyboardInput extends KeyAdapter {
  /* maps the PC keyboard to the calculator keys. A key held down shows its
     button pressed, as with the mouse. Typed characters (digits, operators)
     follow the keyboard layout; the other keys are found by key code. */

  private static final int Second = 21;

  static final String[][] Help =
     {
        /* PC key, calculator key: shown in the menu */
        {"0 .. 9  .  ,", "digits, decimal point"},
        {"+  -  *  /", "+  -  ×  ÷"},
        {"=  Enter", "="},
        {"(  )  ^", "(  )  yˣ"},
        {"F1 .. F5", "A .. E"},
        {"Shift+F1 .. F5", "A´ .. E´"},
        {"Tab", "2nd"},
        {"I", "INV"},
        {"L", "LRN"},
        {"S  R  M", "STO  RCL  SUM"},
        {"G  B", "GTO  SBR"},
        {"E", "EE"},
        {"N", "+/-"},
        {"T", "x⇌t"},
        {"Space", "R/S"},
        {"Home", "RST"},
        {"Page Down  Page Up", "SST  BST"},
        {"Backspace", "CE"},
        {"Escape  Delete", "CLR"},
     };

  private static final Map<Character, Integer> ByChar = new HashMap<>();
  private static final Map<Integer, Integer> ByCode = new HashMap<>();

  static {
    final int[] Digits = {92, 82, 83, 84, 72, 73, 74, 62, 63, 64};
    for (int i = 0; i < 10; ++i) {
      ByChar.put((char) ('0' + i), Digits[i]);
    }
    ByChar.put('.', 93);
    ByChar.put(',', 93);
    ByChar.put('+', 85);
    ByChar.put('-', 75);
    ByChar.put('*', 65);
    ByChar.put('/', 55);
    ByChar.put('=', 95);
    ByChar.put('(', 53);
    ByChar.put(')', 54);
    ByChar.put('^', 45);

    ByCode.put(KeyEvent.VK_ENTER, 95);
    ByCode.put(KeyEvent.VK_F1, 11);
    ByCode.put(KeyEvent.VK_F2, 12);
    ByCode.put(KeyEvent.VK_F3, 13);
    ByCode.put(KeyEvent.VK_F4, 14);
    ByCode.put(KeyEvent.VK_F5, 15);
    ByCode.put(KeyEvent.VK_TAB, Second);
    ByCode.put(KeyEvent.VK_I, 22);
    ByCode.put(KeyEvent.VK_L, 31);
    ByCode.put(KeyEvent.VK_S, 42);
    ByCode.put(KeyEvent.VK_R, 43);
    ByCode.put(KeyEvent.VK_M, 44);
    ByCode.put(KeyEvent.VK_G, 61);
    ByCode.put(KeyEvent.VK_B, 71);
    ByCode.put(KeyEvent.VK_E, 52);
    ByCode.put(KeyEvent.VK_N, 94);
    ByCode.put(KeyEvent.VK_T, 32);
    ByCode.put(KeyEvent.VK_SPACE, 91);
    ByCode.put(KeyEvent.VK_HOME, 81);
    ByCode.put(KeyEvent.VK_PAGE_DOWN, 41);
    ByCode.put(KeyEvent.VK_PAGE_UP, 51);
    ByCode.put(KeyEvent.VK_BACK_SPACE, 24);
    ByCode.put(KeyEvent.VK_ESCAPE, 25);
    ByCode.put(KeyEvent.VK_DELETE, 25);
  }

  private final KeypadPanel Keypad;
  private int HeldKey = KeyEvent.VK_UNDEFINED; /* PC key holding a button down */
  private final Timer ReleaseLater;

  KeyboardInput
     (
        KeypadPanel Keypad
     ) {
    this.Keypad = Keypad;
    /* X11 auto-repeat sends release/press pairs: act on a release only when
       no press of the same key follows at once */
    ReleaseLater = new Timer(30, Event -> Release());
    ReleaseLater.setRepeats(false);
  }

  private void Release() {
    ReleaseLater.stop();
    if (HeldKey != KeyEvent.VK_UNDEFINED) {
      HeldKey = KeyEvent.VK_UNDEFINED;
      Keypad.KeyUp();
    }
  }

  private static int CalcKey
     (
        KeyEvent E
     ) {
    /* the calculator key for this PC key, -1 if none */
    if (E.isControlDown() || E.isAltDown() || E.isMetaDown())
      return -1;
    final Integer ByCodeKey = ByCode.get(E.getKeyCode());
    if (ByCodeKey != null)
      return ByCodeKey;
    final char Ch = E.getKeyChar();
    final Integer ByCharKey = Ch != KeyEvent.CHAR_UNDEFINED ? ByChar.get(Ch) : null;
    return ByCharKey != null ? ByCharKey : -1;
  }

  @Override
  public void keyPressed(KeyEvent E) {
    if (E.getKeyCode() == HeldKey) {
      /* auto-repeat: the key is still down */
      ReleaseLater.stop();
      E.consume();
      return;
    }
    final int Key = CalcKey(E);
    if (Key < 0)
      return;
    E.consume();
    Release(); /* another key still held */
    final int Code = E.getKeyCode();
    if (Code >= KeyEvent.VK_F1 && Code <= KeyEvent.VK_F5 && E.isShiftDown()) {
      /* A´ .. E´: 2nd then the key */
      Keypad.KeyDown(Second);
      Keypad.KeyUp();
    }
    HeldKey = Code;
    Keypad.KeyDown(Key);
  }

  @Override
  public void keyReleased(KeyEvent E) {
    if (E.getKeyCode() == HeldKey) {
      E.consume();
      ReleaseLater.restart();
    }
  }
}
