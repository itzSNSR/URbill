# Creates the URbill release keystore once.
# Run from anywhere:  powershell -ExecutionPolicy Bypass -File UPDATE_FEATURE\scripts\keystore-setup.ps1
$ErrorActionPreference = "Stop"

$root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$signingDir = Join-Path $root "signing"
$keystore = Join-Path $signingDir "urbill-release.jks"
$propsFile = Join-Path $root "keystore.properties"

if (Test-Path $keystore) {
    Write-Host "Keystore already exists: $keystore"
    Write-Host "Do NOT create a new one. A new key breaks updates for installed users."
    exit 0
}

New-Item -ItemType Directory -Force -Path $signingDir | Out-Null

$keytool = if ($env:JAVA_HOME) {
    Join-Path $env:JAVA_HOME "bin\keytool.exe"
} else {
    "keytool"
}
if (-not (Test-Path $keytool) -and $keytool -ne "keytool") {
    throw "keytool not found. Set JAVA_HOME to a JDK 21 folder."
}

$chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
$password = -join (1..28 | ForEach-Object { $chars[(Get-Random -Maximum $chars.Length)] })

& $keytool -genkeypair -noprompt `
    -keystore $keystore -alias urbill `
    -keyalg RSA -keysize 4096 -validity 10000 `
    -storepass $password -keypass $password `
    -dname "CN=URbill, OU=SNSR, O=SNSR, L=Thrissur, ST=Kerala, C=IN"
if ($LASTEXITCODE -ne 0) { throw "keytool failed." }

$props = @"
storeFile=signing/urbill-release.jks
storePassword=$password
keyAlias=urbill
keyPassword=$password
"@
[System.IO.File]::WriteAllText($propsFile, $props, (New-Object System.Text.UTF8Encoding($false)))

Write-Host ""
Write-Host "Keystore created: $keystore"
Write-Host "Passwords saved in: $propsFile (gitignored)"
Write-Host ""
& $keytool -list -v -keystore $keystore -alias urbill -storepass $password | Select-String "SHA256:"
Write-Host ""
Write-Host "BACK UP signing\urbill-release.jks AND keystore.properties NOW."
Write-Host "If you lose them, no installed user can update without uninstalling."
