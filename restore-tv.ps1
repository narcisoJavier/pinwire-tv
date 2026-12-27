# Reverts all debloat, Private DNS, animation speed, IME, and home launcher changes on TCL Android/Google TV.
param(
    [Parameter(Mandatory = $true)]
    [string]$TvIp,
    [int]$Port = 5555
)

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

& $adb connect $t
if ($LASTEXITCODE -ne 0) {
    Write-Error "Failed to connect to $t"
    exit 1
}

# Exact 40 packages disabled by apply-tv-setup.ps1
# (YouTube, Play Store, and PartnerSetup remain enabled for Google account login.)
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

foreach ($pkg in $packages) {
    Write-Host "Enabling $pkg..."
    & $adb -s $t shell pm enable $pkg
}

Write-Host "Restoring TCL T_IME as optional default keyboard..."
& $adb -s $t shell ime enable com.tcl.inputmethod.international/.T_IME
& $adb -s $t shell ime set com.tcl.inputmethod.international/.T_IME

Write-Host "Restoring Private DNS to automatic/off..."
& $adb -s $t shell settings delete global private_dns_mode
& $adb -s $t shell settings delete global private_dns_specifier

Write-Host "Restoring animation scales to 1.0..."
& $adb -s $t shell settings put global window_animation_scale 1.0
& $adb -s $t shell settings put global transition_animation_scale 1.0
& $adb -s $t shell settings put global animator_duration_scale 1.0

Write-Host "Restoring stock Google TV launcher as HOME..."
& $adb -s $t shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.VanillaModeHomeActivity

Write-Host "Done! Press Home or reboot the TV."
