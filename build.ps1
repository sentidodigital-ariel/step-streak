param(
    [ValidateSet("Standard", "Ultra")]
    [string]$Edition = "Standard",
    [string]$Sdk = "$env:LOCALAPPDATA\Android\Sdk",
    [string]$Jdk = "C:\Program Files\Android\Android Studio\jbr",
    [string]$BuildTools = "36.0.0",
    [string]$Platform = "android-37.0"
)

$ErrorActionPreference = 'Stop'
$env:JAVA_HOME = $Jdk

$root = $PSScriptRoot
$bt = Join-Path $Sdk "build-tools\$BuildTools"
$androidJar = Join-Path $Sdk "platforms\$Platform\android.jar"
$isUltra = $Edition -eq "Ultra"
$pkg = if ($isUltra) { "com.sentidodigital.stepstreak.ultra" } else { "com.sentidodigital.stepstreak" }
$versionCode = "2"
$versionName = if ($isUltra) { "1.1-ultra" } else { "1.1" }
$build = Join-Path $root "build\$($Edition.ToLower())"
$apkName = if ($isUltra) { "StepStreakUltra.apk" } else { "StepStreak.apk" }
$apkOut = Join-Path $root $apkName
$ks = Join-Path $root "keystore.jks"
$ksPass = "stepstreak123"

function Need($path, $what) {
    if (-not (Test-Path -LiteralPath $path)) { throw "No encuentro $what en: $path" }
}

# Ejecuta una herramienta nativa sin que su salida por stderr corte el script,
# y devuelve el codigo de salida para poder validarlo.
function Run($exe, [string[]]$toolArgs) {
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & $exe @toolArgs | Out-Host
        return $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $prev
    }
}

Need (Join-Path $bt "aapt2.exe") "aapt2"
Need (Join-Path $bt "d8.bat") "d8"
Need (Join-Path $bt "zipalign.exe") "zipalign"
Need (Join-Path $bt "apksigner.bat") "apksigner"
Need $androidJar "android.jar"
Need (Join-Path $Jdk "bin\javac.exe") "javac"

Write-Host "== Edicion: $Edition ($pkg $versionName)" -ForegroundColor Cyan

Write-Host "== Limpiando" -ForegroundColor Cyan
Remove-Item $build -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path "$build\gen", "$build\classes", "$build\dex" | Out-Null

# La edicion Ultra es un APK aparte (package ...ultra) que convive con la
# estandar: se genera un manifiesto con su propio package, label y authority.
$manifest = Join-Path $root "AndroidManifest.xml"
if ($isUltra) {
    $manifest = Join-Path $build "AndroidManifest.ultra.xml"
    $text = Get-Content -Raw -LiteralPath (Join-Path $root "AndroidManifest.xml")
    $text = $text.Replace('package="com.sentidodigital.stepstreak"', 'package="' + $pkg + '"')
    $text = $text.Replace('android:name=".', 'android:name="com.sentidodigital.stepstreak.')
    $text = $text.Replace('android:parentActivityName=".', 'android:parentActivityName="com.sentidodigital.stepstreak.')
    $text = $text.Replace('android:authorities="com.sentidodigital.stepstreak.share"', 'android:authorities="' + $pkg + '.share"')
    $text = $text.Replace('android:label="@string/app_name"', 'android:label="@string/app_name_ultra"')
    [System.IO.File]::WriteAllText($manifest, $text, (New-Object System.Text.UTF8Encoding($false)))
}

Write-Host "== Recursos (aapt2)" -ForegroundColor Cyan
$code = Run (Join-Path $bt "aapt2.exe") @("compile", "--dir", (Join-Path $root "res"), "-o", "$build\res.zip")
if ($code -ne 0) { throw "aapt2 compile fallo" }

$code = Run (Join-Path $bt "aapt2.exe") @(
    "link", "-o", "$build\base.apk", "-I", $androidJar,
    "--manifest", $manifest,
    "--java", "$build\gen",
    "--custom-package", "com.sentidodigital.stepstreak",
    "--min-sdk-version", "23",
    "--target-sdk-version", "34",
    "--version-code", $versionCode,
    "--version-name", $versionName,
    "$build\res.zip")
if ($code -ne 0) { throw "aapt2 link fallo" }

Write-Host "== Compilando Java" -ForegroundColor Cyan
$sources = @(Get-ChildItem (Join-Path $root "src") -Recurse -Filter *.java | ForEach-Object { $_.FullName })
$sources += @(Get-ChildItem "$build\gen" -Recurse -Filter *.java | ForEach-Object { $_.FullName })

$code = Run (Join-Path $Jdk "bin\javac.exe") (@(
    "-encoding", "UTF-8", "-nowarn", "-Xlint:-options",
    "-source", "8", "-target", "8",
    "-bootclasspath", $androidJar,
    "-d", "$build\classes") + $sources)
if ($code -ne 0) { throw "javac fallo" }

Write-Host "== Empaquetando clases (jar + d8)" -ForegroundColor Cyan
$code = Run (Join-Path $Jdk "bin\jar.exe") @("cf", "$build\classes.jar", "-C", "$build\classes", ".")
if ($code -ne 0) { throw "jar fallo" }

$code = Run (Join-Path $bt "d8.bat") @(
    "--lib", $androidJar, "--min-api", "23", "--output", "$build\dex",
    "$build\classes.jar")
if ($code -ne 0) { throw "d8 fallo" }

Write-Host "== Armando APK" -ForegroundColor Cyan
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$build\base.apk", [System.IO.Compression.ZipArchiveMode]::Update)
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
    $zip, "$build\dex\classes.dex", "classes.dex",
    [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
$zip.Dispose()

$code = Run (Join-Path $bt "zipalign.exe") @("-f", "-p", "4", "$build\base.apk", "$build\aligned.apk")
if ($code -ne 0) { throw "zipalign fallo" }

Write-Host "== Firmando" -ForegroundColor Cyan
if (-not (Test-Path -LiteralPath $ks)) {
    $code = Run (Join-Path $Jdk "bin\keytool.exe") @(
        "-genkeypair", "-v", "-keystore", $ks, "-alias", "stepstreak",
        "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
        "-storepass", $ksPass, "-keypass", $ksPass,
        "-dname", "CN=Step Streak, OU=Local, O=Sentido Digital, L=Asuncion, S=Asuncion, C=PY")
    if ($code -ne 0) { throw "keytool fallo" }
}

Remove-Item $apkOut -Force -ErrorAction SilentlyContinue
$code = Run (Join-Path $bt "apksigner.bat") @(
    "sign", "--ks", $ks, "--ks-pass", "pass:$ksPass", "--key-pass", "pass:$ksPass",
    "--out", $apkOut, "$build\aligned.apk")
if ($code -ne 0) { throw "apksigner fallo" }

$verify = Run (Join-Path $bt "apksigner.bat") @("verify", "--print-certs", $apkOut)
if ($verify -ne 0) { throw "la verificacion de firma fallo" }

$size = [math]::Round((Get-Item $apkOut).Length / 1MB, 2)
Write-Host ""
Write-Host "APK listo: $apkOut ($size MB)" -ForegroundColor Green
