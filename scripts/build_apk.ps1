param(
    [ValidateSet("debug", "release")]
    [string]$Variant = "debug"
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot

if (-not $env:ANDROID_HOME -and $env:LOCALAPPDATA) {
    $defaultSdk = Join-Path $env:LOCALAPPDATA "Android\Sdk"
    if (Test-Path $defaultSdk) {
        $env:ANDROID_HOME = $defaultSdk
    }
}

$GradleWrapper = Join-Path $ProjectRoot "gradlew.bat"
$GradleCmd = if (Test-Path $GradleWrapper) { $GradleWrapper } else { "gradle" }

Push-Location $ProjectRoot
try {
    $Task = if ($Variant -eq "release") { "assembleRelease" } else { "assembleDebug" }
    & $GradleCmd testDebugUnitTest $Task --no-daemon
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
    Write-Host "Build succeeded. APK directory: $ProjectRoot\app\build\outputs\apk\$Variant" -ForegroundColor Green
} finally {
    Pop-Location
}
