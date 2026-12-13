# AirTime

极简、省电的桌面时间小组件。

- 三种字形：晨光、双行、巨幕，在应用内左右滑动切换
- 字体选择页：系统、Outfit、Nunito、Barlow、Rubik、Space Grotesk、Bahiana、JetBrains Mono、E1234、McFries、Monoton、Nabla，以及 Baskervville、Big Snow、Chappa、Fulbo、Masego、Montreau、One Day、Pixopedia、Pulsar、Soria、Sunday、This July，每项右侧用该字体显示 `12345` 样本
- 语言选择页：中文 / English
- 日期位置（上 / 下，默认下）与日期格式（年月日 / 月日 / 日月年 / 日月，默认月日）也用整页单选，后两种按英文格式显示
- 自定义颜色（所有样式通用）：背景、小时、分钟、冒号、日期、星期、秒数各自可选「自动」、预设色或自定义，自定义支持色域面板与 Hex 输入
- 日期紧贴时间：晨光、巨幕收紧三分之二间距，双行收紧三分之一
- 默认纯色透明外观，无描边；背景色可自动、透明、预设或自定义
- 秒数显示在分钟右下角的小字位置，不显示“上午 / 下午”
- 点击小组件打开系统时钟：优先闹钟列表；国产系统若闹钟页不对外开放，则打开时钟应用本身
- 系统字体零唤醒：走时由系统 `TextClock` 驱动，日期在系统跨天广播时刷新
- 其它字体由应用绘制成位图，每分钟刷新一次（见下）

## 字体与桌面

Android 12 起，桌面会用**受限 Context** 来 inflate 小组件的 RemoteViews，此时 `TextView` 会跳过 `android:fontFamily="@font/..."`，App 自带字体在桌面上全部回退为系统字体（应用内预览正常，因为预览是应用自己 inflate）。RemoteViews 也没有把 `Typeface` 或 drawable 跨进程传过去的通道，自定义 View 在桌面进程里加载不到 App 的类。

因此分成两条渲染路径：

| 字体 | 桌面实现 | 开销 |
| --- | --- | --- |
| 系统 | `TextClock` 文本 | 零唤醒，零后台 |
| 其它 23 种 | 应用把数字画成位图（`BitmapClock`），宿主用 `ImageView` 着色显示 | 每分钟一次精确闹钟（`MinuteAlarm`）重绘 |

位图路径下，秒数仍是 `TextClock`（用系统字体）：它自己每秒走动，否则需要每秒唤醒。位图按「字体 + 字号 + 字距 + 文字」缓存在进程内，每分钟只重画变化的分钟数字；遮罩为单通道，颜色由宿主的 tint 决定，所以自定义颜色都无需重画。数字按该字体最宽数字的等宽格排布，和系统字体的等宽数字一致：比例字体（如 Monoton 的 `0` 是 `1` 的两倍宽）在巨幕样式下也能撑满可用宽度，不会只在中间占一块。

精确闹钟使用安装时授予的 `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`（无弹窗）。若系统未授予，降级为非精确闹钟，并在解锁、改时间、改时区时补刷新。

## 打开时钟

点击小组件的 PendingIntent 由桌面直接发给时钟应用，不经过 AirTime 自己的 Activity。ColorOS 等国内系统会拦截「一个应用拉起另一个应用」并把发起方推到前台，两跳的链路正是这样坏掉的。

目标在绘制小组件时解析，顺序是：

1. 响应 `SHOW_ALARMS` 的闹钟页。用系统的默认处理者；可见但未导出、或挂在签名权限后的组件会被跳过，否则要等到点击时才失败。
2. 响应 `SET_ALARM` 的应用。能设闹钟的就是时钟，取它的启动入口打开时钟首页。
3. 常见时钟包名兜底：ColorOS / Oplus / OnePlus / vivo / 华为 / 荣耀 / 魅族 / 小米 / AOSP / Google / 三星。
4. 以上都没有时才落到 `ClockLaunchActivity`，点击时重新解析一次，仍然没有就提示「未找到可打开的时钟应用」。

`AndroidManifest.xml` 的 `<queries>` 随之列出这两个 action 与这些包名，否则 Android 11 起根本查不到它们。

## 尺寸

| 样式 | 默认尺寸 | 可调整 |
| --- | --- | --- |
| 晨光 | 4×2 | 高度 4×3、4×4，宽度固定 |
| 双行 | 2×3 | 宽度 3×3、4×3，高度固定 |
| 巨幕 | 4×3 | 高度 4×4，宽度固定；数字随高度变高变窄 |

桌面入口分为晨光（4×2）、双行（2×3）、巨幕（4×3）三个 provider；从应用内“添加到桌面”时会按当前样式选择对应入口。入口名称使用字形名，格数由 Launcher 在名称下方自动标注，避免重复。

“添加到桌面”的弹窗预览通过 `AppWidgetManager.EXTRA_APPWIDGET_PREVIEW` 传入当前字体与颜色的 `RemoteViews`，所以和工作室头部预览一致；不支持该 extra 的桌面会回退到静态 `previewLayout`（默认系统字体、24 小时制、自动配色）。

## 构建

```bash
gradlew.bat assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

发布版：

```bash
gradlew.bat assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`。签名读取项目根目录的 `keystore.properties`（`storeFile`、`storePassword`、`keyAlias`、`keyPassword`），密钥与口令都已列入 `.gitignore`，不会进仓库；没有这个文件时发布版照样编译，只是未签名。

发布版不跑 lint vital（`lint { checkReleaseBuilds false }`）：lint 自身的引擎 `intellij-core` 与 `kotlin-compiler` 约 84 MB，只能从 `dl.google.com` 取，本机网络下会超时，且 `--offline` 无法用本地副本替代。需要这项检查时，在网络允许的环境执行 `gradlew lintRelease`。

## 安装到模拟器

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.airtime.widget/.MainActivity
```

## 添加小组件

- 打开 AirTime，左右滑动挑选样式后点「添加到桌面」；或
- 长按桌面空白处 → 小组件 → AirTime
- 长按已添加的小组件 → 编辑，可再次修改该实例的样式、语言、字体与各项颜色

## 结构

- `Style`：三种字形的构图、默认尺寸与字距
- `Font`：数字字体表；系统字体走文本，其它字体交给 `BitmapClock`
- `BitmapClock`：把时间画成可着色的位图遮罩（桌面拿不到 App 字体）
- `MinuteAlarm` / `MinuteReceiver`：位图字体每分钟重绘；全部用系统字体时自动取消
- `WidgetKind`：4×2 / 2×3 / 4×3 三个桌面入口
- `WidgetRenderer`：共用的 RemoteViews 渲染（按可用宽高计算字号、日期 / 时钟块动态组装、颜色、圆角背景）
- `WidgetEditor`：滑动样式预览、选项页、显示选项与自定义颜色
- `OptionActivity`：语言、字体、日期位置与日期格式的整页单选列表
- `ConfigActivity`：单个小组件的配置
- `MainActivity`：样式工作室，设置即新小组件的默认值
- `DateChangeReceiver`：跨天 / 时区 / 解锁时刷新
- `ClockTarget`：找出点击应该打开的目标（闹钟页 / 时钟应用首页）
- `ClockLaunchActivity`：兜底跳板，仅在找不到时钟目标时使用，并提示原因

## 字体许可

Outfit、Nunito、Barlow、Rubik、Space Grotesk、Bahiana、JetBrains Mono、E1234、Monoton 和 Nabla 均使用 SIL Open Font License 1.1。

麦当劳薯条体（McFries）由麦当劳出品，可免费商用，使用需注明 #麦当劳薯条体。Nabla 为可变彩色字体，Android 13 及以上显示彩色立体效果，较低版本回退为单色轮廓。

Baskervville、Big Snow、Chappa、Fulbo、Masego、Montreau、One Day、Pixopedia、Pulsar、Soria、Sunday、This July 来自喵闪字库的字体包，版权归各字体原作者所有；商用前请联系作者获得授权。
