# 作者：心飞为你飞
# 主页：https://gitee.com/itxinfei
# 仓库：https://gitee.com/itxinfei/itxinfei-wms
# 描述：把 docs 目录发布到 Cloudflare Pages（站点根与 /itxinfei-wms/ 子路径各放一份，两条地址都可用）。
#
# 用法：pwsh scripts/deploy-pages.ps1 [-ProjectName itxinfei-wms] [-SkipDeploy]

param(
  [string]$ProjectName = 'itxinfei-wms',
  [switch]$SkipDeploy
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$docs = Join-Path $repo 'docs'
$stage = Join-Path $env:TEMP "pages-stage-$ProjectName"

if (-not (Test-Path $docs)) { throw "找不到 docs 目录：$docs" }

if (Test-Path $stage) { Remove-Item $stage -Recurse -Force }
New-Item -ItemType Directory -Path $stage | Out-Null

robocopy $docs $stage /E /NFL /NDL /NJH /NJS /NP | Out-Null
if ($LASTEXITCODE -ge 8) { throw "复制到暂存目录失败，robocopy 退出码 $LASTEXITCODE" }

# 子路径副本：沿用线上既有的 /itxinfei-wms/ 结构
$sub = Join-Path $stage 'itxinfei-wms'
robocopy $docs $sub /E /NFL /NDL /NJH /NJS /NP | Out-Null
if ($LASTEXITCODE -ge 8) { throw "复制子路径失败，robocopy 退出码 $LASTEXITCODE" }

$files = (Get-ChildItem $stage -Recurse -File).Count
$mb = [Math]::Round((Get-ChildItem $stage -Recurse -File | Measure-Object Length -Sum).Sum / 1MB, 2)
Write-Output "暂存完成：$files 个文件，$mb MB，目录 $stage"

if ($SkipDeploy) { Write-Output '已跳过上传（-SkipDeploy）'; exit 0 }

wrangler pages deploy $stage --project-name $ProjectName --branch master --commit-dirty=true
if ($LASTEXITCODE -ne 0) { throw "wrangler 上传失败，退出码 $LASTEXITCODE" }
Write-Output "已发布：https://$ProjectName.pages.dev/itxinfei-wms/"
