/*
    ti5x calculator emulator -- key entry tests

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

package net.obry.ti5x.engine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class KeypadTest {
  /* key codes as printed on the keys */
  private static final int SECOND = 21, INV = 22, LNX = 23, CLR = 25;
  private static final int LRN = 31, STO = 42, RCL = 43, OP = 69;
  private static final int DIV = 55, PLUS = 85, EQUALS = 95, RST = 81, RS = 91;
  private static final int[] DIGIT = {92, 82, 83, 84, 72, 73, 74, 62, 63, 64};

  private TestHost Host;
  private Calculator Engine;

  @BeforeEach
  void setUp() {
    Host = new TestHost();
    Engine = Host.NewCalculator();
  }

  private void Keys(int... Codes) {
    for (int Code : Codes) {
      Engine.Keys.Press(Code);
      Engine.Keys.Release(Code);
    }
  }

  private void Number(int N) {
    for (char c : Integer.toString(N).toCharArray()) {
      Keys(DIGIT[c - '0']);
    }
  }

  private String Display() {
    return Engine.Calc.CurDisplay.trim();
  }

  private void RunUntilStopped() {
    for (int i = 0; i < 10000 && Engine.Calc.TaskRunning; i++) {
      Host.RunPending(1);
    }
    assertFalse(Engine.Calc.TaskRunning, "program did not stop");
  }

  @Test
  void printerReportsEachLine() {
    /* Printer.OnChange runs once per printed line and per paper advance */
    final int PRINT = 94, ADVANCE = 93; /* 2nd +/- is Prt, 2nd . is Adv */
    final int[] Changes = {0};
    Engine.Print.OnChange = () -> Changes[0]++;
    final int Lines = Engine.Print.Content.size();
    Number(123);
    Keys(SECOND, PRINT);
    assertEquals(1, Changes[0]);
    Keys(SECOND, ADVANCE);
    assertEquals(2, Changes[0]);
    assertEquals(Lines + 2, Engine.Print.Content.size());
    assertEquals("123.", Engine.Print.BackToText(Engine.Print.Content.get(Lines)).trim());
  }

  @Test
  void addition() {
    Number(2);
    Keys(PLUS);
    Number(3);
    Keys(EQUALS);
    assertEquals("5.", Display());
  }

  @Test
  void divideByZeroIsError() {
    Number(1);
    Keys(DIV);
    Number(0);
    Keys(EQUALS);
    assertTrue(Engine.Calc.InErrorState());
    Keys(CLR);
    assertFalse(Engine.Calc.InErrorState());
  }

  @Test
  void storeAndRecall() {
    Number(7);
    Keys(STO, DIGIT[0], DIGIT[5], CLR);
    assertEquals("0", Display());
    Keys(RCL, DIGIT[0], DIGIT[5]);
    assertEquals("7.", Display());
  }

  @Test
  void secondFunction() {
    /* 2nd ln x is log */
    Number(100);
    Keys(SECOND, LNX);
    assertEquals("2.", Display());
    assertFalse(Engine.Keys.AltState);
  }

  @Test
  void inverseFunction() {
    /* INV ln x is e^x */
    Number(0);
    Keys(INV, LNX);
    assertEquals("1.", Display());
    assertFalse(Engine.Calc.InvState);
  }

  @Test
  void op95SwitchesRomMode() {
    try {
      assertTrue(Number.RomMode());
      Keys(OP, DIGIT[9], DIGIT[5]);
      assertEquals("0.", Display());
      assertFalse(Number.RomMode());
      Keys(OP, DIGIT[9], DIGIT[5]);
      assertEquals("1.", Display());
      assertTrue(Number.RomMode());
    } finally {
      Number.SetRomMode(true);
    }
  }

  @Test
  void op94SetsRomMode() {
    try {
      /* the previous mode is returned */
      Number(0);
      Keys(OP, DIGIT[9], DIGIT[4]);
      assertFalse(Number.RomMode());
      assertEquals("1.", Display());
      Number(0);
      Keys(OP, DIGIT[9], DIGIT[4]);
      assertFalse(Number.RomMode());
      assertEquals("0.", Display());
      Number(1);
      Keys(OP, DIGIT[9], DIGIT[4]);
      assertTrue(Number.RomMode());
      assertEquals("0.", Display());
      Number(2);
      Keys(OP, DIGIT[9], DIGIT[4]);
      assertTrue(Number.RomMode());
      assertTrue(Engine.Calc.InErrorState());
    } finally {
      Number.SetRomMode(true);
    }
  }

  @Test
  void op99RunsBuiltinTests() {
    Keys(OP, DIGIT[9], DIGIT[9]);
    assertEquals("51.", Display());
  }

  /* runs the program Source (util/assemble syntax) from step 000, returns
     the display */
  private String RunProgram(String Source) {
    final Assembler.Result R = Assembler.Assemble(Source);
    assertTrue(R.OK(), R.Errors.toString());
    Arrays.fill(Engine.Calc.Program, (byte) 0);
    System.arraycopy(R.Program, 0, Engine.Calc.Program, 0, R.Program.length);
    Engine.Calc.ResetLabels();
    Keys(CLR, RST, RS);
    RunUntilStopped();
    return Display();
  }

  @Test
  void ifFlagIndirectFlagAndAddress() {
    /* 2nd If flg 2nd Ind 12 2nd Ind 15: tests the flag whose number is in
       R12 and jumps to the address in R15 (step 020: displays 2), INV If
       flg jumps if the flag is not set. */
    final String Program =
         "3 sto 12 20 sto 15 %s stflg 3 %s ifflg ind 12 ind 15\n"
       + "1 r/s nop nop\n"
       + "020: 2 r/s\n";
    assertEquals("2", RunProgram(String.format(Program, "nop", "nop")));
    assertEquals("1", RunProgram(String.format(Program, "nop", "inv")));
    assertEquals("1", RunProgram(String.format(Program, "inv", "nop")));
    assertEquals("2", RunProgram(String.format(Program, "inv", "inv")));
    /* as the TI-59, only the units digit of the flag number is used: 13
       is flag 3 */
    assertEquals("2", RunProgram(String.format(Program, "nop", "nop").replace("3 sto 12", "13 sto 12")
                                                .replace("r/s nop nop", "r/s nop")));
  }

  @Test
  void pgmSbrIndirectAddressInLongerBank() {
    /* Pgm 02 SBR Ind 15 from a short library program: the address (300)
       is in program 02, longer than the calling one (RP-11 calls Pgm 54
       SBR Ind 07) */
    final Assembler.Result Caller = Assembler.Assemble("lbl a 300 sto 15 pgm 02 sbr ind 15 r/s");
    assertTrue(Caller.OK(), Caller.Errors.toString());
    final byte[] Called = new byte[310];
    Called[300] = 7;
    Called[301] = 92; /* INV SBR */
    Engine.Calc.Bank[1] = new State.ProgBank(Caller.Program, null, null);
    Engine.Calc.Bank[2] = new State.ProgBank(Called, null, null);
    final int PGM = 31, A = 11; /* 2nd LRN is Pgm */
    Keys(CLR, SECOND, PGM, DIGIT[0], DIGIT[1], A);
    RunUntilStopped();
    assertEquals("7", Display());
    assertFalse(Engine.Calc.InErrorState());
  }

  @Test
  void learnAndRunProgram() {
    /* LRN + 1 = R/S RST LRN : a counter */
    Keys(LRN, PLUS, DIGIT[1], EQUALS, RS, RST, LRN);
    assertArrayEquals
       (
          new byte[] {85, 1, 95, 91, 81, 0},
          Arrays.copyOf(Engine.Calc.Program, 6)
       );

    Keys(CLR, RST, RS);
    assertTrue(Engine.Calc.TaskRunning);
    RunUntilStopped();
    assertEquals("1.", Display());

    Keys(RS);
    RunUntilStopped();
    assertEquals("2.", Display());
  }
}
