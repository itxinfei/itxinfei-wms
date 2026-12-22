# 心飞 WMS PDA（uni-app）

手持作业端，一套代码出 Android App 与 H5。收货、上架、拣货、交接、盘点、离线队列都在这个工程里。

## 技术栈

- uni-app + Vue 3 + TypeScript + Vite
- `@dcloudio/uni-app-plus` 提供 App 平台编译能力
- 页面：登录/设备绑定、待办任务、作业详情、设置
- 请求统一走 `src/utils/request.ts`，离线队列在 `src/utils/queue.ts`

## 本地运行

```powershell
cd D:\MyCode\itxinfei-wms\wms-pda
npm install
npm run dev:h5
```

H5 地址 `http://localhost:5180`。不要用 `127.0.0.1:5180`，本机该端口可能被其他服务占用。

App 平台调试需要 HBuilderX：导入本目录，选择「运行 → 运行到手机或模拟器 → Android」。

## 构建

```powershell
npm run typecheck    # Vue/TS 类型检查
npm run build:h5     # 输出 dist/build/h5
npm run build:app    # 输出 dist/build/app
```

`build:app` 产出的是 App 资源包，不是 APK。HBuilderX 可直接导入 `dist/build/app` 运行；打 APK 还要走下面的原生打包链。

## Android APK 打包

仓库提供两条路径：HBuilderX 云打包（需 DCloud 账号与正式 Appid）和自带的 WebView 壳本地构建（无需登录，可直接出签名 APK）。

### 方案一：HBuilderX 云打包

1. HBuilderX 打开 `D:\MyCode\itxinfei-wms\wms-pda`。
2. 登录 DCloud 账号，把 `src/manifest.json` 的 `appid` 从占位 `__UNI__ITXINFEIWMS` 换成正式 Appid。
3. 「发行 → 原生 App-云打包」，选 Android、自有证书或公共测试证书，勾选 arm64-v8a。
4. 也可用 CLI：

```powershell
D:\devops\HBuilderX\cli.exe pack --project D:\MyCode\itxinfei-wms\wms-pda --platform android `
  --android.packagename com.itxinfei.wms --android.androidpacktype 1 --safemode false
```

CLI 已能识别项目；当前环境实测返回 `user not login`，登录态和正式 Appid 需要现场补。

### 方案二：WebView 壳本地构建（已实测出包）

`android-shell` 把 H5 产物打进 APK，用本地 HTTP 服务加载，并在 WebView 里补 `uni.scanCode`。不依赖 DCloud 登录，适合内网调试和应急交付。

```powershell
cd D:\MyCode\itxinfei-wms\wms-pda
npm run build:h5
pwsh -NoProfile -File android-shell\build-apk.ps1
```

- 依赖：JDK 17（`D:\Program Files\Java\jdk-17.0.19`）、Android SDK（`D:\Android\Sdk`，含 `platforms;android-35`、`build-tools;35.0.0`）。
- 产物：`dist\wms-pda-1.0.0-shell.apk`，包名 `com.itxinfei.wms.pda`，minSdk 29 / targetSdk 35。
- 调试签名：`android-shell\.debug.keystore`（密码 `itxinfei_wms_2026`，别名 `wms-pda`），仅用于调试，不提交仓库。
- 已在本地 AVD 安装并验证：登录页渲染、账号登录进入待办、登录页扫码入口手输条码回填。摄像头自动识别受模拟器限制，真机需再验。
- WebView 壳的 H5 资源通过 `127.0.0.1` 本地服务加载；业务请求默认走 `http://192.168.20.88:8773`，现场可在登录页改地址。

### 本地离线打包（原生 uni-app 包）

1. 在 DCloud 插件市场下载与 HBuilderX 版本匹配的 **Android 离线 SDK**。
2. 把 `dist/build/app` 覆盖到离线 SDK 工程的 `assets/apps/<appid>/www`。
3. 用 Android Studio 打开离线 SDK 工程，配置 `local.properties` 的 `sdk.dir`。
4. 生成签名 APK，`adb install -r app-release.apk`。

## 服务地址

- H5 与壳 APK 默认 `http://192.168.20.88:8773`（手持机不能访问 loopback）
- 登录页可手工改服务器地址，保存在本机 `pda.server`
- 模拟器联调可把默认地址改成 `http://10.0.2.2:8773`（指向宿主机），或 `adb reverse tcp:8773 tcp:8773` 后用 `127.0.0.1`
- 登录必须带 `loginType=pda` 和 `deviceCode`，设备需先在 WMS 设备台账登记

## 目录

```
src/
  pages/login      登录、设备绑定、离线进入
  pages/tasks      待办聚合列表、扫码找任务、离线缓存
  pages/task       收货/上架/拣货/交接/盘点作业与统一提交
  pages/settings   服务器地址、待上传队列、缓存清理、退出
  utils/request.ts 请求封装、token、clientSeq
  utils/queue.ts   离线队列、串行重传、冲突标记
```

## 验收前还要做的事

- 真机跑完收货→上架、拣货→交接、盘点、查询四条流程，每类 20 单
- 飞行模式 30 分钟，恢复网络后队列顺序不乱、零重复入账
- 两人抢同一任务，后提交者收到冲突提示，库存只扣一次
- EAN13/CODE128 各扫 100 次，统计成功率和误识别
- 300ms 延迟 + 5% 丢包弱网下提交成功率 ≥95%
- 未授权设备、停用租户、过期 token 三种错误都能拦住并给出明确提示
