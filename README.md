# PocketPod / 多功能随身工具箱

[中文](#中文) · [English](#english)

> 一款纯绿色、无广告、无内购的 Android 实用工具集合。
> 一个 App，集齐吉他调音、尤克里里调音、节拍器、户外定位、轨迹记录、锻炼计时和提肛运动计时。

**核心特点：Core Highlights**

- 无广告、无弹窗、无强制登录
- 无付费解锁和应用内购买
- 核心功能可离线使用，数据尽量保留在本机
- 直观的复古 iPod 风格操作界面，支持触控与回拨滚轮式操作
- 支持 Android 7.0（API 24）及以上设备

---

## 中文

### 下载 APK

如果你只想直接使用，不需要下载源代码：

1. 打开项目的 [Releases 页面](https://github.com/don2ccc/MyUsefulApp/releases)。
2. 下载最新版本中的 `.apk` 文件。
3. 在 Android 手机上允许“来自此来源的应用”，然后安装。

> 当前仓库尚未发布 Release 时，Releases 页面可能暂时为空。你也可以 Fork 本仓库并自行构建。

### 为什么选择 PocketPod？

PocketPod 把多个常用且零散的小工具收纳到一个精致的工具箱中，不堆复杂功能，不塞广告，也不用注册账号。

### 功能介绍

#### 吉他与尤克里里调音

- 支持标准吉他和尤克里里选项
- 实时麦克风拾音与音准检测
- 可直接播放各琴弦的参考音
- 支持 A4 基准音设置
- 针对常用演奏场景提供清晰的音准反馈

#### 精准节拍器

- 可调 BPM
- 支持多种常用拍号
- 强拍与普通节拍提示
- Tap Tempo 点拍测速
- 适合吉他、尤克里里、声乐及日常练习

#### 户外定位与轨迹辅助

- 实时经纬度和 GNSS 定位
- GPS 海拔、气压估算海拔和定位精度
- 实时运动速度
- 数字指南针与方位显示
- 标记当前位置为航点，查看与航点的距离和方向
- 环境传感器、卫星与海拔信息辅助户外使用

定位功能需要系统授予位置权限。所有定位功能都围绕设备本地传感器运行，不会要求你登录或上传轨迹。

#### 锻炼间隔计时器

- 可自定义训练时长、休息时长和训练轮数
- 内置 HIIT、Tabata 和组间休息方案
- 保存常用训练计划
- 自动记录训练完成历史
- 支持开始、暂停、重置和阶段提示

适合户外训练、力量训练、拉伸、HIIT 或自律计时。

#### 专注倒计时

- 自定义专注时长
- 开始、暂停、重置
- 简洁清楚的倒计时界面
- 减少学习、工作和日常任务中的打断

### 特别推荐：提肛运动计时器

**久坐、久站或需要规律盆底肌锻炼的朋友，可以把这个工具放在手机里，每天进行几分钟简单、低强度的律动训练。**

提肛运动（盆底肌收缩训练）适合在办公间隙、看电视、通勤放松或睡前进行，虽然不需要在外面展示，但可以清晰地完成：

- 向上收紧：跟随珊瑚色收缩阶段持续发力
- 自然放松：跟随青色放松阶段缓慢呼气
- 四级律动节奏：预热复苏、节奏提升、快速提拉、终极持久
- 固定 2 分钟完整训练
- 到点后自动提醒完成
- 可随时暂停或重新开始，不影响使用节奏

界面使用收缩和放松的动态圆环与相应颜色提示，操作简单、私密且方便携带；对于有痔疮、久坐办公、久站工作或希望改善盆底肌耐力的人，规律的提肛运动通常是很实用的日常健康习惯。

**重要提示：本工具提供的是计时与训练节奏提示，不是医疗产品，也不能替代医生诊断或痔疮治疗方案。**

如果出现疼痛、出血、异常不适、痔核脱出不能回纳或症状加重，请停止训练并及时就医。收紧时不憋气、不夹紧臀部、不屏息用力，并以舒适为原则。

### 纯绿色承诺

PocketPod 的定位和本地工具逻辑以设备自身传感器为基础：

- 无广告 SDK
- 无广告位和开屏广告
- 无会员或付费项目
- 无强制账号
- 不要求后台营销通知
- 不依赖云端完成核心计时、调音或定位功能
- 用户数据优先保留在本机

需要麦克风或位置权限时，应用会在具体功能使用时明确申请，并且你可以随时在系统设置中撤销。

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
4. 修改功能、界面、图标或品牌。
5. 使用 GitHub Actions、Android Studio 或 Gradle 自行构建并发布。

欢迎提交 Issue 和 Pull Request。二次发布时请保留必要的开源署名，并遵守项目所使用依赖的许可证。

---

## English

### Download the APK

For a ready-to-use version:

1. Open the [Releases page](https://github.com/don2ccc/MyUsefulApp/releases).
2. Download the latest `.apk` file.
3. Allow installation from unknown sources if your Android device requests it.

> The Releases page may be empty until the first release is published. You can also Fork the repository and build the app yourself.

### Features

#### Guitar and Ukulele Tuner

- Standard guitar and ukulele tuning
- Real-time microphone-based pitch detection
- Playable reference tones for individual strings
- Adjustable A4 reference pitch
- Clear visual tuning feedback

#### Metronome

- Adjustable BPM
- Multiple time signatures
- Accent and beat cues
- Tap Tempo
- Suitable for guitar, ukulele, singing, and daily practice

#### Outdoor Location and Trail Assistance

- Real-time latitude and longitude
- GPS altitude, barometric altitude, and location accuracy
- Movement speed
- Digital compass and direction
- Save the current position as a waypoint
- Calculate distance and bearing to a waypoint
- Barometer and environment sensor readouts

Location features require the system location permission. Core operations use local device sensors and do not require account login.

#### Workout Interval Timer

- Custom work, rest, and round settings
- Built-in HIIT, Tabata, and rest presets
- Save custom workout plans
- Record completed workout history
- Start, pause, reset, and phase feedback

#### Focus Timer

- Custom focus duration
- Start, pause, and reset controls
- A simple countdown for studying, working, or daily routines

### Highlight: Pelvic Floor / “Pelvic Squeeze” Timer

The 2-minute guided routine alternates between **contraction** and **relaxation** phases, making it easy to build a regular pelvic floor exercise habit during a work break or while sitting.

- Warm-up, rhythm, quick squeeze, and sustained phases
- Coral ring for contraction and teal ring for relaxation
- 2-minute countdown
- Start, pause, and reset controls
- Lightweight, private, and suitable for home or office use

This may be a practical daily habit for people who sit for long periods or want to improve pelvic floor strength. However, **regular pelvic floor training does not replace medical treatment**.

> The app is a timer and exercise rhythm guide, not a medical device or a hemorrhoid treatment. Stop exercising and seek medical advice if you experience pain, bleeding, worsening symptoms, or other concerning signs. Breathe normally and avoid breath-holding or excessive force.

### Privacy and Green-Software Promise

- No ads or ad SDKs
- No pop-up promotions
- No forced accounts
- No subscriptions or in-app purchases
- No cloud dependency for core timer, tuning, or location features
- Personal data is intended to remain on-device
- Microphone and location permissions are requested only for related features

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

### Contributing and Forking

You are welcome to Fork this project, customize the UI or tools, and publish your own APK. Please keep attribution information and follow the licenses of third-party dependencies.

Issues and Pull Requests are welcome.
