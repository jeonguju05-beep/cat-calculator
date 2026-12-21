# Builds build/calculator.apk with the Android SDK build-tools directly (no Gradle needed).
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "$env:LOCALAPPDATA\Android\Sdk" }
$bt = Get-ChildItem "$sdk\build-tools" | Sort-Object { [version]$_.Name } | Select-Object -Last 1
$platform = Get-ChildItem "$sdk\platforms" | Sort-Object Name | Select-Object -Last 1
$androidJar = Join-Path $platform.FullName 'android.jar'
$jdk = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { 'C:\Program Files\Android\Android Studio\jbr' }
$env:JAVA_HOME = $jdk
$javac = Join-Path $jdk 'bin\javac.exe'
$keytool = Join-Path $jdk 'bin\keytool.exe'
function Invoke-Tool { param($exe) & $exe @args; if ($LASTEXITCODE -ne 0) { throw "$exe failed ($LASTEXITCODE)" } }

Write-Host "build-tools $($bt.Name), $($platform.Name)"
Remove-Item -Recurse -Force build -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force build\res, build\gen, build\classes, build\dex | Out-Null

# 1. Resources
Invoke-Tool "$($bt.FullName)\aapt2.exe" compile --dir res -o build\res\res.zip
Invoke-Tool "$($bt.FullName)\aapt2.exe" link -I $androidJar --manifest AndroidManifest.xml `
    -o build\unsigned.apk --java build\gen build\res\res.zip

# 2. Java -> classes -> dex
$sources = Get-ChildItem -Recurse src, build\gen -Filter *.java | ForEach-Object FullName
Invoke-Tool $javac --release 17 -classpath $androidJar -d build\classes -encoding UTF-8 @sources
$classes = Get-ChildItem -Recurse build\classes -Filter *.class | ForEach-Object FullName
Invoke-Tool "$($bt.FullName)\d8.bat" --min-api 26 --lib $androidJar --output build\dex @classes

# 3. Add classes.dex to the APK, align, sign with a local debug key
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$PWD\build\unsigned.apk", 'Update')
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$PWD\build\dex\classes.dex", 'classes.dex') | Out-Null
$zip.Dispose()
Invoke-Tool "$($bt.FullName)\zipalign.exe" -f -p 4 build\unsigned.apk build\aligned.apk

if (-not (Test-Path debug.keystore)) {
    Invoke-Tool $keytool -genkeypair -keystore debug.keystore -storepass android -keypass android `
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
}
Invoke-Tool "$($bt.FullName)\apksigner.bat" sign --ks debug.keystore --ks-pass pass:android `
    --out build\calculator.apk build\aligned.apk
Write-Host "OK -> build\calculator.apk"
