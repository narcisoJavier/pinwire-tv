# Applies the Pinwire (Glass Dock x Kinetic Slash) launcher, keeps official YouTube + Google login intact,
# removes SmartTube if present, disables 40 safe bloat/ad/telemetry packages (reversible via restore-tv.ps1),
# enables AdGuard Private DNS, and tunes animation scales on TCL Android/Google TV (BeyondTV4).
param(
    [Parameter(Mandatory = $true)]
    [string]$TvIp,
    [int]$Port = 5555
)

$ErrorActionPreference = 'Continue'

function Find-Adb {
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $candidates = @(
        "$env:LOCALAPPDATA\Microsoft\WinGet\Links\adb.exe",
        "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe",
        "C:\platform-tools\adb.exe"
    )
    foreach ($p in $candidates) {
        if ($p -and (Test-Path $p)) { return $p }
    }
    $pkg = Get-ChildItem -Path "$env:LOCALAPPDATA\Microsoft\WinGet\Packages\Google.PlatformTools*" -Filter adb.exe -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($pkg) { return $pkg.FullName }
    throw "adb.exe not found. Install Android Platform-Tools via: winget install --id Google.PlatformTools --exact"
}

$adb = Find-Adb
$t = "${TvIp}:${Port}"
$apk = Join-Path $PSScriptRoot "pinwire-launcher\PinwireLauncher.apk"

if (-not (Test-Path $apk)) {
    Write-Error "PinwireLauncher.apk not found at $apk. Build it first with .\pinwire-launcher\build.ps1 or download it from Releases."
    exit 1
}

& $adb connect $t
if ($LASTEXITCODE -ne 0) {
    Write-Error "Could not connect to $t"
    exit 1
}

Write-Host "=== BEFORE MEMORY ==="
& $adb -s $t shell "head -n 3 /proc/meminfo"

Write-Host "=== KEEPING OFFICIAL YOUTUBE & GOOGLE LOGIN ENABLED ==="
foreach ($keep in @(
    "com.google.android.youtube.tv",
    "com.android.vending",
    "com.google.android.partnersetup"
)) {
    & $adb -s $t shell "pm enable $keep"
}

Write-Host "=== REMOVING SMARTTUBE (IF INSTALLED) ==="
$hasSmartTube = & $adb -s $t shell "pm list packages org.smarttube.stable"
if ($hasSmartTube -match "org\.smarttube\.stable") {
    & $adb -s $t uninstall org.smarttube.stable
} else {
    Write-Host "SmartTube not installed."
}

Write-Host "=== INSTALLING PINWIRE (GLASS DOCK x KINETIC SLASH) ==="
& $adb -s $t install -r $apk
if ($LASTEXITCODE -ne 0) {
    Write-Error "Failed to install PinwireLauncher.apk"
    exit 1
}

Write-Host "=== SETTING GBOARD IME & DEFAULT HOME ==="
& $adb -s $t shell "ime enable com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME"
& $adb -s $t shell "ime set com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME"
& $adb -s $t shell "cmd package set-home-activity com.tclclean.pinwire/.MainActivity"

# 40 reversible bloat / ad / telemetry / unused packages.
# Keeps Netflix, official YouTube, TV Bro/Brave, M3UAndroid (Live TV), Play Store, GMS, GSF, PartnerSetup,
# AuthBridge, HDMI/TV Inputs, TCL Settings, Android TV Settings, Bluetooth remote, Gboard, and WebView.
$packages = @(
    "com.google.android.apps.tv.launcherx",
    "com.google.android.tungsten.setupwraith",
    "android.autoinstalls.config.google.gtvpai",
    "com.google.android.feedback",
    "com.google.android.onetimeinitializer",
    "com.google.android.apps.nbu.smartconnect.tv",
    "com.google.android.apps.tv.dreamx",
    "com.android.dreams.basic",
    "com.google.android.marvin.talkback",
    "com.google.android.tts",
    "com.google.android.syncadapters.calendar",
    "com.android.providers.calendar",
    "com.android.printspooler",
    "com.android.messaging",
    "com.android.camera2",
    "com.amazon.amazonvideo.livingroom",
    "com.tcl.waterfall.overseas",
    "com.tcl.channelplus",
    "com.tcl.overseasappshow",
    "com.tcl.bi",
    "com.tcl.logkit",
    "com.tcl.esticker",
    "com.tcl.partnercustomizer",
    "com.tcl.useragreement",
    "com.tcl.browser",
    "org.chromium.webview_shell",
    "com.tcl.guard",
    "com.tcl.MultiScreenInteraction_TV",
    "com.tcl.miracast",
    "com.tcl.tv.tclhome_passive",
    "com.tcl.ui_mediaCenter",
    "com.tcl.suspension",
    "com.tcl.dashboard",
    "com.tcl.ocean.instructions",
    "com.tcl.gamebar",
    "com.tcl.t_solo",
    "com.tcl.hearaid",
    "com.tcl.inputmethod.international",
    "com.tcl.initsetup",
    "com.tcl.versionUpdateApp"
)

Write-Host "=== DISABLING $($packages.Count) BLOAT PACKAGES ==="
$failed = @()
foreach ($pkg in $packages) {
    $out = & $adb -s $t shell "pm disable-user --user 0 $pkg && am force-stop $pkg" 2>&1
    if ($LASTEXITCODE -ne 0 -or ($out -match "Error|Exception|offline|not found")) {
        $failed += "$pkg => $out"
        Write-Host "FAIL: $pkg => $out"
    } else {
        Write-Host "OFF : $pkg"
    }
}

Write-Host "=== PRIVATE DNS (ADGUARD) & ANIMATION SCALES ==="
& $adb -s $t shell "settings put global private_dns_mode hostname"
& $adb -s $t shell "settings put global private_dns_specifier dns.adguard-dns.com"
& $adb -s $t shell "settings put global window_animation_scale 0.25"
& $adb -s $t shell "settings put global transition_animation_scale 0.25"
& $adb -s $t shell "settings put global animator_duration_scale 0.5"

Write-Host "=== RETURNING HOME & CHECKING STATUS ==="
& $adb -s $t shell "input keyevent KEYCODE_HOME"
Start-Sleep -Seconds 2
& $adb -s $t shell "dumpsys window | grep mCurrentFocus"
& $adb -s $t shell "head -n 3 /proc/meminfo"
if ($failed.Count -gt 0) {
    Write-Host "=== FAILURES ($($failed.Count)) ==="
    $failed | ForEach-Object { Write-Host $_ }
}
