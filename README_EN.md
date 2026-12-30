<p align="center">
  <img src="docs/imgs/icon.png" width="120" alt="AirTime icon">
</p>

# AirTime

[中文](README.md) | English

A minimal, battery-friendly Android home screen clock widget.

- Tap the home screen widget to open the system clock app
- Fonts and colors can be customized

## Preview

| Morning | Two-line | Huge |
| :---: | :---: | :---: |
| ![Morning](docs/imgs/morning.png) | ![Two-line](docs/imgs/two-line.png) | ![Huge](docs/imgs/huge.png) |

## Installation

Download the latest APK from [Releases](https://github.com/luckycucu/air-time-android-widget/releases) and install it.

## Fonts and rendering

| Font | Desktop implementation | Cost |
| --- | --- | --- |
| System (recommended) | `TextClock` text | No wakeups, no background work |
| The other 23 fonts | The app draws the digits as bitmaps (`BitmapClock`), and the host displays them tinted via `ImageView` | One exact alarm per minute (`MinuteAlarm`) to redraw |

## Sizes

| Style | Default size | Adjustable |
| --- | --- | --- |
| Morning | 4×2 | Height 4×3, 4×4; width fixed |
| Two-line | 2×3 | Width 3×3, 4×3; height fixed |
| Huge | 4×3 | Height 4×4; width fixed; digits grow taller and narrower with height |

## Adding the widget

- Open AirTime, swipe left or right to choose a style, then tap "Add to home screen" (supported on some phones)
- Long-press an empty area on the home screen → Widgets → AirTime
- Long-press the added widget → Edit to change its style, language, font and colors again

## Font licenses

Outfit, Nunito, Barlow, Rubik, Space Grotesk, Bahiana, JetBrains Mono, E1234, Monoton and Nabla are licensed under the SIL Open Font License 1.1 and may be used commercially.

McFries is produced by McDonald's and may be used commercially for free.

Baskervville, Big Snow, Chappa, Fulbo, Masego, Montreau, One Day, Pixopedia, Pulsar, Soria, Sunday and This July come from the Miaoshan Font Library font pack and may all be used commercially.

## License

The code in this project is open source under the [MIT License](LICENSE).
