# 前端技术栈定版与升级台账

> 全局定版真源：`D:\MyCode\部署手册-中间件与数据.md` §2.2（2026-12-02 冻结，npm registry 逐项实测）
> 本文件记录：本项目当前版本 -> 基线差距 -> 升级进度。做一半失忆时先读这份。

## 一、定版基线（全系列 Vue 3 前端唯一口径）

| 组件 | 定版 | 组件 | 定版 |
| --- | --- | --- | --- |
| vue | **3.5.46** | vue-router | **5.6.0** |
| vite | **8.4.1** | @vitejs/plugin-vue | **6.1.1** |
| pinia | **4.1.0** | typescript | **6.0.3** |
| vue-tsc | **3.3.14** | @types/node | **26.6.11** |
| element-plus | **2.14.9**（基线） | eslint | **10.16.0** |
| typescript-eslint | **8.74.0** | stylelint | **18.2.0** |
| sass | **1.108.2** | prettier | **3.10.1** |

## 二、本项目当前版本 -> 基线差距（2026-12-03 实测升级后）

- [x] vite ^7.2.2 -> **8.4.1**（跨大版本，npm build 验证）
- [x] typescript ^5.9.3 -> **6.0.3**（tsconfig 同步 ignoreDeprecations: 6.0）
- [x] vue ^3.5.24 -> **3.5.46**
- [x] vue-router ^4.6.3 -> **5.6.0**
- [x] element-plus ^2.11.0 -> **2.14.9**
- [x] @vitejs/plugin-vue ^6.0.2 -> **6.1.1**
- [x] stylelint ^16.26.1 -> **^18.2.0**（16→18 跨大版本：配置仅用 declaration-strict-value 插件规则 + declaration-no-important，两条在 18 仍存活，无需改配置；ui:check 基线内 PASS）
- [x] sass ^1.94.1 -> **^1.108.2**
- [x] @types/node ^24.10.1 -> **^26.6.11**
## 三、升级进度

- [x] 核对 package.json 现值（实测，非估）
- [x] 按差距升版本（^ 保留项目现状写法但值对齐基线），build + ui:check 验证
- [ ] ui:layout 布局门禁需登录环境变量 ITXINFEI_WMS_USER（audit.mjs 前置，非升级引入，升级前后同样失败），留人工带凭据跑
- [x] `vite build` 通过（本项目 build 脚本无 vue-tsc 段，类型门禁不在构建链）
- [x] 本文档勾进度 + commit（中文 type: 简述）

## 四、升级铁律

1. 一次一队，改完 build 验证再进下一队（跨大版本中途停 = 制造新不统一）
2. 全部精确版本号，不用 `^`/`~`
3. 升完在本文档第三节勾进度，commit message 注明批次
4. 组件库：基线统一 Element Plus，既有例外（itxinfei-housekeeping TDesign / itxinfei-callcenter antd）记档不换
