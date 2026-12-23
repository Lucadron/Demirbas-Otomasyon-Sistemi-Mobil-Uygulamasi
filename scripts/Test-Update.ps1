param(
    [Parameter(Mandatory)][string]$BuildTools,
    [Parameter(Mandatory)][string]$PreviousApk,
    [string]$NewApk = "dist/DOS-Sayim-2.1.0.apk"
)
$ErrorActionPreference = 'Stop'

function Read-DosPackage([string]$File) {
    if (!(Test-Path -LiteralPath $File -PathType Leaf)) { throw "APK bulunamadı." }
    $info = & "$BuildTools/aapt.exe" dump badging $File
    if ($LASTEXITCODE -or $info[0] -notmatch "package: name='([^']+)' versionCode='([0-9]+)'") {
        throw "Paket bilgisi okunamadı."
    }
    $package = $Matches[1]
    $version = [long]$Matches[2]
    $signing = & "$BuildTools/apksigner.bat" verify --print-certs $File
    if ($LASTEXITCODE) { throw "APK imza doğrulaması başarısız." }
    $cert = @($signing | Select-String -Pattern '^Signer #\d+ certificate SHA-256 digest: ([a-f0-9]+)$')
    if ($cert.Count -ne 1) { throw "Tek imzalı APK bekleniyor." }
    [PSCustomObject]@{ Package = $package; Code = $version; Digest = $cert[0].Matches[0].Groups[1].Value }
}

$old = Read-DosPackage $PreviousApk
$new = Read-DosPackage $NewApk
if ($old.Package -ne 'com.dosayim.app' -or $new.Package -ne $old.Package) {
    throw "Farklı paket. Bu dosya mevcut uygulamanın güncellemesi değil."
}
if ($old.Digest -ne $new.Digest) {
    throw "İmza eşleşmedi. Eski uygulamayı kaldırmayın, önceki imza anahtarıyla derleyin."
}
if ($old.Code -ge $new.Code) { throw "Sürüm kodu artmamış." }
Write-Output "Paket ve imza aynı, sürüm kodu yükseliyor. Cihaza kurulum yapılmadı."
