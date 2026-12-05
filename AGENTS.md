# AGENTS.md

Guidance for AI coding agents (and humans) working on this repository.

## Project

ti5x is an Android emulator of the Texas Instruments TI-58/58C/59 programmable
calculators (1977). It aims for 100% authenticity, including undocumented
features such as the HIR registers and `Dsz nn 51` (decrement without jump).
It also adds a few extensions: more program steps, card/bank files, data
import/export, and `Op 99` self-test.

- Language: Java. Android `minSdk 23`, `targetSdk 36`, `namespace net.obry.ti5x`.
- License: GPLv3 (see `COPYING`). Every new source file gets the same GPL header
  as the existing ones.

## Repository layout

| Path | Content |
|---|---|
| `app/src/main/java/net/obry/ti5x/` | Android app sources: the user interface on top of the engine (see "Architecture") |
| `engine/` | Pure-Java calculator engine (`net.obry.ti5x.engine`) used by the app and the CLI |
| `cli/` | Command-line front-end (`net.obry.ti5x.cli`) running programs on the console |
| `face/` | Pure-Java drawing of the calculator face (`net.obry.ti5x.face`) shared by the app and the desktop GUI |
| `desktop/` | Desktop GUI (`net.obry.ti5x.desktop`, Swing) for GNU/Linux and Windows |
| `app/src/main/res/`, `app/src/main/assets/` | Android resources, help HTML, fonts |
| `app/src/main/res/raw/*.ti5l`, `*.ti5p` | **Generated** at build time from `modules/` and `programs/` (git-ignored) |
| `app/preprocess.gradle` | `preprocess` task (hooked on `preBuild`) that runs `util/make-resources` (which calls `util/libmake` and `util/makeprog`; also used by the desktop builds) |
| `modules/<xx>-<name>/` | ROM library module sources: `progNN.src` (program source), `cardNN.xml` (label card), `helpNN.html`, `help.html` |
| `programs/<name>/` | Built-in programs: `prog`, `card`, `help`, and optional `banksrc`/`mem` files |
| `examples/` | Example programs, built with `make -C examples` |
| `util/` | Python 3 tools: `assemble`, `disassemble`, `makeprog`, `libmake`, `rendercard` (needs GhostScript), `trace-card-top` (needs numpy), `check-assemble-disassemble`, … |
| `file_format.txt` | Format of `.ti5p` (program), `.ti5l` (library), and saved state |

## Building

```sh
./gradlew assembleDebug        # build the APK (runs the preprocess task first)
./gradlew :engine:test         # engine unit tests (JUnit 5)
./gradlew :cli:installDist     # CLI, then run cli/build/install/ti5x/bin/ti5x
util/build-cli                 # CLI with javac only (no Gradle): cli/build/javac/ti5x.jar
./ti5x ...                     # runs the CLI, rebuilding it with util/build-cli if needed
./gradlew :desktop:run         # desktop GUI (also :face:test, :desktop:test)
util/build-desktop             # desktop GUI with javac only (no Gradle): desktop/build/javac/ti5x-gui.jar
./ti5x-gui ...                 # runs the desktop GUI, rebuilding it with util/build-desktop if needed
util/package-desktop [-t deb]  # desktop package with a bundled Java runtime (jpackage), in desktop/build/package
                               # (options in desktop/jpackage*.args; CI: .github/workflows/desktop.yml)
./gradlew :desktop:jpackage -PpackageType=msi   # the same with Gradle (msi/exe on Windows)
./gradlew clean
make -C examples               # build examples/*.ti5p
util/check-assemble-disassemble  # assembler/disassembler round trip
```

Requirements: a full JDK 17 or 21 (it must include `javac`; a JRE-only
JDK fails with "does not provide the required capabilities: [JAVA_COMPILER]",
so set `JAVA_HOME`, e.g. `/usr/lib/jvm/java-21-openjdk-amd64`), the Android SDK (`local.properties` → `sdk.dir`), `python3`
on the `PATH`, and GhostScript for card rendering. `keystore.properties` is needed
for signing (see `INSTALL`). Never commit `local.properties`, `keystore.properties`,
or generated `*.ti5*` files.

## Architecture

The calculator engine lives in `engine/` (package `net.obry.ti5x.engine`,
pure Java). The Android app in `app/` (package `net.obry.ti5x`) holds the UI
and uses the engine.

Engine (`engine/src/main/java/net/obry/ti5x/engine/`):

- `Calculator.java`: creates and connects the engine parts and the host
  services. The engine parts reach each other and the host only through it.
- `State.java`: the whole calculator (X/T registers, the op stack, memories,
  flags, program banks, return stack, the `Interpret` loop, and the
  program/label/register listers). It runs programs through the `Scheduler`
  (`TaskRunner`, `ContinueTaskRunner`, `DelayedStep`): a running program runs
  in batches of up to 10 ms per task (stopping at Pause, R/S or `StepLimit`),
  so the host gets back control for keys and the flashing "C"; `Steps`
  counts the instructions (CLI `--max-steps`).
- `Number.java`: TI-59 number arithmetic with 13-digit precision and rounding.
- `Keypad.java`: the key-entry state machine (`Press`/`Release` with key codes
  11..95 as printed on the keys: 2nd/Inv, operand collection, learn mode via
  `State.StoreInstr`). Host hooks: `OnNop` (save state) and `OnStatusChange`.
- `Printer.java`: PC-100C printer emulation (paper content, character set, line rendering).
  `OnChange` (optional) runs after each printed line or paper advance (the
  desktop printer window follows the printing with it).
- `Importer.java` / `Exporter.java`: data import/export (`Op 96`/`Op 97` extensions).
- `Disassembler.java`: opcodes → source text.
- `BuiltinModules.java`: the built-in library modules and programs (file
  name and name shown), used by the app and the desktop. It must match the
  `modules/` and `programs/` directories (`BuiltinModulesTest`).
- `Assembler.java`: source text → opcodes. A Java port of `util/assemble`
  (same syntax, errors and output). `AssemblerTest` checks that both give the
  same bytes on every source in `modules/`, `programs/` and `examples/` (needs
  `python3`). Change both together.
- `Card.java`, `CardStore.java`: magnetic card contents (`2nd Write`/bank files).
- `CardDef.java`: text of a simple user label card (title, id, A'–E' and A–E labels)
  as `<carddef>` XML (the `util/rendercard` format), saved as `cardsrcNN` next to `cardNN`.
  The labels keep the `util/rendercard` items as markup (`x<sup>2</sup>`,
  `<sqrt/>`, `<ArrowR/>`): `CardMarkup.java` lists them (symbols, formats,
  drawn items, the Insert palette of the card editors) and parses them.
- `ProgramFiles.java`: loading and saving of programs (`.ti5p`), libraries
  (`.ti5l`), card banks (`.ti5b`) and the calculator state (ZIP + XML, see
  `file_format.txt`). Host UI state saved with it goes through `UiState`.
- `Tester.java`: built-in regression suite. Running `Op 99` on the calculator
  must display **49** (the number of tests passed). A negative value `-n` means
  test `n` failed. `CalculatorTest` runs it in `./gradlew :engine:test`.
  `KeypadTest` drives the engine through key presses (see `TestHost` for an
  in-memory host). `ProgramFilesTest` loads every generated `res/raw` file
  (skipped if the app was not built) and checks save/load round trips.
- `RomCpu.java` / `RomMath.java` / `RomData.java`: the original TI-59 ROM
  (`RomData`, generated from `workspace/emul` `dump.txt` and `Const.c`) run by
  a Java port of the CPU of the reference emulator. In ROM mode (the
  default) the arithmetic of `Number` uses the ROM algorithms (`romAdd`,
  `romMult`, …) and the trigonometric, logarithmic and power functions,
  10^x, roots and P→R/R→P are computed by the ROM (`Number.Rom()`), so they
  match the TI-59 to the last digit. `Op 95` switches to the classic mode
  (13-digit rounding and the Java functions, as previous versions) and
  `Op 94` sets it (0 classic, 1 ROM, returns the previous mode), saved
  as the `rom_mode` state param only when on. CLI: `--no-rom` starts in
  classic mode, `--rom DIR` loads another dump. `NumberTest` runs in
  classic mode, `RomMathTest` checks the ROM against the reference emulator.
- Host interfaces the app or CLI implement: `Scheduler` (run loop),
  `DisplaySink` (LED display), `HelpSink` (label card and help), `FileStore`
  (files), `ErrorSink` (I/O error reports), and `BankStore` (card bank files).

App (`app/src/main/java/net/obry/ti5x/`):

- `Main.java`: the activity. Creates `Global.Engine` (`Calculator`) with `AppHost`
  (scheduler on the UI `Handler`, error dialogs, bank files), `Display`,
  `LabelCard`, and `AppData` as the host services.
- `ButtonGrid.java`: draws the keypad, handles touch and click/vibrate
  feedback, and passes key presses to `Global.Engine.Keys`.
- `Display.java`: the LED display view. `LabelCard.java`: the label card and help
  (tap/long press in Pgm 00 opens `CardEditor`).
- `CardEditor.java`: in-app editor of the user program label card, saved in
  `Ti5x/Card/inapp.png` and `.xml`. `CardRenderer.java`: the card as a bitmap,
  drawn by `face/.../CardRenderer.java` (shared with the desktop).
- `Persistent.java`: background load/save tasks, built-in modules from
  `res/raw`, saved state location, and bank file location, on top of `ProgramFiles`.
- `PrinterActivity.java`: shows and saves the printer paper.
- `AppData.java`: file access (Storage Access Framework, with a fallback).
- `Global.java`: static singletons (`Engine`, `Calc`, `Disp`, `Buttons`, `Print`, `Label`, …) for the UI.

Calculator face (`face/src/main/java/net/obry/ti5x/face/`), pure Java with
the same rules as the engine. The app and the desktop draw the face with the
same code, so they look the same:

- `Painter.java`: the drawing operations the face needs. `AndroidPainter`
  (app, on `Canvas`) and `Java2DPainter` (desktop) implement it.
- `KeypadFace.java` (button table, drawing, hit test), `DisplayFace.java`
  (seven-segment LED display), `CardFace.java` (label card), `Colors.java`
  (must match `res/values/colors.xml`, checked by `ColorsTest`), `Hsva.java`,
  `LayoutSpec.java` (display and card heights of `res/layout*/main.xml`),
  `CardRenderer.java` (the user label card of a `CardDef`, like
  `util/rendercard` user style, in DejaVu Sans): drawn as a real blank TI
  user card (tan #9e7a52, cells over the visible 70/72 of the width, the TI
  logo and lettering of `card-top.txt`, traced from a photo `util/card-top.png`
  by `util/trace-card-top`; `util/rendercard` draws the same art). The
  `CardDef` style `WHITE` (`util/rendercard` style `white`) is the white
  blank TI card instead: a black top band with the art in white between two
  arrow boxes, a black slot strip, its own rows and cells (the `White*`
  constants, measured on the photo `util/card-white.png`, the same in
  `util/rendercard`). The card editors choose the style.
- Any change to the look of the face goes here, not in `ButtonGrid`/`Display`/`LabelCard`.

Desktop GUI (`desktop/src/main/java/net/obry/ti5x/desktop/`), Swing with no
third-party dependency (it must build with `util/build-desktop`, JDK only):

- `Main.java`: the window and the engine (`--lib`, `--keys`, `--overlay`,
  `--screenshot FILE --size WxH` renders the face headless to a PNG).
- `FacePanel.java`: lays out `DisplayPanel`, `CardPanel` and `KeypadPanel` as
  the phone layout, scaled from the reference phone (Pixel 5, 1080x1994 px at
  440 dpi: same pixels as the app at that size), with a bottom margin.
- `SwingScheduler.java`: `Scheduler` on the Swing event thread. It goes back to
  the event loop between task batches so keys work while a program runs.
- `DesktopHost.java`: files under `%APPDATA%\ti5x` or `~/.local/share/ti5x`.
- `DesktopState.java`: saved state as the app (`State/module.ti5l` for the
  library, `State/state.ti5s` for the rest), restored at start (the Master
  Library at first start), saved on close and on Nop. Also loads modules and
  programs (built in: `raw/` in the jar) and saves/exports programs.
- `PrinterWindow.java`: the PC-100C paper (View ▸ Printer, opens by itself at
  the first print), the buttons of the app's printer screen with its icons
  (`VectorIcon.java` draws the `res/drawable` vector icons), Save as Text,
  and Tear Off as one PNG with the paper in columns of 200 lines (desktop
  only; the app saves pages).
- `CardEditorDialog.java`: the label card editor of the user program, as the
  app's `CardEditor` (click or long press on the card in Pgm 00, or File ▸
  Label Card…); the card logic is in `DesktopState`.
- `HelpViewer.java`: the help pages (ti5x, module, program) written to
  `Help/` and shown in a browser window beside the calculator (a Chromium
  `--app` window, else a new Firefox window, else the default browser;
  `-Dti5x.browser=default|firefox|COMMAND` forces the choice).
- `DarkFrame.java`: the dark title bar on GNU/Linux, drawn by Swing (the
  Metal window decorations with a dark theme): GNOME draws the frames of
  X11 windows from the system Light/Dark style only. Windows keeps its own.
- `Settings.java` / `PreferencesDialog.java`: the desktop preferences (key
  click `ClickSound.java`, help browser, size, data folder), Java preferences.
- `DarkMenus.java`: the menus in the colours of the app's menus (bar as the
  action bar, drop-down menus #2c2c2c with white labels), basic Swing look.
- `MenuBar.java`: the File/View/Help menus (the file features of the app
  menu, with the native file dialogs) and the status (as the app action
  bar). `LastDirs.java`: last directory of each kind of file dialog (Java
  preferences).
- `KeyboardInput.java`: PC keyboard mapping (its `Help` table is shown by the
  right-click menu). Windows: `util\build-desktop.cmd`, `ti5x-gui.cmd`.

Command line (`cli/src/main/java/net/obry/ti5x/cli/`):

- `Main.java`: options (see `ti5x --help`). `Session.java`: loads the
  program (`.ti5p`, source text or `--opcodes`) and `--lib` modules, presses the
  `--keys` script when the calculator is idle, reads more key scripts from stdin
  in interactive mode, and runs the event loop (`ConsoleScheduler`, real time or
  `--fast`). `ConsoleDisplay` prints the display (`--trace`: one line per
  change) and the printer output. `ConsoleHost`: files under `--dir`.
  On a terminal the input is read key by key (`TerminalMode`: `stty
  -icanon -echo`, restored on exit; `LineEditor`: Tab sends the line + `r/s`).
- Key scripts use `engine/…/KeyNames.java` (assembler spellings; second
  functions include the 2nd press).
- Examples:
  ```sh
  ti5x --trace --fast --max-steps 50 examples/counter/prog
  ti5x --keys "op 99"                 # built-in tests, shows 49.
  ti5x --lib app/src/main/res/raw/ml.ti5l --keys "pgm 01 sbr ="
  ```

Rules for the engine:

- Engine code must not import `android.*`, `androidx.*`, or `R`.
- Engine code may only use Java APIs available on Android API 23.
- The engine reaches the UI only through the host interfaces, never through `Global`.

## Domain notes

- Program memory holds opcodes 00–99, one per step. `MaxProgramSteps` is 1500
  (the original had 960). Bank 0 is the user program. Banks 01..99 are the
  programs of the loaded library module, selected with `2nd Pgm nn`.
- Opcodes are "merged codes": key row/column (11..95). A 2nd function is the
  key code with 5 added to the column modulo 10 (`ln x` = 23, `log` = 28). Some
  instructions are merged with `Ind` (e.g. `RC*` = 73).
- Number display, rounding, and error state (flashing `9.9999999 99`) must
  match the real calculator. Check behaviour against the TI-59 manuals before
  "fixing" something that looks odd.
- File formats must stay compatible: existing user `.ti5p`/`.ti5b` files and
  the saved state (`state.ti5s`) must still load after any change.
- Use `Global.StdLocale` (US) for all number/string formatting, never the default locale.

## Code style

Follow the existing style:

- 2-space indentation, braces on the same line.
- PascalCase for methods and most fields (`SetShowing`, `CurBank`, `InvState`).
- Multi-line parameter lists with the parenthesis on its own line, as in the existing code:
  ```java
  void SetShowing
     (
        String ToShow
     ) {
  ```
- Comments in `/* ... */` or `//` explaining the TI-59 behaviour being emulated.

## Testing

- Engine unit tests: `./gradlew :engine:test` (JUnit 5, `engine/src/test/`).
- CLI tests: `./gradlew :cli:test` (`SessionTest` runs whole sessions in memory).
- Calculator behaviour: run `Op 99` and check that the display shows `48`.
  When fixing a calculator bug, add a test case to `Tester.java` (and update the expected count everywhere it is mentioned).
- Assembler/disassembler changes: `./gradlew :engine:test` (`AssemblerTest`)
  and `util/check-assemble-disassemble`.
- UI changes: test on a device/emulator (portrait and landscape, phone and tablet layouts).
- Face changes: compare the app on the Pixel 5 emulator with
  `./ti5x-gui --size 1080x1994 --screenshot FILE` (ImageMagick `compare -metric AE`).

## Git

- Commit messages: a short sentence ending with a period
  (e.g. `Fix 2nd List to list the currently loaded program.`), with an optional body.
- Work on a branch and target `master`.
