/*
    The calculation state, number entry and programs.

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

package net.obry.ti5x.engine;


class Tester {
  private final Calculator Engine;
  private State Calc;

  public Tester
     (
        Calculator Engine
     ) {
    this.Engine = Engine;
  }


  private final static String SMALL = "1.-99";
  private final static String ERROR = "9.9999999 99";
  private final static String mERROR = "-9.9999999 99";

  // helpers

  private void SetX(double v) {
    Calc.X.set(v);
    Calc.SetX(Calc.X, false);
  }

  private void SetT(double v) {
    Calc.T.set(v);
  }

  private void Clear() {
    Calc.ClearMemories();
    Calc.InvState = false;
    Calc.CurState = State.ResultState;
    Calc.CurFormat = State.FORMAT_FIXED;
    Calc.CurNrDecimals = -1;
    Calc.CurAng = State.ANG_DEG;
    Calc.OpStackNext = 0;
    Calc.PreviousOp = -1;
    Calc.ResetEntry();

  }

  private void exp(double y, double x, boolean invstate) {
    SetX(y);
    Calc.InvState = invstate;
    Calc.Operator(State.STACKOP_EXP);
    Calc.InvState = false;
    SetX(x);
    Calc.Equals();
  }

  private boolean check(String display, boolean error) {
    boolean inError = Calc.InErrorState();
    if (inError) {
      Calc.CurState = State.ResultState;
      State.inError = false;
    }

    return Calc.CurDisplay.equals(display) && inError == error;
  }

  private void deleteExportFile(String filename) {
    Engine.Files.deleteFile(Constants.DataDir, filename);
  }

  private boolean checkExportFile(String filename, String... expectedLines) {
    try (java.io.InputStream in = Engine.Files.getInputStream(Constants.DataDir, filename)) {
      if (in == null) {
        return false;
      }
      try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(in))) {
        for (String expected : expectedLines) {
          String line = reader.readLine();
          if (line == null) {
            return false;
          }
          if (!line.equals(expected) && !line.trim().equals(expected.trim())) {
            return false;
          }
        }
        return reader.readLine() == null;
      }
    } catch (java.io.IOException e) {
      return false;
    }
  }

  private boolean Test_1() {
    // commit: bccc9bc
    Clear();

    SetX(90);
    Calc.Cos();

    return Calc.X.getSignum() == 0;
  }

  private boolean Test_2() {
    // commit: a90fb0f
    Clear();

    Calc.Memory[1].set(1);
    Calc.ClearAll();
    Calc.Digit('1');
    Calc.EnterExponent();
    Calc.InvState = true;
    Calc.EnterExponent();
    Calc.Digit('2');

    return check("12", false);
  }

  private boolean Test_3() {
    // commit: 9c74ebd
    Clear();

    Calc.ClearAll();
    Calc.Digit('1');
    Calc.EnterExponent();
    Calc.Digit('2');

    Calc.InvState = true;
    Calc.EnterExponent();
    Calc.Digit('3');

    if (!check("13 02", false))
      return false;

    Calc.Equals();
    return check("1300.", false);
  }

  private boolean Test_4() {
    // commit: 51e6436
    Clear();

    Calc.Memory[0].set(0);
    Calc.Memory[1].set(20.1);
    Calc.SpecialOp(01, true);
    Calc.Memory[1].set(20.9);
    Calc.SpecialOp(01, true);
    Calc.Memory[1].set(-20.9);
    Calc.SpecialOp(21, true);

    return Calc.Memory[0].get() == 2;
  }

  private boolean Test_5() {
    // from TI-59 book
    Clear();

    SetX(30.1348);
    Calc.D_MS();

    if (!check("30.23", false))
      return false;

    Calc.InvState = true;
    Calc.D_MS();
    Calc.InvState = false;

    if (!check("30.1348", false))
      return false;

    SetX(-30.1348);
    Calc.D_MS();

    if (!check("-30.23", false))
      return false;

    Calc.InvState = true;
    Calc.D_MS();

    return check("-30.1348", false);
  }

  private boolean Test_6() {
    // from TI-59 book
    Clear();

    SetX(30);
    SetT(5);
    Calc.Polar();

    if (!check("2.5", false))
      return false;

    Calc.SwapT();

    if (!check("4.330127019", false))
      return false;

    Calc.SwapT();

    Calc.InvState = true;
    Calc.Polar();

    if (!check("30.", false))
      return false;

    Calc.SwapT();

    if (!check("5.", false))
      return false;

    Calc.SetAngMode(State.ANG_RAD);
    SetX(4);
    SetT(3);
    Calc.InvState = true;
    Calc.Polar();

    if (!check("0.927295218", false))
      return false;

    Calc.SwapT();

    if (!check("5.", false))
      return false;

    //  check result in proper quadrant

    Calc.SetAngMode(State.ANG_DEG);
    Calc.InvState = false;

    SetT(1);
    SetX(-178.3044464);
    Calc.Polar();

    if (!check("-.0295886738", false))
      return false;

    //

    Calc.InvState = true;
    Calc.Polar();

    if (!check("181.6955536", false))
      return false;

    Calc.SwapT();

    if (!check("1.", false))
      return false;

    //

    Calc.InvState = false;
    SetT(1);
    SetX(180);
    Calc.Polar();

    if (!check("0.", false))
      return false;

    Calc.SwapT();

    if (!check("-1.", false))
      return false;

    //

    SetT(1);
    SetX(270);
    Calc.Polar();

    if (!check("-1.", false))
      return false;

    Calc.SwapT();

    return check("0.", false);
  }

  private boolean Test_7() {
    // from TI-59 book
    Clear();

    SetX(96);
    Calc.StatsSum();
    SetX(81);
    Calc.StatsSum();
    SetX(97);
    Calc.StatsSum();
    Calc.InvState = true;
    SetX(97);
    Calc.StatsSum();
    Calc.InvState = false;
    SetX(87);
    Calc.StatsSum();
    SetX(70);
    Calc.StatsSum();
    SetX(93);
    Calc.StatsSum();
    SetX(77);
    Calc.StatsSum();

    Calc.StatsResult();

    if (!check("84.", false))
      return false;

    Calc.InvState = true;
    Calc.StatsResult();

    if (!check("9.879271228", false))
      return false;

    Calc.InvState = false;
    Calc.SpecialOp(11, false);

    return check("81.33333333", false) && Calc.Memory[1].get() == 504;
  }

  private boolean Test_8() {
    // from TI-59 book
    Clear();

    SetX(7);
    Calc.SwapT();
    SetX(99);
    Calc.StatsSum();
    SetX(12);
    Calc.SwapT();
    SetX(152);
    Calc.StatsSum();
    SetX(3);
    Calc.SwapT();
    SetX(81);
    Calc.StatsSum();
    SetX(5);
    Calc.SwapT();
    SetX(98);
    Calc.StatsSum();
    SetX(22);
    Calc.SwapT();
    SetX(151);
    Calc.StatsSum();
    Calc.InvState = true;
    SetX(22);
    Calc.SwapT();
    SetX(151);
    Calc.StatsSum();
    Calc.InvState = false;
    SetX(11);
    Calc.SwapT();
    SetX(151);
    Calc.StatsSum();
    SetX(8);
    Calc.SwapT();
    SetX(112);
    Calc.StatsSum();


    SetX(200);
    Calc.SpecialOp(15, false);

    if (!check("17.81578947", false))
      return false;

    SetX(15);
    Calc.SpecialOp(14, false);

    if (!check("176.5561798", false))
      return false;

    Calc.SpecialOp(12, false);

    if (!check("51.66853933", false))
      return false;

    Calc.SwapT();

    return check("8.325842697", false);
  }

  private boolean Test_9() {
    Clear();

    SetX(2);
    Calc.Reciprocal();

    if (!check("0.5", false))
      return false;

    SetX(0);
    Calc.Reciprocal();

    return check(ERROR, true);
  }

  private boolean Test_10() {
    Clear();

    SetX(4);
    Calc.Sqrt();

    if (!check("2.", false))
      return false;

    SetX(-4);
    Calc.Sqrt();

    return check("2.", true);
  }

  private boolean Test_11() {
    Clear();

    SetX(9.258);

    Calc.SetDisplayMode(State.FORMAT_FIXED, 4);
    if (!check("9.2580", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, 3);
    if (!check("9.258", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, 2);
    if (!check("9.26", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, 1);
    if (!check("9.3", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, 0);
    if (!check("9", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, -1);

    return check("9.258", false);
  }

  private boolean Test_12() {
    Clear();

    Calc.Digit('3');
    Calc.Operator(State.STACKOP_EXP);
    Calc.Digit('7');
    Calc.Equals();

    if (!check("2187.", false))
      return false;

    Calc.InvState = true;
    Calc.Operator(State.STACKOP_EXP);
    Calc.InvState = false;
    Calc.Digit('6');
    Calc.Equals();

    return check("3.602810866", false);
  }

  private boolean Test_13() {
    Clear();

    SetX(85.23);
    Calc.EnterExponent();
    Calc.Digit('2');
    Calc.Digit('2');
    Calc.Equals();

    if (!check("8.523 23", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_ENG, -1);

    if (!check("852.3 21", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, -1);

    Calc.DecimalPoint();
    Calc.Digit('1');
    Calc.Digit('2');
    Calc.Digit('3');
    Calc.Digit('4');
    Calc.Digit('5');
    Calc.Digit('6');
    Calc.EnterExponent();
    Calc.Digit('1');
    Calc.Digit('2');
    Calc.ChangeSign();
    Calc.Equals();

    // validated in Ti59
    if (!check("1.23456-13", false))
      return false;

    Calc.DecimalPoint();
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('4');
    Calc.Digit('3');
    Calc.Digit('2');
    Calc.Digit('1');
    Calc.ChangeSign();
    Calc.EnterExponent();
    Calc.Digit('1');
    Calc.Digit('2');
    Calc.ChangeSign();
    Calc.Equals();

    return check("-9.94321-13", false);
  }

  private boolean Test_14() {
    // commit: 6c9cf8f
    Clear();

    SetX(0);
    Calc.Log();

    if (!check(mERROR, true))
      return false;

    SetX(-9);
    Calc.Ln();

    return check("2.197224577", true);
  }

  private boolean Test_15() {
    // commit: 9c9aa2d
    Clear();

    SetX(0);
    Calc.MemoryOp(State.MEMOP_STO, 14, false);

    SetX(14.1);
    Calc.MemoryOp(State.MEMOP_STO, 00, false);

    SetX(1);
    Calc.MemoryOp(State.MEMOP_ADD, 00, true);

    SetX(14.5);
    Calc.MemoryOp(State.MEMOP_STO, 00, false);

    SetX(1);
    Calc.MemoryOp(State.MEMOP_ADD, 00, true);

    SetX(14.9);
    Calc.MemoryOp(State.MEMOP_STO, 00, false);

    SetX(1);
    Calc.MemoryOp(State.MEMOP_ADD, 00, true);

    Calc.MemoryOp(State.MEMOP_RCL, 14, false);

    return check("3.", false);
  }

  private boolean Test_16() {
    // commit: 194c46a
    Clear();

    Calc.Digit('1');
    Calc.Operator(State.STACKOP_ADD);
    Calc.PreviousOp = 85; // 85 is add button
    Calc.Equals();

    return check("1.", true);
  }

  private boolean Test_17() {
    Clear();

    SetX(0.9988776655);

    if (!check(".9988776655", false))
      return false;

    SetX(-0.9988776655);

    if (!check("-.9988776655", false))
      return false;

    SetX(0.9988776650);

    if (!check("0.998877665", false))
      return false;

    Calc.Digit('0');
    Calc.DecimalPoint();
    Calc.Digit('2');
    Calc.Digit('2');
    Calc.Digit('4');
    Calc.Digit('4');
    Calc.Digit('7');
    Calc.Digit('7');
    Calc.Digit('8');
    Calc.Digit('8');
    Calc.EnterExponent();
    Calc.Digit('1');
    Calc.Digit('0');
    Calc.Equals();

    if (!check("2.2447788 09", false))
      return false;

    Calc.InvState = true;
    Calc.EnterExponent();

    if (!check("2244778800.", false))
      return false;

    Calc.InvState = false;

    Calc.Digit('0');
    Calc.DecimalPoint();
    Calc.Digit('2');
    Calc.Digit('2');
    Calc.Digit('4');
    Calc.Digit('4');
    Calc.Digit('7');
    Calc.Digit('7');
    Calc.Digit('8');
    Calc.Digit('8');
    Calc.EnterExponent();
    Calc.Digit('1');
    Calc.Digit('2');
    Calc.Equals();

    if (!check("2.2447788 11", false))
      return false;

    Calc.InvState = true;
    Calc.EnterExponent();

    return check("2.2447788 11", false);
  }

  private boolean Test_18() {
    //  from TI-59 book
    Clear();

    exp(2.36, -.23, false);
    if (!check(".8207865654", false))
      return false;

    exp(.8207865654, 3, true);
    if (!check(".9362893421", false))
      return false;

    //     0**0 -> 1
    exp(0, 0, false);
    if (!check("1.", false))
      return false;

    // inv 0**0 -> 1 (flashing)
    exp(0, 0, true);
    if (!check("1.", true))
      return false;

    //     0^-x -> 9.999999 99 (flashing)
    exp(0, -2, false);
    if (!check(ERROR, true))
      return false;

    // inv 0^-x -> 9.999999 99 (flashing)
    exp(0, -2, true);
    if (!check(ERROR, true))
      return false;

    //     0**x -> 0
    exp(0, 2, false);
    if (!check("0.", false))
      return false;

    // inv 0**x -> 0
    exp(0, 6, true);
    if (!check("0.", false))
      return false;

    //     1**0 -> 1
    exp(1, 0, false);
    if (!check("1.", false))
      return false;

    // inv 1**0 -> 1 (flashing)
    exp(1, 0, true);
    if (!check("1.", true))
      return false;

    //     y**0 -> 1
    exp(9, 0, false);
    if (!check("1.", false))
      return false;

    // inv y**0 -> 9.99999 99 (flashing)
    exp(5, 0, true);
    if (!check(ERROR, true))
      return false;

    //     -1**0 -> 1 (flashing)
    exp(-1, 0, false);
    if (!check("1.", true))
      return false;

    // inv -1**0 -> 1 (flashing)
    exp(-1, 0, true);
    if (!check("1.", true))
      return false;

    //     -y**0 -> 1 (flashing)
    exp(-9, 0, false);
    if (!check("1.", true))
      return false;

    // inv -y**0 -> 9.99999 99 (flashing)
    exp(-2, 0, true);
    if (!check(ERROR, true))
      return false;

    //     -y**-x -> y**-x (flashing), as the ROM: (-8)^-2 = .015625
    exp(-8, -2, false);
    if (!check("0.015625", true))
      return false;

    //     -y**x -> y**x (flashing), as the ROM: (-8)^3 = 512
    exp(-8, 3, false);
    if (!check("512.", true))
      return false;

    // inv -y**-x -> inv y**-x (flashing)
    exp(-8, -2, true);
    return check(".3535533906", true);
  }

  private boolean Test_19() {
    Clear();

    Calc.Digit('9');
    Calc.DecimalPoint();
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.EnterExponent();
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Equals();

    if (!check("9.9999999 99", false))
      return false;

    Calc.Operator(State.STACKOP_MUL);
    SetX(2);
    Calc.Equals();

    if (!check(ERROR, true))
      return false;

    Clear();

    Calc.Digit('9');
    Calc.DecimalPoint();
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.EnterExponent();
    Calc.Digit('9');
    Calc.Digit('9');
    Calc.Equals();
    Calc.ChangeSign();

    Calc.Operator(State.STACKOP_MUL);
    SetX(2);
    Calc.Equals();

    return check(mERROR, true);
  }

  private boolean Test_20() {
    // verified on real TI-59
    Clear();

    Calc.Digit('1');
    Calc.EnterExponent();
    Calc.InvState = true;
    Calc.EnterExponent();
    Calc.Equals();

    return check("1.", false);
  }

  private boolean Test_21() {
    // verified on real TI-59
    Clear();

    Calc.SetDisplayMode(State.FORMAT_FIXED, 3);
    Calc.Digit('9');
    Calc.ChangeSign();
    Calc.InvState = true;
    Calc.Log();

    return check("0.000", false);
  }

  private boolean Test_22() {
    // verified on real TI-59
    Clear();

    Calc.Digit('9');
    Calc.EnterExponent();
    Calc.Digit('9');
    Calc.Equals();

    if (!check("9. 09", false))
      return false;

    Calc.ClearAll();

    if (!check("0", false))
      return false;

    Calc.Equals();
    if (!check("0.", false))
      return false;

    Calc.Digit('8');
    Calc.EnterExponent();
    Calc.Digit('8');
    Calc.DecimalPoint();

    if (!check("8. 08", false))
      return false;

    Calc.Digit('3');

    if (!check("8.3 08", false))
      return false;

    Calc.Digit('6');
    Calc.EnterExponent();
    Calc.Digit('2');

    if (!check("8.36 82", false))
      return false;

    Calc.Equals();
    return check("8.36 82", false);
  }

  private boolean Test_23() {
    // verified on real TI-59
    Clear();

    Calc.SetDisplayMode(State.FORMAT_ENG, -1);

    if (!check("0. 00", false))
      return false;

    Calc.Digit('2');

    if (!check("2", false))
      return false;

    Calc.Equals();
    if (!check("2. 00", false))
      return false;

    Calc.InvState = true;
    Calc.EnterExponent();
    Calc.InvState = false;
    Calc.Equals();

    return check("2. 00", false);
  }

  private boolean Test_24() {
    Clear();

    SetX(-3);
    Calc.Ln();
    Calc.Operator(State.STACKOP_DIV);
    SetX(2);
    Calc.Equals();

    return check(".5493061443", true);
  }

  private boolean Test_25() {
    // full test validated on real Ti59
    Clear();

    Calc.SetDisplayMode(State.FORMAT_ENG, -1);

    SetX(.123456e-12);
    Calc.Equals();

    if (!check("123.456-15", false))
      return false;

    SetX(-.654321e-12);
    Calc.Equals();

    if (!check("-654.321-15", false))
      return false;

    SetX(.123456e12);
    Calc.Equals();

    if (!check("123.456 09", false))
      return false;

    SetX(5.2);
    Calc.Equals();

    if (!check("5.2 00", false))
      return false;

    SetX(5.2e12);
    Calc.Equals();

    if (!check("5.2 12", false))
      return false;

    // enter a number, adding exponent must not change format

    Calc.DecimalPoint();
    Calc.Digit('1');
    Calc.Digit('2');
    Calc.Digit('3');
    Calc.Digit('4');
    Calc.Digit('5');
    Calc.Digit('6');
    Calc.EnterExponent();
    Calc.Digit('1');
    Calc.Digit('0');
    Calc.ChangeSign();
    Calc.Equals();

    return check("12.3456-12", false);
  }

  private boolean Test_26() {
    Clear();

    Calc.Digit('2');
    Calc.SetFlag(1, false, true);
    Calc.Digit('3');
    Calc.Equals();

    return check("3.", false);
  }

  private boolean Test_27() {
    Clear();

    Calc.Pi();
    Calc.Operator(State.STACKOP_DIV);
    SetX(100);
    Calc.Equals();

    Calc.SetDisplayMode(State.FORMAT_FIXED, 4);
    if (!check("0.0314", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_ENG, 4);

    return check("31.4159-03", false);
  }

  private boolean Test_28() {
    Clear();

    Calc.Pi();
    Calc.Operator(State.STACKOP_DIV);
    SetX(100);
    Calc.Equals();

    Calc.SetDisplayMode(State.FORMAT_ENG, -1);
    if (!check("31.415927-03", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_ENG, 4);

    if (!check("31.4159-03", false))
      return false;

    Calc.InvState = false;
    Calc.SetDisplayMode(State.FORMAT_ENG, -1);

    return check("31.415927-03", false);
  }

  private boolean Test_29() {
    Clear();

    SetX(8);
    Calc.Square();

    if (!check("64.", false))
      return false;

    SetX(1e-98);
    Calc.Square();

    return check(SMALL, true);
  }

  private boolean Test_30() {
    Clear();

    // 101
    Calc.Digit('1');
    Calc.Digit('0');
    Calc.Digit('1');
    Calc.Operator(State.STACKOP_SUB);
    Calc.Digit('.');
    Calc.Digit('5');
    Calc.Equals();
    Calc.SetDisplayMode(State.FORMAT_FIXED, 0);

    if (!check("101", false))
      return false;

    // 102
    Calc.Digit('1');
    Calc.Digit('0');
    Calc.Digit('2');
    Calc.Operator(State.STACKOP_SUB);
    Calc.Digit('.');
    Calc.Digit('5');
    Calc.Equals();
    Calc.SetDisplayMode(State.FORMAT_FIXED, 0);

    if (!check("102", false))
      return false;

    // 103
    Calc.Digit('1');
    Calc.Digit('0');
    Calc.Digit('3');
    Calc.Operator(State.STACKOP_SUB);
    Calc.Digit('.');
    Calc.Digit('5');
    Calc.Equals();
    Calc.SetDisplayMode(State.FORMAT_FIXED, 0);

    if (!check("103", false))
      return false;

    // 104
    Calc.Digit('1');
    Calc.Digit('0');
    Calc.Digit('4');
    Calc.Operator(State.STACKOP_SUB);
    Calc.Digit('.');
    Calc.Digit('5');
    Calc.Equals();
    Calc.SetDisplayMode(State.FORMAT_FIXED, 0);
    return check("104", false);
  }

  private boolean Test_31() {
    //  tested on real TI-59 : "2 * =" and "2 * )" should go in error state

    Clear();

    Calc.Digit('2');
    Calc.Operator(State.STACKOP_MUL);
    Calc.PreviousOp = 65; // 65 is mult button
    Calc.Equals();

    if (!check("2.", true))
      return false;

    Clear();

    Calc.Digit('4');
    Calc.Operator(State.STACKOP_MUL);
    Calc.PreviousOp = 65; // 65 is mult button
    Calc.RParen();

    return check("4.", true);
  }

  private boolean Test_32() {
    //  test % & INV % extensions

    Clear();

    SetX(5);
    Calc.Operator(State.STACKOP_MUL);
    SetX(10);
    Calc.Percent();
    Calc.Equals();

    if (!check("2.5", false))
      return false;

    Clear();

    SetX(5);
    Calc.Operator(State.STACKOP_ADD);
    SetX(10);
    Calc.Percent();
    Calc.Equals();

    if (!check("5.5", false))
      return false;

    Clear();

    SetX(5);
    Calc.Operator(State.STACKOP_MUL);
    SetX(10);
    Calc.InvState = true;
    Calc.Percent();
    Calc.Equals();

    if (!check("5000.", false))
      return false;

    Clear();

    SetX(5);
    Calc.Operator(State.STACKOP_ADD);
    SetX(10);
    Calc.InvState = true;
    Calc.Percent();
    Calc.Equals();

    return check("1005.", false);
  }

  private boolean Test_33() {
    // ensure that D.MS is done with the proper displayed precision
    Clear();

    Calc.Digit('1');
    Calc.Digit('.');
    Calc.Digit('0');
    Calc.Digit('0');
    Calc.Digit('3');

    Calc.D_MS();

    Calc.Operator(State.STACKOP_ADD);

    Calc.Digit('1');
    Calc.Digit('.');
    Calc.Digit('0');
    Calc.Digit('0');
    Calc.Digit('3');

    Calc.D_MS();

    Calc.Equals();

    Calc.InvState = true;
    Calc.D_MS();
    Calc.InvState = false;

    if (!check("2.01", false))
      return false;

    // more tests checked on a real TI-59

    SetX (1.987654);
    Calc.SetDisplayMode(Calc.FORMAT_FIXED, 5);
    Calc.D_MS();

    if (!check("2.65458", false))
      return false;

    Calc.InvState = true;
    Calc.D_MS();
    Calc.InvState = false;

    if (!check("2.39165", false))
      return false;

    Calc.D_MS();

    if (!check("2.65458", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, 0);

    SetX (1.987654);

    Calc.SetDisplayMode(Calc.FORMAT_FIXED, 2);
    Calc.D_MS();

    if (!check("2.65", false))
      return false;

    Calc.InvState = true;
    Calc.D_MS();
    Calc.InvState = false;

    if (!check("2.39", false))
      return false;

    Calc.D_MS();

    if (!check("2.65", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, 0);
    return true;
  }

  private boolean Test_34() {
    Clear();

    Calc.SetDisplayMode(State.FORMAT_FIXED, 8);

    if (!check("0.00000000", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_ENG, 8);

    if (!check("0.0000000 00", false))
      return false;

    SetX(9600);
    Calc.Operator(State.STACKOP_DIV);
    SetX(90);
    Calc.Equals();

    if (!check("106.66667 00", false))
      return false;

    return true;
  }

  private boolean Test_35() {
    Clear();

    Calc.SetDisplayMode(State.FORMAT_ENG, 8);

    if (!check("0.0000000 00", false))
      return false;

    SetX(.123);
    Calc.Equals();

    if (!check("123.00000-03", false))
      return false;

    SetX(.123);
    Calc.ChangeSign();
    Calc.Equals();

    if (!check("-123.00000-03", false))
      return false;

    SetX(.12345);
    Calc.Equals();

    if (!check("123.45000-03", false))
      return false;

    return true;
  }
  private boolean Test_36() {
    // all values validated on a real Ti59
    // commit Fri May 3 19:13:43 2024 +0200
    Clear();

    SetX(999999999);
    Calc.EnterExponent();
    Calc.Equals();

    if (!check("1. 09", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, 4);
    Calc.EnterExponent();
    Calc.Equals();

    if (!check("1.0000 09", false))
      return false;

    Calc.SetDisplayMode(State.FORMAT_FIXED, -1);

    SetX(99999999);
    Calc.EnterExponent();
    Calc.Equals();

    if (!check("9.9999999 07", false))
      return false;

    return true;
  }

  private boolean Test_37() {
    // all values validated on a real Ti59
    // commit Sun May 5 20:01:35 2024 +0200
    Clear();

    SetX(23456789);
    Calc.ChangeSign();
    Calc.EnterExponent();
    Calc.Digit('1');
    Calc.Equals();

    if (!check("-2.3456789 08", false))
      return false;

    Calc.Operator(State.STACKOP_SUB);
    Calc.Digit('8');
    Calc.EnterExponent();
    Calc.Digit('8');
    Calc.Equals();

    if (!check("-1.0345679 09", false))
      return false;

    return true;
  }
  private boolean Test_38() {
    // Check for MinMax extension on [INV] [-}
    Clear();

    Calc.Digit('2');
    Calc.SwapT();
    Calc.Digit('3');
    Calc.Operator(State.STACKOP_ADD);
    Calc.Digit('1');
    Calc.Digit('0');
    Calc.Digit('0');
    Calc.MinMax();
    Calc.Equals();

    if (!check("5.", false))
      return false;

    Calc.Digit('2');
    Calc.SwapT();
    Calc.Digit('1');
    Calc.Digit('0');
    Calc.Digit('0');
    Calc.MinMax();
    Calc.Operator(State.STACKOP_ADD);
    Calc.Digit('4');
    Calc.Equals();

    if (!check("6.", false))
      return false;

    return true;
  }

  private boolean Test_39() {
    // Check export support (INV OP 96)
    Clear();

    deleteExportFile("1313.dat");

    Calc.Digit('1');
    Calc.Digit('3');
    Calc.Digit('1');
    Calc.Digit('3');

    Calc.InvState = true;
    Calc.SpecialOp(96, false);

    Calc.SpecialOp(4, false);
    Calc.SpecialOp(6, false);

    Calc.InvState = true;
    Calc.ResetProg();

    boolean ok = checkExportFile("1313.dat",
        "        1313.     AA");
    if(ok) deleteExportFile("1313.dat");

    return ok;
  }

  private boolean Test_40() {
    // Check export append mode (INV OP 97)
    Clear();

    deleteExportFile("1313.dat");

    Calc.Digit('1');
    Calc.Digit('3');
    Calc.Digit('1');
    Calc.Digit('3');

    Calc.InvState = true;
    Calc.SpecialOp(96, false);
    Calc.SpecialOp(4, false);
    Calc.SpecialOp(6, false);
    Calc.InvState = true;
    Calc.ResetProg();

    Calc.InvState = true;
    Calc.SpecialOp(97, false);
    Calc.SpecialOp(6, false);
    Calc.InvState = true;
    Calc.ResetProg();

    boolean ok = checkExportFile("1313.dat",
        "        1313.     AA", "        1313.     AA");
    if(ok) deleteExportFile("1313.dat");

    return ok;
  }

  private boolean Test_41() {
    // Check export with ADV (empty line)
    Clear();

    deleteExportFile("1313.dat");

    Calc.Digit('1');
    Calc.Digit('3');
    Calc.Digit('1');
    Calc.Digit('3');

    Calc.InvState = true;
    Calc.SpecialOp(96, false);
    Calc.SpecialOp(4, false);
    Calc.SpecialOp(6, false);

    if (Engine.Print != null) {
      Engine.Print.Advance(true);
    }

    SetX(1516);
    Calc.SpecialOp(4, false);
    SetX(1312);
    Calc.SpecialOp(6, false);

    Calc.InvState = true;
    Calc.ResetProg();

    boolean ok = checkExportFile("1313.dat",
        "        1313.     AA", "", "        1312.     CD");
    if(ok) deleteExportFile("1313.dat");

    return ok;
  }

  private boolean Test_42() {
    // Check export with ADV (empty line)
    Clear();

    deleteExportFile("1313.dat");

    Calc.Digit('1');
    Calc.Digit('3');
    Calc.Digit('1');
    Calc.Digit('3');

    Calc.InvState = true;
    Calc.SpecialOp(96, false);
    Calc.SpecialOp(4, false);
    Calc.SpecialOp(6, false);

    if (Engine.Print != null) {
      Engine.Print.Advance(true);
    }

    SetX(19);
    Calc.PrintDisplay(true, false, true, "");

    SetX(1516);
    Calc.SpecialOp(4, false);
    SetX(1312);
    Calc.SpecialOp(6, false);

    Calc.InvState = true;
    Calc.ResetProg();

    boolean ok = checkExportFile("1313.dat",
        "        1313.     AA",
                      "",
                     "          19.       ",
                     "        1312.     CD");
    if(ok) deleteExportFile("1313.dat");

    return ok;
  }

  private boolean Test_43() {
    // Check Disassembler
    byte[] prog1 = new byte[]{85, 01, 95, 66, 81};
    String out1 = Disassembler.disassemble(prog1);
    String exp1 = "   +                           ; 000 85\n" +
                  "   1                           ; 001 01\n" +
                  "   =                           ; 002 95\n" +
                  "   Pause                       ; 003 66\n" +
                  "   RST                         ; 004 81\n";
    if (!exp1.equals(out1)) return false;

    byte[] prog2 = new byte[]{76, 11, 0, 42, 9, 60, 58, 9, 76, 24, 29, 6, 42, 1, 0, 72, 1, 97, 1, 15, 22, 71};
    String out2 = Disassembler.disassemble(prog2);
    String exp2 = "Lbl A                          ; 000 76 11\n" +
                  "   0                           ; 002 00\n" +
                  "   STO 09                      ; 003 42 09\n" +
                  "   Deg                         ; 005 60\n" +
                  "   Fix 9                       ; 006 58 09\n" +
                  "Lbl CE                         ; 008 76 24\n" +
                  "   CP                          ; 010 29\n" +
                  "   6                           ; 011 06\n" +
                  "   STO 01                      ; 012 42 01\n" +
                  "   0                           ; 014 00\n" +
                  "   ST* 01                      ; 015 72 01\n" +
                  "   Dsz 1 E                     ; 017 97 01 15\n" +
                  "   INV SBR                     ; 020 22 71\n";
    if (!exp2.equals(out2)) return false;

    return true;
  }

  private boolean operation(int op, String a, String b, String expected) {
    Clear();
    Calc.X.set(a);
    Calc.SetX(Calc.X, false);
    Calc.Operator(op);
    Calc.X.set(b);
    Calc.SetX(Calc.X, false);
    Calc.Equals();
    return Calc.X.isEqual(new Number(expected));
  }

  private boolean mult(String a, String b, String expected) {
    return operation(State.STACKOP_MUL, a, b, expected);
  }

  private boolean sub(String a, String b, String expected) {
    return operation(State.STACKOP_SUB, a, b, expected);
  }

  private boolean div(String a, String b, String expected) {
    return operation(State.STACKOP_DIV, a, b, expected);
  }

  private boolean Test_44() {
    // Arithmetic as done by the TI-59 ROM (values
    // checked on the ROM emulator). Multiplication: repeated addition
    // into a 13-digit accumulator, the 13th digit of the second operand
    // is lost when an addition overflows. Division: the divisor loses
    // its last digits as it is shifted, the quotient can be one more
    // than the truncated one. Subtraction: the operand with the smaller
    // exponent is truncated as it is aligned.
    if (!mult("24298", "107766.3599999", "2618507015.255")) return false;
    if (!mult("107766.3599999", "24298", "2618507015.277")) return false;
    if (!mult("7", "4.290839263685", "30.03587484577")) return false;
    if (!mult("1.999999999999", "1.999999999999", "3.999999999978")) return false;
    if (!mult("-2.4298", "1.999999999999", "-4.859599999975")) return false;
    if (!mult("2", "1.999999999999", "3.999999999998")) return false;

    if (!div("10", "17.897541921", ".5587359450891")) return false;
    if (!div("1889.95", "1.32892184", "1422.167913201")) return false;
    if (!div("2", "3", ".6666666666666")) return false;
    if (!sub("33.28601", "1.404796669725", "31.88121333028")) return false;
    if (!sub("1", ".9999999999999", "1E-12")) return false;

    // Prd: the memory is the first operand
    Clear();
    Calc.Memory[8].set("2.4298");
    Calc.X.set("1.077663599999");
    Calc.SetX(Calc.X, false);
    Calc.MemoryOp(State.MEMOP_MUL, 8, false);
    if (!Calc.Memory[8].isEqual(new Number("2.618507015255"))) return false;

    // Inv Prd: the memory is the dividend
    Calc.Memory[8].set("10");
    Calc.X.set("17.897541921");
    Calc.SetX(Calc.X, false);
    Calc.InvState = true;
    Calc.MemoryOp(State.MEMOP_MUL, 8, false);
    Calc.InvState = false;
    if (!Calc.Memory[8].isEqual(new Number(".5587359450891"))) return false;

    return true;
  }

  private boolean isX(String expected) {
    return Calc.X.isEqual(new Number(expected));
  }

  private boolean dms(String x, boolean inv, String expected) {
    Clear();
    Calc.X.set(x);
    Calc.SetX(Calc.X, false);
    Calc.InvState = inv;
    Calc.D_MS();
    Calc.InvState = false;
    return isX(expected);
  }

  private boolean Test_45() {
    // D.MS, square root and statistics as done by the TI-59 ROM (values
    // checked on the ROM emulator). D.MS works on the displayed value.
    if (!dms(".4582", false, ".7727777777777")) return false;
    if (!dms("149.1411764705", true, "149.08282354")) return false;
    if (!dms(".3815350389321", false, ".6375973302777")) return false;

    Clear();
    Calc.X.set(5);
    Calc.SetX(Calc.X, false);
    Calc.Sqrt();
    if (!isX("2.236067977499")) return false;

    final double[][] Points = {{1.5, 2.25}, {3.7, 8.1}, {4.2, 9.95}};
    final String[][] Results = {
       // Op 11, Op 12, Op 13, Op 14, Op 15, Inv x-bar (X then T)
       {"11", "", "10.77055555561", "1.37555555557"},
       {"12", "", "-1.986672051693", "2.793618739903"},
       {"13", "", ".9983599493846", null},
       {"14", "5.5", "13.37823101777", null},
       {"15", "5.5", "2.679919040045", null},
       {"mean", "", "4.019431966503", "1.436430761761"},
    };
    for (String[] R : Results) {
      Clear();
      for (double[] P : Points) {
        SetT(P[0]);
        SetX(P[1]);
        Calc.StatsSum();
      }
      if (!R[1].isEmpty()) {
        Calc.X.set(R[1]);
        Calc.SetX(Calc.X, false);
      }
      if (R[0].equals("mean")) {
        Calc.InvState = true;
        Calc.StatsResult();
        Calc.InvState = false;
      } else {
        Calc.SpecialOp(Integer.parseInt(R[0]), false);
      }
      if (!isX(R[2])) return false;
      if (R[3] != null && !Calc.T.isEqual(new Number(R[3]))) return false;
    }

    return true;
  }

  private void keys(String k) {
    // digits, '.', 'E' for EE, '/', '=' and 'P' for Pgm 00 as on the keyboard
    for (char c : k.toCharArray()) {
      switch (c) {
        case '.': Calc.DecimalPoint(); break;
        case 'E': Calc.EnterExponent(); break;
        case '/': Calc.Operator(State.STACKOP_DIV); break;
        case '=': Calc.Equals(); break;
        case 'P': Calc.SelectProgram(0, false); break;
        default: Calc.Digit(c); break;
      }
    }
  }

  private boolean entry(String k, String expected) {
    Clear();
    Calc.ClearAll();
    keys(k);
    return isX(expected);
  }

  private boolean Test_46() {
    // Number entry as the ROM: 10 digits (8 with an exponent), the zeros
    // after the decimal point count, EE is refused when the mantissa has
    // more than 8 digits, EE on a result makes the display the entry.
    if (!entry("1234567891234=", "1234567891")) return false;
    if (!entry("0.000123456789123=", ".0001234567")) return false;
    if (!entry("000012345678912=", "1234567891")) return false;
    if (!entry("1.2345678E5=", "123456.78")) return false;
    if (!entry("1.23456789E5=", "1.234567895")) return false;
    if (!entry("1.5E5.3456789=", "153456.78")) return false;
    if (!entry("2/3=E5=", ".6666666667")) return false;
    if (!entry("123456789/10=E5=", "12345678.95")) return false;
    if (!entry("2/4=E5=", "50000")) return false;
    // Pgm ends the entry
    if (!entry("12P3=", "3")) return false;
    if (!entry("2/3=EP.32=", ".32")) return false;
    return true;
  }

  private boolean Test_49() {
    // Op 17 partition: CMs clears only the registers of the partition, as
    // on the TI-59 (ST-04 clears R00-R29 with 3 Op 17 CMs 6 Op 17). The
    // emulator keeps all the registers addressable.
    Clear();
    boolean OK = false;
    do /*once*/ {
      Calc.Memory[5].set(5);
      Calc.Memory[35].set(35);
      SetX(3);
      Calc.SpecialOp(17, false);
      if (!check("719.29", false)) break;
      Calc.ClearMemories();
      if (Calc.Memory[5].getInt() != 0 || Calc.Memory[35].getInt() != 35) break;
      SetX(6);
      Calc.SpecialOp(17, false);
      if (!check("479.59", false)) break;
      Calc.SpecialOp(16, false);
      if (!check("479.59", false)) break;
      SetX(12); // more than 10 sets is 10
      Calc.SpecialOp(17, false);
      if (!check("159.99", false)) break;
      Calc.ClearMemories();
      if (Calc.Memory[35].getInt() != 0) break;
      OK = true;
    } while (false);
    Calc.Partition = -1;
    Clear();
    return OK;
  }

  private boolean Test_50() {
    // = closes all the pending parentheses: "( 1 =" any number of times
    // never overflows the 9 levels of parentheses.
    Clear();
    for (int i = 0; i < 12; i++) {
      Calc.LParen();
      Calc.Digit('1');
      Calc.Equals();
    }
    return check("1.", false);
  }

  private boolean Test_51() {
    // Indirect flag numbers: only the units digit is used, as on the
    // TI-59 ROM (St flg Ind with 15 sets flag 5, 10 is flag 0).
    Clear();
    boolean OK = false;
    do /*once*/ {
      Calc.Flag[0] = true;
      Calc.Flag[5] = false;
      Calc.Memory[5].set(15);
      Calc.SetFlag(5, true, true);    // St flg Ind 05
      if (!Calc.Flag[5] || Calc.InErrorState()) break;
      Calc.Memory[5].set(10);
      Calc.SetFlag(5, true, false);   // INV St flg Ind 05
      if (Calc.Flag[0] || Calc.InErrorState()) break;
      OK = true;
    } while (false);
    Calc.Flag[5] = false;
    Clear();
    return OK;
  }

  private boolean hirSum(String a, String x, String expected) {
    Clear();
    Calc.X.set(a);
    Calc.SetX(Calc.X, false);
    Calc.HirOp(3);  // HIR 03: STO 3
    Calc.X.set(x);
    Calc.SetX(Calc.X, false);
    Calc.HirOp(33); // HIR 33: SUM 3
    Calc.HirOp(13); // HIR 13: RCL 3
    return isX(expected);
  }

  private boolean Test_47() {
    // The standard display is fixed while the number rounded to 10
    // decimals is not 0, as on the ROM.
    Clear();
    SetX(1.234e-9);
    if (!check(".0000000012", false)) return false;
    SetX(5e-11);
    if (!check(".0000000001", false)) return false;
    SetX(4.99e-11);
    if (!check("4.99-11", false)) return false;

    // HIR SUM/PRD use X with the sign of its exponent dropped when X is
    // shown without exponent (values checked on the ROM emulator).
    if (!hirSum("20.0339075", "9.347E-6", "9347020.033907")) return false;
    if (!hirSum("20.0339075", "-9.347E-6", "-9346979.966093")) return false;
    if (!hirSum("20.0339075", "1.5E-12", "20.0339075")) return false;
    Calc.CurFormat = State.FORMAT_FLOAT;
    Calc.X.set("20.0339075");
    Calc.SetX(Calc.X, false);
    Calc.HirOp(3);
    Calc.X.set("9.347E-6");
    Calc.SetX(Calc.X, false);
    Calc.HirOp(33);
    Calc.HirOp(13);
    if (!isX("20.033916847")) return false;
    Clear();
    return true;
  }

  private boolean Test_48() {
    // all values validated on a real Ti59
    // commit Fri May 3 19:13:43 2024 +0200
    Clear();

    Calc.SetDisplayMode(State.FORMAT_FIXED, 2);

    Calc.Digit('1');
    Calc.EnterExponent();
    Calc.Digit('9');
    Calc.Square();

    if (!check("1.00 18", false)) {
      Calc.SetDisplayMode(State.FORMAT_FIXED, -1);
      return false;
    }

    // Inv Eng: back to the fixed format, the number is too large
    // and stays in scientific notation with the Fix decimals
    Calc.SetDisplayMode(State.FORMAT_FIXED, Calc.CurNrDecimals);

    if (!check("1.00 18", false)) {
      Calc.SetDisplayMode(State.FORMAT_FIXED, -1);
      return false;
    }

    // Inv EE keeps the Fix setting
    Calc.EnterExponent();
    Calc.InvState = true;
    Calc.EnterExponent();
    Calc.InvState = false;

    if (!check("1.00 18", false)) {
      Calc.SetDisplayMode(State.FORMAT_FIXED, -1);
      return false;
    }

    Calc.SetDisplayMode(State.FORMAT_FIXED, -1);

    return true;
  }

  public int Run() {
    /* the tests check the TI-59 results: always run in ROM mode, the
       classic mode (Op 95) is restored after */
    final boolean RomMode = Number.RomMode();
    /* no partition: the tests clear all the registers */
    final int Partition = Engine.Calc.Partition;
    Number.SetRomMode(true);
    Engine.Calc.Partition = -1;
    try {
      return RunTests();
    } finally {
      Number.SetRomMode(RomMode);
      Engine.Calc.Partition = Partition;
    }
  }

  private int RunTests() {
    Calc = Engine.Calc;
    int Total = 0;

    if (!Test_1()) return -1;
    Total++;
    if (!Test_2()) return -2;
    Total++;
    if (!Test_3()) return -3;
    Total++;
    if (!Test_4()) return -4;
    Total++;
    if (!Test_5()) return -5;
    Total++;
    if (!Test_6()) return -6;
    Total++;
    if (!Test_7()) return -7;
    Total++;
    if (!Test_8()) return -8;
    Total++;
    if (!Test_9()) return -9;
    Total++;
    if (!Test_10()) return -10;
    Total++;
    if (!Test_11()) return -11;
    Total++;
    if (!Test_12()) return -12;
    Total++;
    if (!Test_13()) return -13;
    Total++;
    if (!Test_14()) return -14;
    Total++;
    if (!Test_15()) return -15;
    Total++;
    if (!Test_16()) return -16;
    Total++;
    if (!Test_17()) return -17;
    Total++;
    if (!Test_18()) return -18;
    Total++;
    if (!Test_19()) return -19;
    Total++;
    if (!Test_20()) return -20;
    Total++;
    if (!Test_21()) return -21;
    Total++;
    if (!Test_22()) return -22;
    Total++;
    if (!Test_23()) return -23;
    Total++;
    if (!Test_24()) return -24;
    Total++;
    if (!Test_25()) return -25;
    Total++;
    if (!Test_26()) return -26;
    Total++;
    if (!Test_27()) return -27;
    Total++;
    if (!Test_28()) return -28;
    Total++;
    if (!Test_29()) return -29;
    Total++;
    if (!Test_30()) return -30;
    Total++;
    if (!Test_31()) return -31;
    Total++;
    if (!Test_32()) return -32;
    Total++;
    if (!Test_33()) return -33;
    Total++;
    if (!Test_34()) return -34;
    Total++;
    if (!Test_35()) return -35;
    Total++;
    if (!Test_36()) return -36;
    Total++;
    if (!Test_37()) return -37;
    Total++;
    if (!Test_38()) return -38;
    Total++;
    if (!Test_39()) return -39;
    Total++;
    if (!Test_40()) return -40;
    Total++;
    if (!Test_41()) return -41;
    Total++;
    if (!Test_42()) return -42;
    Total++;
    if (!Test_43()) return -43;
    Total++;
    if (!Test_44()) return -44;
    Total++;
    if (!Test_45()) return -45;
    Total++;
    if (!Test_46()) return -46;
    Total++;
    if (!Test_47()) return -47;
    Total++;
    if (!Test_48()) return -48;
    Total++;
    if (!Test_49()) return -49;
    Total++;
    if (!Test_50()) return -50;
    Total++;
    if (!Test_51()) return -51;
    Total++;
    Clear();

    return Total;
  }
}
