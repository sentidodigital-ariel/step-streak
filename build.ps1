param(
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
$build = Join-Path $root "build"
$apkOut = Join-Path $root "StepStreak.apk"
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

Write-Host "== Limpiando" -ForegroundColor Cyan
Remove-Item $build -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path "$build\gen", "$build\classes", "$build\dex" | Out-Null

Write-Host "== Recursos (aapt2)" -ForegroundColor Cyan
$code = Run (Join-Path $bt "aapt2.exe") @("compile", "--dir", (Join-Path $root "res"), "-o", "$build\res.zip")
if ($code -ne 0) { throw "aapt2 compile fallo" }

$code = Run (Join-Path $bt "aapt2.exe") @(
    "link", "-o", "$build\base.apk", "-I", $androidJar,
    "--manifest", (Join-Path $root "AndroidManifest.xml"),
    "--java", "$build\gen",
    "--min-sdk-version", "23",
    "--target-sdk-version", "34",
    "--version-code", "1",
    "--version-name", "1.0",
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
