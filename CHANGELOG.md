f5d4a86|2026-12-12|refactor(wms): Java 包根 com.itxinfei.xfwms -> com.itxinfei.wms- `f5d4a86` 2026-12-12 refactor(wms): Java 包根 com.itxinfei.xfwms -> com.itxinfei.wms

## v1.0.1（2026-12-25）

### 修复

- fix: 清理运行态旧代号 xfwms（token 键/压测库名/演示产物/签名主体）

### 文档与维护

- docs: 官网与演示链接切换到 Cloudflare Pages
- chore: 补齐开源协作基建（CODEOWNERS / dependabot / 行为准则）
- docs(readme): 开头点明克隆后跑不起来是正常的，避免重复提问
- build: 加 .mvn/jvm.config 抑制 lombok 在 JDK25 的 Unsafe 弃用告警
- style: 字体栈统一 Noto Sans SC 优先，清理商业字体声明
- style: 全站字体改用免费可商用的思源黑体（Noto Sans SC），清除商业字体声明
- refactor: 清理旧代号，演示存储键/PDA 本地库名与 appid 统一现名
- docs: 清理旧代号，PDA 文档本机路径统一现名目录
- chore: 同步 lockfile（依赖去 ^/~ 钉版后）
- chore: 前端依赖去 ^/~，钉精确版本
- docs: 清理旧代号，前端栈说明与 headers 统一现名
- chore(security): SCA 依赖版本对齐（httpcore5 5.4.3 / httpclient5 5.6.3 / commons-compress 1.28.0 / poi 6.0.0 / minio 8.6.0 / guava 33.7.2-jre / commons-io 2.22.0 / commons-beanutils 1.11.0 / commons-collections 3.2.2 / httpclient 4.5.14）+ 明文凭据改环境变量注入

