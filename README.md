<div align="center">

<img src="docs/banner.svg" alt="SereneHome（安心控）" width="100%" />

<br />

<h3>克制、通透、可安心托付的 Pixel × ColorOS 灵动桌面</h3>
<p>专为 <strong>Google Pixel 8 Pro</strong>（Android 10–16）打造 · Material You 动态取色 × ColorOS 流体大文件夹</p>

<p>
  <a href="https://github.com/caixy-plus/SereneHome/releases/latest">
    <img src="https://img.shields.io/github/v/release/caixy-plus/SereneHome?style=for-the-badge&logo=github&label=Release&color=1E5F9E" alt="Latest Release" />
  </a>
  <a href="https://github.com/caixy-plus/SereneHome/actions/workflows/android-release.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/caixy-plus/SereneHome/android-release.yml?style=for-the-badge&logo=githubactions&label=Build" alt="Android Build" />
  </a>
  <img src="https://img.shields.io/badge/Android-10%20~%2016-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 10-16" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-F4C16D?style=for-the-badge" alt="MIT License" />
  </a>
</p>

<p>
  <a href="https://github.com/caixy-plus/SereneHome/releases/latest"><strong>⬇️ 下载最新 APK</strong></a>
  &nbsp;·&nbsp;
  <a href="#核心特性"><strong>✨ 核心特性</strong></a>
  &nbsp;·&nbsp;
  <a href="#架构设计"><strong>🧭 架构设计</strong></a>
  &nbsp;·&nbsp;
  <a href="#pixel-8-pro-使用指南"><strong>📱 上手指南</strong></a>
  &nbsp;·&nbsp;
  <a href="#自行构建与签名"><strong>🛠️ 构建与签名</strong></a>
</p>

</div>

---

## ⬇️ 直接下载安装

所有正式版本均由 **GitHub Actions** 自动测试、打包并发布至右侧 **Releases** 首页，附带 `SHA256SUMS.txt` 校验文件：

- **手机端直接下载**：前往 [Releases 最新版本](https://github.com/caixy-plus/SereneHome/releases/latest)，下载 `SereneHome-v*-release.apk` 并安装。
- **ADB 命令行安装**：
  ```bash
  adb install -r SereneHome-v1.0.0-release.apk
  ```

> **说明**：当仓库未配置自定义签名密钥时，GitHub Actions 会自动使用 debug 密钥对 Release APK 签名，保证下载后可在 Pixel 上开箱即装；维护者也可按下方 [自定义签名](#自行构建与签名) 配置正式 keystore。

---

## ✨ 核心特性

| 模块 | 亮点说明 |
| :--- | :--- |
| **Pixel × ColorOS 融合桌面** | 透明系统壁纸承载 + Android 12+ 动态莫奈取色（Monet）；顶部 **流体云状态胶囊** 实时展示时间、受限休息数与加密数；**ColorOS 2×2 大文件夹** 支持卡片内直达与毛玻璃展开；Pixel 底部搜索栏 + Dock，上滑进入抽屉，双击空白直达壁纸工坊 |
| **全应用可用时段控制** | 支持 **「仅时段内可用 / 在时段内禁用」** 双模式；原生支持 **跨夜区间**（如 `23:00–次日 07:00`）、多时间段叠加、星期多选与 4 套预设（工作日午休晚间、仅周末畅玩、工作专注禁娱、夜间防沉迷）；受限图标自动柔灰，配合无障碍守护实现通知栏/多任务全局拦截 |
| **加密访问保护** | 独立主密码采用 `PBKDF2WithHmacSHA256`（120,000 次迭代 + 随机盐），连续 5 次输错锁定 30 秒；支持 Pixel 指纹快捷解锁、批量加锁与 4 档重锁时机（离开即锁 / 1 分钟 / 5 分钟 / 息屏重锁）；敏感页自动开启 `FLAG_SECURE` 防截屏 |
| **三重隐蔽空间** | 移入隐蔽空间的应用从桌面与抽屉彻底消失；支持三种隐蔽入口：**搜索框输入 `#暗码#`**、**主屏双指外扩手势**、**伪装计算器**（完整真实四则运算，输入暗码按 `=` 静默进入） |
| **智能 AI 壁纸工坊** | **本地智能引擎离线秒出**：中英文提示词解析情绪与色彩，内置 6 大艺术风格（灵动流体 / 晨雾山岚 / 极光丝带 / 液态玻璃 / 星云深空 / 东方墨韵），输出 1080×2400 OLED 柔粒防断层壁纸；**云端 AI（可选）** 支持 Gemini Imagen 与 OpenAI 兼容 `/v1/images/generations` 接口，API Key 经 Android Keystore `AES-256-GCM` 加密保存 |

---

## 🧭 架构设计

所有应用启动与全局切换均经过统一的策略仲裁管道，确保桌面内点击与系统多任务/通知栏切入拥有完全一致的管控行为：

```mermaid
flowchart LR
    A["主桌面 / 大文件夹 / 抽屉"] --> C["AppLaunchCoordinator"]
    B["AppGuardAccessibilityService<br/>(通知栏 / 多任务拦截)"] --> C
    C --> D["TimeWindowEvaluator<br/>(跨夜时段 & 临时放行)"]
    D -->|不在可用时段| E["TimeBlockedDialog<br/>(可验证临时放行 5 分钟)"]
    D -->|时段允许| F{"是否已加密且未解锁?"}
    F -->|是| G["PinVerifyDialog / BiometricPrompt<br/>(PBKDF2 + FLAG_SECURE)"]
    F -->|否| H["直接启动目标应用"]
    G -->|验证通过| I["SessionUnlockManager"] --> H
```

---

## 📱 Pixel 8 Pro 使用指南

1. **设为默认桌面**：打开「安心控」→ 点击搜索栏右侧设置图标 → **设为系统默认桌面**
2. **开启全局守护（推荐）**：前往 **无障碍应用守护** → 在系统无障碍列表中开启 **安心控 · 应用守护**（用于拦截通知栏与多任务切入）
3. **初始化安全密码**：首次开启加密锁或进入隐蔽空间时，按向导设置主密码与隐蔽暗码
4. **体验 AI 壁纸**：双击主屏空白处（或点顶部「AI 壁纸」）进入工坊；离线可直接生成 6 大风格壁纸，如需云端生图，点击右上角云端图标填入 API Key（加密存储在本地 Keystore）

---

## 🔒 隐私与安全承诺

- **零遥测 / 零云端上传**：无障碍服务仅监听窗口切换包名，且配置 `canRetrieveWindowContent="false"`，不读取任何屏幕文本。
- **凭据安全**：主密码与隐蔽暗码均通过带随机盐的 PBKDF2 慢哈希保存；云端 AI API Key 经 Android Keystore `AES-256-GCM` 加密存储。
- **防泄露保护**：验证界面、隐蔽空间与系统拦截页统一启用 `FLAG_SECURE`，防止截屏及最近任务缩略图泄露。

---

## 🛠️ 自行构建与签名

### 本地构建

```powershell
# Windows PowerShell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat testDebugUnitTest assembleRelease assembleDebug
```

```bash
# macOS / Linux
./gradlew testDebugUnitTest assembleRelease assembleDebug
```

产物输出：
- Release APK：`app/build/outputs/apk/release/app-release.apk`
- Debug APK：`app/build/outputs/apk/debug/app-debug.apk`

### GitHub Actions 自动发布

- 推送 `main` 分支：自动运行单元测试、编译 APKs 并上传 Workflow Artifacts（保留 30 天）
- 推送 `v*` 标签（如 `git tag -a v1.0.1 -m "release" && git push origin v1.0.1`）：自动构建并发布到 **Releases** 首页，同时标记为 `Latest`
- 如需使用自己的正式签名证书，可在仓库 **Settings → Secrets and variables → Actions** 中添加以下 Secrets：
  - `KEYSTORE_BASE64`：keystore 文件的 Base64 编码内容
  - `KEYSTORE_PASSWORD`：keystore 密码
  - `KEY_ALIAS`：密钥别名
  - `KEY_PASSWORD`：密钥密码

---

## 📂 目录结构

```text
SereneHome/
├── .github/workflows/android-release.yml   # 自动测试、构建 APK 与发布 Release
├── docs/banner.svg                         # README 封面 SVG
└── app/src/
    ├── main/java/com/anxinkong/launcher/
    │   ├── data/                           # Room 实体/DAO、安全与加密存储、仓库
    │   ├── domain/                         # 时段评估器、提示词解析器、计算器引擎、启动仲裁
    │   ├── service/                        # 无障碍应用守护、息屏重锁广播接收器
    │   ├── wallpaper/                      # 本地 6 风格壁纸生成器、云端 AI 客户端、定时任务
    │   └── ui/                             # Jetpack Compose 页面与 Material You 主题
    └── test/java/com/anxinkong/launcher/   # 核心领域层单元测试（14 用例全通过）
```

---

## 📄 开源协议

本项目基于 [MIT License](LICENSE) 开源。
