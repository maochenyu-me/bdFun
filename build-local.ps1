# bdFun 本地构建脚本（二改新增）：只构建 arm64-v8a，可选 debug / release。
# 用法：.\build-local.ps1 -Target debug  或  .\build-local.ps1 -Target release [-Version 0.0.1]
param(
    [ValidateSet('debug', 'release')]
    [string]$Target,
    [string]$Version
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root
# .local 若是 junction（Windows 260 字符长路径规避），组件路径用实际短路径并传给 Gradle。
$localItem = Get-Item (Join-Path $root '.local') -ErrorAction SilentlyContinue
$localRoot = if ($localItem -and $localItem.LinkType -eq 'Junction') { @($localItem.Target)[0] } else { Join-Path $root '.local' }

if (-not $Target) {
    Write-Host ''
    Write-Host '请选择构建类型：'
    Write-Host '  1) debug   - 包名后缀 .debug'
    Write-Host '  2) release - 包名后缀 .release（签名 kemiaomoretti）'
    Write-Host ''
    $choice = Read-Host '请输入 1 或 2'
    if ($choice -eq '1') { $Target = 'debug' }
    elseif ($choice -eq '2') { $Target = 'release' }
    else { Write-Host '无效的选择' -ForegroundColor Red; exit 1 }
}

# 需要 JDK 21 与 Android SDK
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    Write-Host '请先设置 JAVA_HOME 指向 JDK 21' -ForegroundColor Red
    exit 1
}
$hasLocalProps = Test-Path (Join-Path $root 'local.properties')
if (-not $env:ANDROID_HOME -and -not $hasLocalProps) {
    Write-Host '请设置 ANDROID_HOME 或在仓库根目录提供 local.properties' -ForegroundColor Red
    exit 1
}

# 准备固定 UI 组件源码（缺失时需要联网）
$revision = (Get-Content (Join-Path $root 'gradle\adaptive-teakui\revision') -Raw).Trim()
$adaptive = Join-Path $localRoot "AdaptiveTeakUI-$revision"
if (-not (Test-Path (Join-Path $adaptive 'settings.gradle.kts'))) {
    Write-Host '准备 AdaptiveTeakUI 固定源码...'
    python tools/setup-adaptive-teakui.py
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
$miuix = Join-Path $adaptive '.local\miuix-bc1024d78a154f5167efff262ae5ed66264c481e'
if (-not (Test-Path (Join-Path $miuix 'settings.gradle.kts'))) {
    Write-Host '准备 Miuix 固定快照...'
    python tools/setup-miuix.py
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

# 正式包签名：读取仓库根目录 keystore.properties（不进仓库）或环境变量
$propsPath = Join-Path $root 'keystore.properties'
if ($Target -eq 'release') {
    if (-not (Test-Path $propsPath) -and -not $env:ANDROID_KEYSTORE_PATH) {
        Write-Host '缺少 keystore.properties（或环境变量 ANDROID_KEYSTORE_PATH），无法给正式包签名' -ForegroundColor Red
        exit 1
    }
    if (Test-Path $propsPath) {
        $props = @{}
        Get-Content $propsPath | ForEach-Object {
            if ($_ -match '^\s*([^#=]+?)\s*=\s*(.*)$') { $props[$Matches[1]] = $Matches[2] }
        }
        $store = $props['storeFile']
        if ($store -and -not [System.IO.Path]::IsPathRooted($store)) {
            $store = Join-Path $root $store
        }
        if ($store -and -not (Test-Path $store)) {
            Write-Host "签名文件不存在：$store" -ForegroundColor Red
            exit 1
        }
    }
}

$task = if ($Target -eq 'debug') { ':app:assembleDebug' } else { ':app:assembleRelease' }
$gradleArgs = @($task)
if ($Target -eq 'release' -and $Version) { $gradleArgs += "-PreleaseVersion=$Version" }

Write-Host "开始构建 $Target ..."
$env:ADAPTIVE_TEAKUI_SOURCE = $adaptive
$env:MIUIX_SOURCE = $miuix
& (Join-Path $root 'gradlew.bat') @gradleArgs
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

# 整理 APK 到 .local\artifacts\local
$apkDir = Join-Path $root "app\build\outputs\apk\$Target"
$metaPath = Join-Path $apkDir 'output-metadata.json'
if (-not (Test-Path $metaPath)) {
    Write-Host "未找到构建元数据：$metaPath" -ForegroundColor Red
    exit 1
}
$meta = Get-Content $metaPath -Raw -Encoding UTF8 | ConvertFrom-Json
$element = $meta.elements[0]
$apkPath = Join-Path $apkDir $element.outputFile
if (-not (Test-Path $apkPath)) {
    Write-Host "未找到 APK：$apkPath" -ForegroundColor Red
    exit 1
}
$outDir = Join-Path $root '.local\artifacts\local'
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
$outputApk = Join-Path $outDir ("bdFun-{0}-{1}-arm64-v8a.apk" -f $element.versionName, $Target)
Copy-Item $apkPath $outputApk -Force

Write-Host ''
Write-Host "构建完成：$outputApk"
Write-Host ("包名：{0}  版本：{1} (versionCode {2})" -f $meta.applicationId, $element.versionName, $element.versionCode)
