param(
    [Parameter(Mandatory)][string]$BuildTools,
    [string]$Output = "dist/DOS-Sayim-2.3.0.apk"
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Push-Location $root
try {
    $unsigned = "app/build/outputs/apk/release/app-release-unsigned.apk"
    if (!(Test-Path -LiteralPath $unsigned)) { throw "Önce :app:assembleRelease çalıştırın." }
    # Refuse to generate a different identity if the original signing key is missing.
    $key = "debug.keystore"
    if (!(Test-Path -LiteralPath $key -PathType Leaf)) { throw "Özgün imza dosyası bulunamadı." }
    $expected = "aa1972b90eedd1be50f9869ab0b2556a31e985201bce9aa32fac7ed6d8400287"
    New-Item -ItemType Directory -Force -Path ".local", (Split-Path $Output -Parent) | Out-Null
    if (!$env:DOS_SIGNING_PASSWORD) { throw "DOS_SIGNING_PASSWORD tanımlı değil." }
    & "$BuildTools/zipalign.exe" -f -P 16 4 $unsigned ".local/aligned.apk"
    if ($LASTEXITCODE) { throw "APK hizalanamadı." }
    java -jar "$BuildTools/lib/apksigner.jar" sign --ks $key --ks-key-alias androiddebugkey --ks-pass env:DOS_SIGNING_PASSWORD --key-pass env:DOS_SIGNING_PASSWORD --out ".local/candidate.apk" ".local/aligned.apk"
    if ($LASTEXITCODE) { throw "İmzalama başarısız." }
    $info = java -jar "$BuildTools/lib/apksigner.jar" verify --verbose --print-certs ".local/candidate.apk"
    if ($LASTEXITCODE) { throw "İmza doğrulanamadı." }
    if ($info -notcontains "Signer #1 certificate SHA-256 digest: $expected") { throw "Özgün sertifika eşleşmiyor." }
    $info | Write-Output
    & "$BuildTools/zipalign.exe" -c -P 16 4 ".local/candidate.apk"
    if ($LASTEXITCODE) { throw "Hizalama doğrulanamadı." }
    Copy-Item -LiteralPath ".local/candidate.apk" -Destination $Output -Force
    if (Test-Path -LiteralPath ".local/candidate.apk.idsig") {
        Copy-Item -LiteralPath ".local/candidate.apk.idsig" -Destination "$Output.idsig" -Force
    }
    Get-FileHash -LiteralPath $Output -Algorithm SHA256 | Select-Object -ExpandProperty Hash
} finally {
    Pop-Location
}
