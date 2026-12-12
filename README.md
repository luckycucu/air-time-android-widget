# AirTime

极简、省电的桌面时间小组件。

- 三种字形：晨光、双行、巨幕，在应用内左右滑动切换
- 字体下拉切换：系统、Outfit、Nunito、Barlow、Rubik、Space Grotesk、Bahiana、JetBrains Mono、E1234、McFries、Monoton、Nabla
- 语言下拉切换：中文 / English
- 日期位置（上 / 下，默认下）与日期格式（年月日 / 月日 / 日月年 / 日月，默认月日），后两种按英文格式显示
- 双色开关（默认关闭）：开启后出现小时颜色与分钟颜色（自动 / 预设 / 自定义），所有样式通用
- 日期紧贴时间：晨光、巨幕收紧三分之二间距，双行收紧三分之一
- 默认纯色透明外观，无描边；支持预设背景色、自定义背景色和文字深浅
- 秒数显示在分钟右下角的小字位置，不显示“上午 / 下午”
- 点击小组件直接打开系统时钟（优先闹钟页）
- 零权限、无后台服务：走时由系统 `TextClock` 驱动，日期在系统跨天广播时刷新

## 尺寸

| 样式 | 默认尺寸 | 可调整 |
| --- | --- | --- |
| 晨光 | 4×2 | 高度 4×3、4×4，宽度固定 |
| 双行 | 2×3 | 宽度 3×3、4×3，高度固定 |
| 巨幕 | 4×3 | 高度 4×4，宽度固定；数字随高度变高变窄 |

桌面入口分为 4×2、2×3、4×3 三个 provider；从应用内“添加到桌面”时会按当前样式选择对应入口。入口名称、说明与预览都会标注占用的格数，例如“占用 4×3，可调高到 4×4”。

## 构建

```bash
gradlew.bat assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

## 安装到模拟器

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.airtime.widget/.MainActivity
```

## 添加小组件

- 打开 AirTime，左右滑动挑选样式后点「添加到桌面」；或
- 长按桌面空白处 → 小组件 → AirTime
- 长按已添加的小组件 → 编辑，可再次修改该实例的样式、语言、字体与背景颜色

## 结构

- `Style`：三种字形的构图、默认尺寸与字距
- `Font`：数字字体与对应的嵌套时钟块布局（RemoteViews 不能运行时换字体）
- `WidgetKind`：4×2 / 2×3 / 4×3 三个桌面入口
- `WidgetRenderer`：共用的 RemoteViews 渲染（按可用宽高计算字号、标签 / 日期 / 时钟块动态组装、颜色、圆角背景）
- `WidgetEditor`：滑动样式预览、语言 / 字体下拉、显示选项、背景颜色与文字颜色
- `ConfigActivity`：单个小组件的配置
- `MainActivity`：样式工作室，设置即新小组件的默认值
- `DateChangeReceiver`：跨天 / 时区变化时刷新日期与星期
- `ClockLaunchActivity`：透明跳板，点击后打开系统时钟

## 字体许可

Outfit、Nunito、Barlow、Rubik、Space Grotesk、Bahiana、JetBrains Mono、E1234、Monoton 和 Nabla 均使用 SIL Open Font License 1.1。

麦当劳薯条体（McFries）由麦当劳出品，可免费商用，使用需注明 #麦当劳薯条体。Nabla 为可变彩色字体，Android 13 及以上显示彩色立体效果，较低版本回退为单色轮廓。
