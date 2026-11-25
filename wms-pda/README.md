# 心飞 WMS PDA（uni-app）

手持作业端，一套代码出 Android App 与 H5。收货、上架、拣货、交接、盘点、离线队列都在这个工程里。

## 技术栈

- uni-app + Vue 3 + TypeScript + Vite
- `@dcloudio/uni-app-plus` 提供 App 平台编译能力
- 页面：登录/设备绑定、待办任务、作业详情、设置
- 请求统一走 `src/utils/request.ts`，离线队列在 `src/utils/queue.ts`

## 本地运行

```powershell
cd D:\MyCode\xfwms\wms-pda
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

## Android APK 打包前置条件

当前仓库只保证到 App 资源包。要出可安装 APK，现场机器需要补齐：

1. **HBuilderX**（标准版即可），用于生成证书、云打包或导入离线 SDK。
2. **Android SDK**：设置 `ANDROID_HOME`，至少安装 `platform-tools`、`platforms;android-35`、`build-tools;35.0.0`。
3. **DCloud Appid**：`src/manifest.json` 里的 `__UNI__XFWMS` 是占位值，必须在 DCloud 开发者中心申请正式 Appid 后替换。
4. **签名证书**：正式包用自有 keystore；调试包可用 HBuilderX 生成的公共测试证书。

### 云打包（推荐，最少依赖）

1. HBuilderX 打开 `D:\MyCode\xfwms\wms-pda`。
2. 登录 DCloud 账号，确认 `manifest.json` 的 Appid 已替换为正式值。
3. 「发行 → 原生 App-云打包」，选 Android、自有证书或公共测试证书，勾选 arm64-v8a。
4. 打包完成后下载 APK，安装到手持机。

### 本地离线打包

1. 在 DCloud 插件市场下载与 HBuilderX 版本匹配的 **Android 离线 SDK**。
2. 把 `dist/build/app` 覆盖到离线 SDK 工程的 `assets/apps/<appid>/www`。
3. 用 Android Studio 打开离线 SDK 工程，配置 `local.properties` 的 `sdk.dir`。
4. 生成签名 APK，`adb install -r app-release.apk`。

## 服务地址

- H5 默认 `http://localhost:8773`
- App 默认 `http://192.168.20.88:8773`（手持机不能访问 loopback）
- 登录页可手工改服务器地址，保存在本机 `pda.server`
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
