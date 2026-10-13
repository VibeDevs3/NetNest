# NetNest - Fast Deploy to Connected Pixel 9
$ErrorActionPreference = "Stop"

$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) {
    $adb = "adb"
}

Write-Host "--> Checking connected devices..." -ForegroundColor Cyan
& $adb devices

Write-Host "--> Building debug APK..." -ForegroundColor Cyan
Push-Location android
.\gradlew.bat assembleDebug
Pop-Location

$apk = "android\app\build\outputs\apk\debug\app-debug.apk"
if (-not (Test-Path $apk)) {
    Write-Error "APK not found at $apk"
}

Write-Host "--> Installing APK to device..." -ForegroundColor Cyan
& $adb install -r $apk

Write-Host "--> Launching NetNest..." -ForegroundColor Cyan
& $adb shell am start -S -n com.vibedevs3.netnest/.MainActivity

Write-Host "--> Done! App running on device." -ForegroundColor Green
