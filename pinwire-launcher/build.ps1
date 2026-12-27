$ErrorActionPreference = 'Stop'

function Find-Jdk17 {
    if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
        return $env:JAVA_HOME
    }
    $search = @(
        "C:\Program Files\Microsoft\jdk-17*",
        "C:\Program Files\Eclipse Adoptium\jdk-17*",
        "$env:LOCALAPPDATA\Android\jdk\jdk-17*"
    )
    $dir = Get-ChildItem -Path $search -Directory -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName
    if ($dir -and (Test-Path "$dir\bin\javac.exe")) { return $dir }
    throw "OpenJDK 17 not found. Set JAVA_HOME or extract OpenJDK 17 into `$env:LOCALAPPDATA\Android\jdk\"
}

function Find-AndroidSdk {
    foreach ($candidate in @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$env:LOCALAPPDATA\Android\Sdk")) {
        if ($candidate -and (Test-Path "$candidate\platforms\android-30\android.jar")) {
            return $candidate
        }
    }
    throw "Android SDK (platforms;android-30) not found. Set ANDROID_HOME or install into `$env:LOCALAPPDATA\Android\Sdk"
}

$jdk = Find-Jdk17
$env:JAVA_HOME = $jdk
$env:PATH = "$jdk\bin;$env:PATH"

$sdk = Find-AndroidSdk
$androidJar = "$sdk\platforms\android-30\android.jar"
$bt = "$sdk\build-tools\30.0.3"
$aapt2 = "$bt\aapt2.exe"
$d8Jar = "$bt\lib\d8.jar"
$zipalign = "$bt\zipalign.exe"
$apksignerJar = "$bt\lib\apksigner.jar"
$java = "$jdk\bin\java.exe"
$javac = "$jdk\bin\javac.exe"
$keytool = "$jdk\bin\keytool.exe"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$build = Join-Path $root "build"
if (Test-Path $build) { Remove-Item $build -Recurse -Force }
New-Item -ItemType Directory -Force -Path "$build\compiled", "$build\gen", "$build\classes", "$build\dex" | Out-Null

Write-Host "[1/6] Compiling resources with aapt2..."
& $aapt2 compile --dir "$root\res" -o "$build\compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "[2/6] Linking resources and manifest..."
& $aapt2 link `
    -I $androidJar `
    --manifest "$root\AndroidManifest.xml" `
    --java "$build\gen" `
    -o "$build\unaligned.apk" `
    "$build\compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "[3/6] Compiling Java sources..."
$sources = Get-ChildItem -Path "$root\src", "$build\gen" -Filter "*.java" -Recurse | Select-Object -ExpandProperty FullName
& $javac --release 8 -cp $androidJar -d "$build\classes" $sources
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[4/6] Dexing bytecode with d8..."
# Call d8.jar directly because Windows build-tools 30.0.3 d8.bat silently exits if find_java.bat is absent.
$classFiles = Get-ChildItem -Path "$build\classes" -Filter "*.class" -Recurse | Select-Object -ExpandProperty FullName
& $java -Xmx512M -cp $d8Jar com.android.tools.r8.D8 --min-api 26 --lib $androidJar --output "$build\dex" $classFiles
if ($LASTEXITCODE -ne 0 -or -not (Test-Path "$build\dex\classes.dex")) { throw "d8 failed" }

Write-Host "[5/6] Packaging classes.dex and aligning..."
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$build\unaligned.apk", [System.IO.Compression.ZipArchiveMode]::Update)
try {
    [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$build\dex\classes.dex", "classes.dex", [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
} finally {
    $zip.Dispose()
}
& $zipalign -f -p 4 "$build\unaligned.apk" "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "[6/6] Signing APK..."
$keystore = Join-Path $root "pinwire-debug.jks"
if (-not (Test-Path $keystore)) {
    & $keytool -genkeypair -v -keystore $keystore -storepass pinwire -keypass pinwire -alias pinwire -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Pinwire,O=Local,C=US" | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
}
$outApk = Join-Path $root "PinwireLauncher.apk"
& $java -jar $apksignerJar sign --ks $keystore --ks-pass pass:pinwire --key-pass pass:pinwire --ks-key-alias pinwire --out $outApk "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }

& $java -jar $apksignerJar verify $outApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }

Get-Item $outApk | Select-Object FullName, Length
Write-Host "Build succeeded!"
