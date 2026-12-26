# MojoCalculator

A simple Android basic calculator app built with **Kotlin** and **Jetpack Compose**, styled after the default Android (Material 3 / Google Calculator) look and feel.

## Features

- **Basic Arithmetic**: Addition (`+`), subtraction (`−`), multiplication (`×`), and division (`÷`) with proper operator precedence.
- **Interactive Cursor / Text Pointer**: Tap anywhere inside the expression to place the blinking cursor, select text, or insert/delete digits and operators mid-expression — with the system soft keyboard suppressed.
- **Syntax-Tinted Operators**: Operators (`+`, `−`, `×`, `÷`) and grouping symbols (`(`, `)`, `%`) are subtly color-highlighted for quick readability.
- **Calculation History Drawer**: Tap the history icon or the bottom pill handle to browse past calculations, reload any expression, tap **Use** to insert a past result right at the cursor, or clear history.
- **Copy to Clipboard**: Tap the copy icon or the live preview result to copy it, with an animated `"Copied"` badge.
- **Smart Parentheses**: Single `( )` key that automatically inserts opening or closing parentheses, including implicit multiplication (e.g., `2(3+4)`).
- **Percentage Support**: Handles standalone percentages (`50%` → `0.5`) as well as relative addition/subtraction (`200+10%` → `220`, `200−10%` → `180`, `200×10%` → `20`).
- **Live Result Preview**: Animated preview line beneath the expression that evaluates as you type and gracefully trims incomplete trailing operators.
- **Decimal & Formatting Guards**: Prevents duplicate decimal points in the number token around the cursor, auto-prepends `0` when starting with `.`, formats numbers with commas, avoids floating-point rounding artifacts (e.g., `0.1 + 0.2 = 0.3`), and switches to scientific notation only for very large/small values.
- **Error Feedback**: Displays `"Can't divide by 0"` or `"Format error"` with a subtle horizontal shake animation and reject haptic feedback.
- **Material 3 UI & Themes**:
  - Dynamic wallpaper colors on Android 12+ with fallback light/dark palettes matching the default Android Calculator.
  - Rounded top display panel with auto-sizing expression input and subtle left-edge scroll fade.
  - 5×4 keypad with spring-animated circular-to-rounded-square press morph, subtle press scale, and haptic feedback.
  - Custom vector-drawn icons (`⌫` backspace, history, copy); tap backspace to delete before the cursor/selection or long-press to clear all.
- **Edge-to-Edge**: Adapts to system bars using `enableEdgeToEdge()`.

## Project Structure

```text
app/src/main/java/com/example/mojocalculator/
├── MainActivity.kt         # Edge-to-edge Activity, CalculatorScreen UI, keypad & previews
├── CalculatorEngine.kt     # Expression parser, evaluator, input guards, and formatter
└── ui/theme/
    ├── Color.kt            # Light and dark Material 3 calculator color palettes
    ├── Theme.kt            # MojoCalculatorTheme with Android 12+ dynamic color support
    └── Type.kt             # Typography definitions

app/src/test/java/com/example/mojocalculator/
└── CalculatorEngineTest.kt # Unit tests for arithmetic, precedence, %, formatting, and guards
```

## Tech Stack

- **Language**: Kotlin `2.2.10`
- **UI**: Jetpack Compose (BOM `2026.02.01`) & Material 3
- **Build System**: Gradle (AGP `9.5.3`)
- **SDK**: `minSdk 24` · `compileSdk 37` · `targetSdk 37`
- **Testing**: JUnit 4

## Getting Started

1. Clone the repository and open the project root in **Android Studio**.
2. Wait for Gradle sync to finish.
3. Run the app on an emulator or physical Android device (API 24+).

### Command Line

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

## License

This project is open source — add your preferred license file if you plan to distribute it.
