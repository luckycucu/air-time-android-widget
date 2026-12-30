<p align="center">
  <img src="docs/imgs/icon.png" width="120" alt="AirTime icon">
</p>

# AirTime

中文 | [English](README_EN.md)

极简、省电的安卓系统桌面时间小组件。

- 点击桌面组件可以跳转系统时钟软件
- 可以设置字体和颜色

## 预览

| 晨光 | 双行 | 巨幕 |
| :---: | :---: | :---: |
| ![晨光](docs/imgs/morning.png) | ![双行](docs/imgs/two-line.png) | ![巨幕](docs/imgs/huge.png) |

## 安装

到 [Releases](https://github.com/luckycucu/air-time-android-widget/releases) 下载最新安装包（APK）并安装。

## 字体与桌面

| 字体 | 桌面实现 | 开销 |
| --- | --- | --- |
| 系统（推荐） | `TextClock` 文本 | 零唤醒，零后台 |
| 其它 23 种 | 应用把数字画成位图（`BitmapClock`），宿主用 `ImageView` 着色显示 | 每分钟一次精确闹钟（`MinuteAlarm`）重绘 |

## 尺寸

| 样式 | 默认尺寸 | 可调整 |
| --- | --- | --- |
| 晨光 | 4×2 | 高度 4×3、4×4，宽度固定 |
| 双行 | 2×3 | 宽度 3×3、4×3，高度固定 |
| 巨幕 | 4×3 | 高度 4×4，宽度固定；数字随高度变高变窄 |

## 添加小组件

- 打开 AirTime，左右滑动挑选样式后点「添加到桌面」(部分手机支持)
- 长按桌面空白处 → 小组件（或卡片、小部件） → AirTime
- 长按已添加的小组件 → 编辑，可再次修改该实例的样式、语言、字体与各项颜色

## 字体许可

Outfit、Nunito、Barlow、Rubik、Space Grotesk、Bahiana、JetBrains Mono、E1234、Monoton 和 Nabla 均使用 SIL Open Font License 1.1，可商用。

麦当劳薯条体（McFries）由麦当劳出品，可免费商用。

Baskervville、Big Snow、Chappa、Fulbo、Masego、Montreau、One Day、Pixopedia、Pulsar、Soria、Sunday、This July 来自喵闪字库的字体包，均为可商用字体。

## 开源协议

本项目代码基于 [MIT License](LICENSE) 开源。
