# Builds, signs, records and publishes a URbill update.
#
#   powershell -ExecutionPolicy Bypass -File UPDATE_FEATURE\scripts\release.ps1 -SkipPublish
#       Build and write update.json only. No git push, no GitHub release.
#
#   powershell -ExecutionPolicy Bypass -File UPDATE_FEATURE\scripts\release.ps1
#       Also commits update.json, pushes main, creates the tag and the pre-release.
#
# Before you run it:
#   1. Bump versionCode and versionName in app/build.gradle.kts.
#   2. Make sure the release keystore exists.
#   3. Commit your code changes.
param(
    [switch]$SkipPublish,
    [switch]$Yes
)

$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
Set-Location $root

$gradle = Get-Content "app\build.gradle.kts" -Raw
$code = [regex]::Match($gradle, "versionCode\s*=\s*(\d+)").Groups[1].Value
$name = [regex]::Match($gradle, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
if (-not $code -or -not $name) { throw "Cannot read versionCode or versionName from app/build.gradle.kts." }

if (-not (Test-Path "signing\urbill-release.jks")) {
    throw "Release keystore missing. Run UPDATE_FEATURE\scripts\keystore-setup.ps1 first."
}

Write-Host "Building URbill $name (versionCode $code)..."
& ".\gradlew.bat" :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw "Gradle build failed." }

$apkName = "URbill_v${name}_UI_Testing.apk"
$apk = Join-Path $root "Builds\$apkName"
New-Item -ItemType Directory -Force -Path (Join-Path $root "Builds") | Out-Null
Copy-Item "app\build\outputs\apk\release\app-release.apk" $apk -Force

$hash = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLower()
$tag = "v$name-ui-testing"
$releaseUrl = "https://github.com/itzSNSR/URbill/releases/tag/$tag"
$apkUrl = "https://github.com/itzSNSR/URbill/releases/download/$tag/$apkName"

Write-Host ""
Write-Host "APK:    $apk"
Write-Host "Size:   $((Get-Item $apk).Length) bytes"
Write-Host "SHA256: $hash"
Write-Host "Tag:    $tag"
Write-Host ""

$buildTools = "$env:LOCALAPPDATA\Android\Sdk\build-tools"
if (Test-Path $buildTools) {
    $signer = Get-ChildItem $buildTools -Directory | Sort-Object Name -Descending | Select-Object -First 1
    $apksigner = Join-Path $signer.FullName "apksigner.bat"
    if (Test-Path $apksigner) {
        & $apksigner verify --print-certs $apk | Select-String "SHA-256"
    }
}

$notes = "UI testing only. This build is for design and user experience review. Several production integrations are still under development. Do not use it for real business billing."
$json = @"
{
  "versionCode": $code,
  "versionName": "$name",
  "apkUrl": "$apkUrl",
  "releaseUrl": "$releaseUrl",
  "notes": "$notes",
  "mandatory": false,
  "publishedAt": "$(Get-Date -Format 'yyyy-MM-dd')"
}
"@
$jsonPath = Join-Path $root "UPDATE_FEATURE\update.json"
[System.IO.File]::WriteAllText($jsonPath, $json, (New-Object System.Text.UTF8Encoding($false)))
Write-Host "Wrote $jsonPath"

if ($SkipPublish) {
    Write-Host "SkipPublish set. Nothing was sent to GitHub."
    exit 0
}

if (-not $Yes) {
    $answer = Read-Host "Publish this release to GitHub now? Type yes"
    if ($answer -ne "yes") {
        Write-Host "Stopped. The APK and update.json are ready locally."
        exit 0
    }
}

$existingTag = & git tag -l $tag
if ($existingTag) { throw "Tag $tag already exists. Bump the version." }

& git add "UPDATE_FEATURE/update.json"
& git commit -m "Update app: publish $name (versionCode $code)"
if ($LASTEXITCODE -ne 0) { throw "git commit failed." }

& git tag $tag
& git push origin main
if ($LASTEXITCODE -ne 0) { throw "git push failed." }
& git push origin $tag
if ($LASTEXITCODE -ne 0) { throw "Tag push failed." }

$gh = Get-Command gh -ErrorAction SilentlyContinue
if (-not $gh) {
    Write-Host "GitHub CLI (gh) is not installed. The tag is pushed. Create the release on the web and upload the APK."
    exit 0
}

& gh release create $tag $apk --prerelease --title "URbill $name - UI Testing" --notes $notes
if ($LASTEXITCODE -ne 0) { throw "gh release failed." }

Write-Host ""
Write-Host "Published: $releaseUrl"
Write-Host "The in-app update check reads UPDATE_FEATURE/update.json from main."
