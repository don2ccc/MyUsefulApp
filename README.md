# Marmot Kit / 多功能随身工具箱

[中文](#中文) · [English](#english)

> 一款纯绿色、无广告、无内购的 Android 多功能随身工具箱。
> 一个 App，集齐**音乐助手（调音/节拍器）**、**户外助手（GNSS/指南针/航点簿）**、**锻炼助手（HIIT/提肛律动/专注）**、**AR 测距仪**、**磁场探测**、**爱车养护**、**社交场合（手持弹幕/聚会游戏）**以及**人生进度条（黑白极简桌面微件）**。

**核心特点 / Core Highlights**

- 无广告、无弹窗、无会员付费与内购
- 无强制登录，全部工具支持离线或本地运行，数据保留在本机
- 极简 Bento 卡片布局与可自定义的个人签名首页，搭配多种复古机身材质主题
- 支持 **Android 7.0（API 24）** 及以上设备（AR 测距功能支持 ARCore 兼容设备，非 AR 设备也可正常使用其余全部功能）

---

## 中文

### 下载 APK

如果你只想直接使用，不需要下载源代码：

1. 打开项目的 [Releases 页面](https://github.com/don2ccc/MyUsefulApp/releases)。
2. 下载最新版本中的 `.apk` 文件。
3. 在 Android 手机上允许“来自此来源的应用”，然后安装。

> 当前仓库尚未发布 Release 时，Releases 页面可能暂时为空。你也可以 Fork 本仓库或下载源码使用 Android Studio 自行构建安装。

### 首页与机身个性化

- **极简无干扰主页**：去掉了多余的底部导航栏与重复的时间/电量显示，设置按钮收纳于右上角；Bento 网格卡片直达 8 大工具模块。
- **长按编辑个人标语**：主界面顶部的欢迎语/标语支持**长按**就地变为可编辑输入框，输入完成后点击页面任意其他位置即可自动保存。
- **土拨鼠特工 AI 浮标助手**：右下角常驻可爱的土拨鼠特工入口，点击后整屏毛玻璃化并弹出可关闭的聊天浮窗；支持直接调起或操作内置工具（如点亮弹幕、摇骰子、控制节拍器、查询爱车保养与人生进度）。
- **多款机身材质与安全密钥库**：支持在「机身设置」中切换**经典纯白**、**经典阳极银**、**暖沙钛金**与**深空黑铝制**外观，调节按键音效、震动与 `A4` 基准音高，并支持安全加密配置自己的 AI API Key（`Android Keystore AES-256-GCM` 硬件级加密，已排除系统云备份）。

### 功能全览

#### 01 · 音乐助手（调音器 & 节拍器）

- **琴弦调音器**：支持标准吉他、尤克里里与半音阶模式；实时麦克风拾音与音分偏差指示，可点击任意琴弦播放合成拨弦参考音。
- **精准节拍器**：支持 `40–220 BPM` 无级调节、`4/4`、`3/4`、`2/4`、`6/8` 等多种拍号、强弱拍声音区分以及 **Tap Tempo 点拍测速**。

#### 02 · 户外助手（GNSS · 指南针 · 航点簿）

- **实时遥测数据**：读取 GNSS 经纬度、GPS 海拔、气压计估算海拔、水平精度以及实时运动速度。
- **数字指南针与航点导航**：将当前位置或收藏的地点设为导航目标，实时指示目标方位角与直线距离。
- **位置航点簿**：支持本地保存重要地点（营地、停车点、观景台等名称、分类、备注与海拔坐标），随时一键发起回程指引。
- **气压与卫星面板**：查看当前气压、环境读数及卫星定位状态。

#### 03 · 锻炼助手（间歇 · 律动 · 专注 · 记录）

采用统一简洁的四标签切换设计，内置独立圆环可视化计时体验：

- **间歇训练（HIIT / Tabata）**：支持行内步进调节训练时长、休息时长与组数，内置常用预设，支持保存自定义训练方案与自动记录完成历史。
- **专注倒计时**：自定义专注时长，提供开始、暂停、重置与完成提示，减少工作与学习打断。
- **健康律动训练（提肛运动计时器）**：
  - 专为久坐、久站人群设计的私密、低强度 2 分钟四级律动训练（预热复苏、节奏提升、快速提拉、终极持久）。
  - 界面通过**圆环缩放与颜色变化**直观引导：**收缩阶段圆环缩小**（暖珊瑚色），**放松阶段圆环还原舒展**（青色），安静隐蔽、无需紧盯文字。
  - **重要健康提示**：本工具仅提供计时与训练节奏提示，不是医疗设备，也不能替代医生诊断或治疗方案。如出现疼痛、出血、痔核脱出不能回纳或症状加重，请停止训练并及时就医；收紧时保持正常呼吸、不要憋气或过度用力。

#### 04 · AR 测距仪（3D 空间测量）

- **智能兼容与权限引导**：自动请求相机权限；若设备不支持或未安装 Google Play Services for AR（ARCore），提供清晰友好提示，不影响其他模块使用。
- **中心准星与动态连线**：屏幕中心显示白色十字准星，优先命中 AR 平面与特征点，并支持 `Instant Placement` 应对纹理较少的墙面；打点 A 后移动手机，实时渲染动态测距线与估算距离。
- **垂直高度锁定**：顶部一键开启「锁定垂直」后，第二个点自动对齐第一个点的水平坐标，仅测量垂直 `Y` 轴高度差（适合精准测量房间层高或门框高度）。
- **辅助控制**：支持撤销（Undo）、清空（Clear）以及 `m / cm` 与 `ft / in` 单位切换，退出页面自动释放 ARSession 与相机资源。

#### 05 · 磁场探测（墙体钢筋 & 异常磁场检测）

- **三轴磁力计实时波形**：复用设备磁力计传感器实时绘制磁场强度变化曲线（`ΔµT`）。
- **基准校准与阈值告警**：支持一键校准当前环境背景磁场、记录峰值并自定义告警阈值；接近墙内钢筋、电线暗管或异常磁性物体时，自动触发频率递进的盖革计数器式音效与震动反馈。

#### 06 · 爱车养护（本地 Room 数据库管理）

- **多车档案管理**：记录车型名称、车牌号、年款、当前总里程以及「爱车规格备忘卡」（随时查阅机油标号、冷胎压、轮胎尺寸、雨刮规格等）。
- **保养到期雷达**：只需更新当前总里程，系统自动按**里程间隔**与**时间间隔**双维度监测机油机滤、滤芯、轮胎刹车、油液火花塞、年检/保险等项目，展示寿命进度条与临近/超期预警。
- **维保档案时间轴**：完整记录每次更换了什么配件、服务日期、当时里程、维修门店（自动提取常用门店快捷标签）、费用与质保备注，支持关键词与分类快速检索。
- **养车账单洞察**：自动汇总累计维保支出、各分类花费占比，并推算单公里维保成本（`¥/km`）。

#### 07 · 社交场合（手持弹幕 & 聚会游戏）

- **LED 手持弹幕（极简纯黑版）**：
  - 专为接机、演唱会、嘈杂酒吧交流或行车提示后车/路人设计，**纯黑（`#000000`）底高对比大字滚动，零广告秒开**。
  - 支持 **LED 点阵 / 高清大字**切换、5 种高对比灯色（纯白/琥珀/莹绿/冰蓝/炽红）、4 档滚动速度与静止居中、3 档字体大小及**醒目闪烁**开关。
  - 内置「全屏横屏举牌」90° 强制横置铺满模式（无视系统竖屏锁）与屏幕常亮，轻触屏幕呼出极简暂停/退出悬浮控制。
- **摇骰子**：支持 **1 颗 / 2 颗**自由切换，基于系统 `SecureRandom` 生成无偏纯随机点数，配有翻滚动画、仿真敲击音效与历史记录条；支持**「盖盅隐藏」模式**，摇完先扣住骰盅、点击再揭晓，适合玩吹牛或猜点数。
- **转瓶指人**：手机平放桌面一按即转，指针平滑减速随机停在某位朋友方向，用来决定谁买单、谁先出牌或玩真心话大冒险。
- **数字炸弹**：支持 `1~50 / 100 / 300` 区间预设，朋友们轮流报数，安全范围实时收窄，踩中隐藏炸弹时触发震动与音效。

#### 08 · 人生进度（黑白极简进度条 & 桌面小组件）

- **纯本地时间流逝计算**：设定出生日期与预估寿命后，实时精确计算**今日已过**、**今年已过**（自动适配平闰年）与**人生已过**百分比、已走过天数/周数及剩余岁月。
- **黑白极简美学卡片**：支持白底黑条与纯黑反色两套高对比极简主题，内置「人生百年方阵（1 格 = 1 年）」视图与可选的主菜单首页置顶开关。
- **Android 手机桌面原生微件**：支持一键添加或从桌面微件库添加 `Marmot Kit · 人生进度条` 到手机桌面，并可自由切换在桌面显示「三合一 / 仅今日 / 仅今年 / 仅人生」。

### 纯绿色承诺

- 无广告 SDK、无开屏广告与推广弹窗
- 无会员订阅、无内购项目
- 无强制账号注册，核心数据（设置、训练计划、航点簿、爱车档案与维保记录）全部保存在本机
- 麦克风（调音）、定位（户外助手）、相机（AR 测距）均在进入对应功能时按需申请，可随时在系统设置中撤销

### 从源码构建

环境要求：

- Android Studio
- JDK 11 或更高版本
- Android SDK 24+

克隆并构建：

```bash
git clone https://github.com/don2ccc/MyUsefulApp.git
cd MyUsefulApp
./gradlew assembleDebug
```

生成的调试 APK 位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Fork 与二次开发

欢迎 Fork：

1. 打开 [MyUsefulApp 仓库](https://github.com/don2ccc/MyUsefulApp)。
2. 点击右上角 **Fork**。
3. 在 Android Studio 中打开你的仓库副本。
4. 自由修改或扩展功能、界面主题与图标。
5. 使用 Android Studio 或 Gradle 自行构建并安装到手机。

---

## English

### Download the APK

For a ready-to-use version without building from source:

1. Open the [Releases page](https://github.com/don2ccc/MyUsefulApp/releases).
2. Download the latest `.apk` file.
3. Allow installation from unknown sources if your Android device requests it.

> The Releases page may be empty until a release is published. You can also Fork or clone the repository and build the APK directly in Android Studio.

### Home & Customization

- **Decluttered Bento Home**: Streamlined navigation with no redundant bottom bar or simulated status-bar clock/battery; device settings live cleanly in the top-right header.
- **Long-Press Editable Home Motto**: Long-press the greeting card on the home screen to edit it inline, then tap anywhere else to save automatically across sessions.
- **Marmot Agent AI Overlay**: A floating Marmot mascot in the bottom-right corner blurs the backdrop with frosted glass and opens a dismissible AI chat window capable of calling Marmot Kit tools directly (LED marquee, dice roller, metronome, timers, life progress, and car care insights).
- **Chassis Finishes & Encrypted AI Key Vault**: Switch between White, Silver, Titanium Sand, and Graphite themes, customize haptics/`A4` pitch, and securely store your own Gemini or HTTPS OpenAI-compatible API key encrypted locally via `Android Keystore AES-256-GCM` (excluded from cloud backups).

### Features

#### 01 · Music Studio (Tuner & Metronome)

- **Instrument Tuner**: Standard Guitar, Ukulele, and Chromatic modes with live microphone pitch detection and Karplus-Strong synthesized reference string playback.
- **Metronome**: Adjustable `40–220 BPM`, multiple time signatures (`4/4`, `3/4`, `2/4`, `6/8`), accented downbeats, and Tap Tempo.

#### 02 · Outdoor Lab (GNSS · Compass · Waypoints)

- **Live Telemetry**: Latitude/longitude, GPS altitude, barometric altitude estimate, accuracy, and speed.
- **Digital Compass & Waypoint Book**: Save named location waypoints (coordinates, altitude, category, notes) locally and pin any waypoint as a live compass target with distance and bearing.
- **Environment Panel**: Barometer and satellite signal readouts.

#### 03 · Workout & Health (Intervals · Rhythm · Focus · History)

A unified 4-tab layout with centered progress rings:

- **Interval Timer**: Inline steppers for work/rest/rounds, HIIT & Tabata presets, custom saved workout plans, and automatic completion history.
- **Focus Countdown**: Configurable focus timer with start, pause, and reset controls.
- **Pelvic Floor Rhythm Timer**:
  - A discreet 2-minute, 4-stage guided routine alternating between contraction and relaxation.
  - Intuitive ring size & color cues: **the ring shrinks during contraction** (coral) and **expands back during relaxation** (teal) with no distracting text prompts required.
  - **Disclaimer**: This is a timing and rhythm aid, not a medical device, and does not replace medical diagnosis or treatment. Stop and consult a doctor if you experience pain, bleeding, or worsening symptoms.

#### 04 · AR Measure (3D Spatial Ruler)

- **Graceful Compatibility**: Requests `CAMERA` permission on demand and checks ARCore availability cleanly so devices without ARCore can still run every other tool.
- **3D Point-to-Point Measurement**: White center reticle with AR plane/feature hit-testing and Instant Placement fallback, live distance line between Point A and Point B, and midpoint distance callout.
- **Vertical Height Lock**: Top toggle locks the second point's horizontal X/Z coordinates to Point A, measuring pure vertical `Y`-axis height (ideal for ceiling height).
- **Controls**: Undo, Clear, and `m / cm` ↔ `ft / in` unit switching, with proper ARSession and camera lifecycle cleanup on exit.

#### 05 · Magnetic Field Detector

- **3-Axis Magnetometer Waveform**: Live `ΔµT` deviation trace using the device's magnetometer.
- **Baseline Calibration & Geiger Alert**: One-tap ambient baseline calibration, peak hold, adjustable alert threshold, and escalating audio/haptic Geiger clicks when approaching rebar, wiring conduits, or hidden magnetic sources.

#### 06 · Car Care & Garage (On-Device Room Database)

- **Multi-Vehicle Profiles**: Track car model, license plate, model year, current odometer reading, and a quick-reference **Specs Memo** (oil grade, tire pressure, wiper/tire sizes).
- **Smart Maintenance Radar**: Update your odometer to automatically track remaining km and days across oil changes, filters, tires/brakes, fluids, and annual inspection/insurance with overdue/due-soon alerts.
- **Searchable Service Timeline**: Log parts replaced, service date, odometer, shop location (with quick reuse of previous shops), cost, and warranty notes.
- **Expense Insights**: Calculates cumulative spending, category breakdown, and cost per kilometer (`¥/km`).

#### 07 · Social Party & Live Signage

- **Minimalist LED Marquee**: Zero-ad, instant-launch `#000000` black banner for airport pickups, concerts, noisy bars, or quick roadside/rear-car messages. Toggle between **LED Dot Matrix** and **Crisp Bold** styles, 5 high-contrast colors, scroll speeds/static mode, blink alert, quick preset phrases, and one-tap **90° Landscape Fullscreen Signboard** with wake-lock.
- **Dice Roller**: Toggle between **1 or 2 dice** powered by `SecureRandom` for unbiased rolls, complete with tumbling animation, wooden knock audio, roll history, and an optional **Covered Cup (Stealth)** mode that hides results until tapped open.
- **Spin the Pointer**: Lay the phone flat on a table and spin the decelerating pointer to randomly pick someone in the group.
- **Number Bomb**: Pick a `1~50 / 100 / 300` range, pass the phone around as players narrow the safe bounds, and watch out for the hidden bomb number.

#### 08 · Life Progress Bar & Home Screen Widget

- **100% Local Calculation**: Set your birth date and expected lifespan to track live percentages for **Today**, **This Year** (leap-year aware), and **Life**, plus days/weeks lived and a collapsible year-by-year **Memento Grid**.
- **Monochrome Home Screen Widget**: Switch between light-on-white and white-on-black minimalist bars, optionally pin the bar inside Marmot Kit's home screen, or pin the native **Marmot Kit Life Progress** AppWidget directly onto your Android launcher.

### Privacy & Green-Software Promise

- No ads, ad SDKs, pop-ups, subscriptions, or in-app purchases
- No forced accounts — settings, workout logs, waypoints, and car maintenance records stay on your device
- Microphone, location, and camera permissions are requested only when using the corresponding feature

### Build from Source

Requirements:

- Android Studio
- JDK 11 or later
- Android SDK 24+

```bash
git clone https://github.com/don2ccc/MyUsefulApp.git
cd MyUsefulApp
./gradlew assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```
