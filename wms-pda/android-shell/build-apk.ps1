param(
    [string]$SdkRoot = 'D:\Android\Sdk',
    [string]$JdkHome = 'D:\Program Files\Java\jdk-17.0.19',
    [string]$VersionName = '1.0.0'
)

$ErrorActionPreference = 'Stop'
$shell = Split-Path -Parent $MyInvocation.MyCommand.Path
$pda = Split-Path -Parent $shell
$work = Join-Path $shell 'build'
$stage = Join-Path $work 'stage'
$classes = Join-Path $work 'classes'
$dex = Join-Path $work 'dex'
$unsigned = Join-Path $work 'unsigned.apk'
$compiledRes = Join-Path $work 'resources.zip'
$aligned = Join-Path $work 'aligned.apk'
$signed = Join-Path $pda "dist\wms-pda-$VersionName-shell.apk"
$keystore = Join-Path $shell '.debug.keystore'

$buildTools = Join-Path $SdkRoot 'build-tools\35.0.0'
$androidJar = Join-Path $SdkRoot 'platforms\android-35\android.jar'
$h5 = Join-Path $pda 'dist\build\h5'
foreach ($p in @($buildTools, $androidJar, $h5, $JdkHome)) {
    if (-not (Test-Path $p)) {
        throw "缺少构建依赖：$p"
    }
}

$env:JAVA_HOME = $JdkHome
$env:Path = "$JdkHome\bin;$buildTools;$env:Path"

Remove-Item $work -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path $stage, $classes, $dex | Out-Null

# 1. 资源：scanner.js + H5 构建产物
New-Item -ItemType Directory -Force -Path (Join-Path $stage 'assets\www') | Out-Null
Copy-Item (Join-Path $shell 'assets\scanner.js') (Join-Path $stage 'assets\scanner.js') -Force
Copy-Item (Join-Path $h5 '*') (Join-Path $stage 'assets\www') -Recurse -Force

Push-Location $stage
try {
    # 2. 资源编译 + 链接，生成不含 assets/dex 的基础 APK
    & (Join-Path $buildTools 'aapt2.exe') compile --dir (Join-Path $shell 'res') -o $compiledRes
    if ($LASTEXITCODE -ne 0) { throw "aapt2 compile 失败" }
    & (Join-Path $buildTools 'aapt2.exe') link `
        -o $unsigned `
        -I $androidJar `
        --manifest (Join-Path $shell 'AndroidManifest.xml') `
        -R $compiledRes `
        --auto-add-overlay
    if ($LASTEXITCODE -ne 0) { throw "aapt2 link 失败" }

    # 3. 编译 Java
    $sources = Get-ChildItem (Join-Path $shell 'src') -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
    & (Join-Path $JdkHome 'bin\javac.exe') `
        -encoding UTF-8 `
        -source 8 -target 8 `
        -classpath $androidJar `
        -d $classes `
        $sources
    if ($LASTEXITCODE -ne 0) { throw "javac 失败" }

    # 4. dex
    & (Join-Path $buildTools 'd8.bat') `
        --release `
        --min-api 29 `
        --lib $androidJar `
        --output $dex `
        (Get-ChildItem $classes -Recurse -Filter '*.class' | ForEach-Object { $_.FullName })
    if ($LASTEXITCODE -ne 0) { throw "d8 失败" }

    # 5. assets + dex 入包；显式使用 / 作为 zip 内路径，避免 Windows 下 aapt2 写入反斜杠
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::Open($unsigned, 'Update')
    try {
        function Add-ZipEntry($archive, $source, $entryName) {
            $entry = $archive.CreateEntry($entryName, [System.IO.Compression.CompressionLevel]::Optimal)
            $input = [System.IO.File]::OpenRead($source)
            try {
                $output = $entry.Open()
                try { $input.CopyTo($output) } finally { $output.Dispose() }
            } finally { $input.Dispose() }
        }
        Add-ZipEntry $zip (Join-Path $shell 'assets\scanner.js') 'assets/scanner.js'
        $wwwRoot = Join-Path $stage 'assets\www'
        Get-ChildItem $wwwRoot -Recurse -File | ForEach-Object {
            $relative = $_.FullName.Substring($wwwRoot.Length).TrimStart('\').Replace('\', '/')
            Add-ZipEntry $zip $_.FullName ("assets/www/$relative")
        }
        Add-ZipEntry $zip (Join-Path $dex 'classes.dex') 'classes.dex'
    } finally {
        $zip.Dispose()
    }

    # 6. 对齐
    & (Join-Path $buildTools 'zipalign.exe') -f 4 $unsigned $aligned
    if ($LASTEXITCODE -ne 0) { throw "zipalign 失败" }

    # 7. 签名（调试证书，仅用于交付安装验证）
    if (-not (Test-Path $keystore)) {
        & (Join-Path $JdkHome 'bin\keytool.exe') -genkeypair `
            -keystore $keystore `
            -storetype PKCS12 `
            -storepass 'itxinfei_wms_2026' `
            -keypass 'itxinfei_wms_2026' `
            -alias 'wms-pda' `
            -keyalg RSA `
            -keysize 2048 `
            -validity 10000 `
            -dname 'CN=itxinfei-wms, OU=PDA, O=itxinfei, L=Wuhan, ST=Hubei, C=CN' `
            -noprompt
        if ($LASTEXITCODE -ne 0) { throw "keytool 生成证书失败" }
    }

    New-Item -ItemType Directory -Force -Path (Split-Path $signed) | Out-Null
    & (Join-Path $buildTools 'apksigner.bat') sign `
        --ks $keystore `
        --ks-pass 'pass:itxinfei_wms_2026' `
        --key-pass 'pass:itxinfei_wms_2026' `
        --ks-key-alias 'wms-pda' `
        --out $signed `
        $aligned
    if ($LASTEXITCODE -ne 0) { throw "apksigner 签名失败" }

    & (Join-Path $buildTools 'apksigner.bat') verify --verbose $signed
    if ($LASTEXITCODE -ne 0) { throw "apksigner 校验失败" }

    $size = (Get-Item $signed).Length
    Write-Host "APK: $signed"
    Write-Host ("Size: {0:N1} MB" -f ($size / 1MB))
} finally {
    Pop-Location
}
