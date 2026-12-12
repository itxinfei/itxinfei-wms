# 心飞 WMS 品牌资产

这套资产只服务一个目标：让「心飞 WMS」在浏览器标签、PDA 桌面、README 头图、Gitee 仓库封面和商务物料上，看起来是同一个系统，而不是几个项目拼出来的。

## 图形含义

图形标是 **心形 + 向上箭头**。

- 心形：取「心飞」的心，也代表服务意识——仓储系统最终服务的是货主、司机、收货人和拣货员。
- 向上箭头：取「飞」的方向，也代表履约链路向上走——收货、上架、拣货、交接，每一步都往「出库」推进。
- 箭头是透明镂空，不是叠一个白色箭头。这样反白版、深底版、单色版都不需要另做一套图形，缩小到 16px 也不会糊成一块。

主色 `#2563eb`，深色 `#0f172a`，浅底 `#f6f7f9`，辅助浅蓝 `#eff4ff`，次级文字 `#6b7280`，边框 `#e5e7eb`。这组色和管理端 `DESIGN.md`、登录页深色侧栏一致。

## 目录

```text
docs/brand/
├── source/                  SVG 源文件，改稿从这里改
├── png/                     横标、竖标、图形标、应用图标的多尺寸 PNG
├── icons/                   站点图标（favicon / Apple Touch / Android / Windows）
├── social/                  社交分享图
├── readme-banner.html       README 头图源文件，1600×600
├── brand-board.html         品牌板源文件，1600×1200
├── social-preview.html      社交分享图源文件，1200×630
└── README.md                本文件
```

## 资产清单

### 主标与组合

| 文件 | 尺寸 | 用途 |
| --- | --- | --- |
| `source/itxinfei-wms-logo-horizontal.svg` | 480×160（3:1） | 浅底横版主标，官网、后台顶栏、文档页眉 |
| `source/itxinfei-wms-logo-horizontal-dark.svg` | 480×160 | 深底反白横标，登录页深色侧栏、深色 Banner |
| `source/itxinfei-wms-logo-horizontal-mono.svg` | 480×160 | 单色黑横标，单色印刷、传真、合同页眉 |
| `source/itxinfei-wms-logo-horizontal-white.svg` | 480×160 | 纯白横标，深色照片或复杂底图 |
| `source/itxinfei-wms-logo-stacked.svg` | 480×600（4:5） | 竖版组合，窄幅海报、包装侧面、登录页 |
| `source/itxinfei-wms-logo-stacked-dark.svg` | 480×600 | 深底竖版 |

`png/` 下每个组合都有 1440、960、480、240 等常用宽度，竖版有 960、480、240。另外 `png/` 还放了 2 张展示图（README Banner 和品牌板），不要和尺寸图混用。不要拿 480 的图去放大到 1440，直接选对应尺寸。

### 图形标

`source/itxinfei-wms-mark.svg`、`itxinfei-wms-mark-white.svg`、`itxinfei-wms-mark-black.svg` 分别是蓝、白、黑三个版本。`png/` 下有 1024、512、256、128、64、48、32、16 八档。图形标是正方形，四周留白已经按 1/4 图形高度预留，放进按钮或头像框时不要再额外裁边。

### 应用图标

`source/itxinfei-wms-app-icon.svg` 是标准应用图标，1024×1024，圆角 220；`itxinfei-wms-app-icon-maskable.svg` 是满版蒙版版，给 Android 自适应图标用。`png/` 下有 1024 到 16 共 23 档，标准版和蒙版版各一套。

`icons/` 里是 28 个已经按平台命名的站点图标文件（27 个 PNG + `favicon.ico`）：

- favicon：16、32、48，另有 `favicon.ico` 多尺寸合并版
- Apple Touch：57、60、72、76、114、120、144、152、167、180
- Android：36、48、72、96、144、192、512
- Android maskable：192、512
- Windows：144、150、310×310、310×150

### 展示图

| 文件 | 尺寸 | 用途 |
| --- | --- | --- |
| `png/readme-banner-1600x600.png` | 1600×600 | README 头图、Gitee 仓库横幅 |
| `png/brand-board-1600x1200.png` | 1600×1200 | 品牌规范总览，给设计、外包、商务看 |
| `social/social-preview-1200x630.png` | 1200×630 | GitHub / Gitee / 飞书 / 微信分享卡片 |

## 使用规则

- **最小尺寸**：横标最小 240px 宽；图形标最小 24px；应用图标最小 16px。再小就只保留图形标，不要带中文。
- **安全边距**：图形标四周至少留 1/4 图形高度；横标四周至少留一个「心」字的高度。不要把 Logo 贴到卡片边缘。
- **不要改形**：不拉伸、不旋转、不加描边、不加投影、不给心形加高光。透明箭头不能填成白色，否则反白版会变成一个实心心形。
- **不要换色**：蓝色只从 `#2563eb` 取；深色底用反白版，不要用蓝色版直接压深底。
- **不要混用旧标**：仓库里如果还有黄色蜜蜂或「元蜂 WMS」的图，属于历史素材，不要和新品牌混在同一页。
- **背景选择**：浅底用蓝色横标，深底用反白横标，单色印刷用黑色横标。复杂照片底用纯白横标，并保证对比度。

## 已接入的位置

- `wms-admin-vue/index.html`：favicon、Apple Touch、manifest、主题色、分享卡片。
- `wms-admin-vue/public/manifest.json`：PWA 名称、图标、主题色。
- `wms-admin-vue/public/img/icons/`：整套站点图标。
- `wms-admin-vue/public/img/brand/`：SVG 源文件和分享图，供后台页面直接引用。
- `wms-admin-vue/src/layout/index.vue`：侧栏 Logo 已换成应用图标。
- `wms-admin-vue/src/module-base/pages/login/index.vue`：登录页品牌标已换成应用图标。
- `wms-pda/src/static/itxinfei-wms-app-icon.png`：PDA 登录页品牌标。

## 改稿方式

图形和文字都在 `source/*.svg` 里，直接改 SVG 最稳。不要用位图软件把 PNG 放大后再改，透明箭头和圆角都会坏。

`readme-banner.html`、`brand-board.html`、`social-preview.html` 是展示图的排版源文件，画布尺寸写死在文件里。改完文案后用任意 Chromium 无头浏览器按对应视口截图导出：Banner `1600×600`，品牌板 `1600×1200`，分享图 `1200×630`。

如果只是换文案，改 HTML 后重新导出；如果换图形，先改 `source/`，再按上面的尺寸表重新导出 PNG 和 `icons/`。
