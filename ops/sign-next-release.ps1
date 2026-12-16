# DeutschNivo: sign a verified release bundle locally, without exposing passwords.
# Run on Windows PowerShell with a JDK. The password prompt belongs to jarsigner.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$AabPath,
    [Parameter(Mandatory=$true)][ValidatePattern('^[0-9A-Fa-f]{64}$')][string]$ExpectedSha256,
    [string]$KeystorePath = "$env:LOCALAPPDATA\DeutschNivo\UploadKeyReset\deutschnivo-upload-reset.p12"
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$ExpectedCertificate = 'C3:51:14:E5:87:E3:B9:26:A5:04:B2:46:3A:A8:52:72:10:01:9A:7C:2F:E3:16:C5:F8:D7:50:DB:25:83:F9:83'
$AliasName = 'deutschnivo-upload'
function Find-JavaTool([string]$Name) {
    $cmd = Get-Command "$Name.exe" -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    if ($env:JAVA_HOME) {
        $p = Join-Path $env:JAVA_HOME "bin\$Name.exe"
        if (Test-Path -LiteralPath $p -PathType Leaf) { return $p }
    }
    $roots = @("$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Java", "$env:ProgramFiles\Microsoft", "$env:ProgramFiles\Android\Android Studio\jbr")
    foreach ($root in $roots) {
        if (-not (Test-Path -LiteralPath $root -PathType Container)) { continue }
        $p = Get-ChildItem -LiteralPath $root -Filter "$Name.exe" -File -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($p) { return $p.FullName }
    }
    throw "JDK tool not found: $Name"
}
$inputFile = Get-Item -LiteralPath $AabPath
$keyFile = Get-Item -LiteralPath $KeystorePath
if ($inputFile.PSIsContainer -or $inputFile.Extension -ine '.aab') { throw 'Choose an unsigned AAB file.' }
if ($keyFile.PSIsContainer -or $keyFile.Extension -ine '.p12') { throw 'Existing P12 not found.' }
$actual = (Get-FileHash -LiteralPath $inputFile.FullName -Algorithm SHA256).Hash
if ($actual -ine $ExpectedSha256) { throw 'Input SHA256 mismatch. No signing performed.' }
$jarsigner = Find-JavaTool 'jarsigner'
$keytool = Find-JavaTool 'keytool'
Add-Type -AssemblyName System.IO.Compression.FileSystem
function BundleEntries([string]$Path) {
    $zip = [IO.Compression.ZipFile]::OpenRead($Path)
    try {
        $map = @{}
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName.EndsWith('/')) { continue }
            if ($entry.FullName -match '^META-INF/[^/]+\.(SF|RSA|DSA|EC)$' -or $entry.FullName -ieq 'META-INF/MANIFEST.MF') { continue }
            if ($map.ContainsKey($entry.FullName)) { throw "Duplicate bundle entry: $($entry.FullName)" }
            $stream = $entry.Open()
            try { $map[$entry.FullName] = (Get-FileHash -InputStream $stream -Algorithm SHA256).Hash }
            finally { $stream.Dispose() }
        }
        foreach ($required in @('base/manifest/AndroidManifest.xml','nano/manifest/AndroidManifest.xml','base/assets/word-facts.json')) {
            if (-not $map.ContainsKey($required)) { throw "Missing bundle component: $required" }
        }
        return $map
    } finally { $zip.Dispose() }
}
$before = BundleEntries $inputFile.FullName
$zip = [IO.Compression.ZipFile]::OpenRead($inputFile.FullName)
try {
    if (@($zip.Entries | Where-Object { $_.FullName -match '^META-INF/[^/]+\.(SF|RSA|DSA|EC)$' }).Count -gt 0) { throw 'Input is already signed.' }
} finally { $zip.Dispose() }
$output = Join-Path $inputFile.DirectoryName 'DeutschNivo-0.0.0.0.2-SIGNED.aab'
if (Test-Path -LiteralPath $output) { throw "Output already exists: $output. No file overwritten." }
$tmp = Join-Path $inputFile.DirectoryName ("DeutschNivo-signing-" + [Guid]::NewGuid().ToString('N') + '.aab')
try {
    Write-Host 'Enter the existing P12 password only at the Java prompt. It will not be stored by this script.'
    & $jarsigner '-keystore' $keyFile.FullName '-storetype' 'PKCS12' '-signedjar' $tmp $inputFile.FullName $AliasName
    if ($LASTEXITCODE -ne 0) { throw 'Signing failed.' }
    $verification = & $jarsigner '-J-Duser.language=en' '-J-Duser.country=US' '-verify' $tmp 2>&1 | Out-String
    if ($LASTEXITCODE -ne 0 -or $verification -notmatch 'jar verified\.') { throw 'Signature verification failed.' }
    $cert = & $keytool '-J-Duser.language=en' '-J-Duser.country=US' '-printcert' '-jarfile' $tmp 2>&1 | Out-String
    if ($LASTEXITCODE -ne 0) { throw 'Certificate verification failed.' }
    $fingerprints = [regex]::Matches($cert,'(?im)SHA256\s*:\s*([0-9A-F:]{95})')
    if ($fingerprints.Count -ne 1 -or $fingerprints[0].Groups[1].Value -ine $ExpectedCertificate) { throw 'Upload certificate mismatch.' }
    $after = BundleEntries $tmp
    if ($before.Count -ne $after.Count) { throw 'Bundle entry count changed.' }
    foreach ($name in $before.Keys) {
        if (-not $after.ContainsKey($name) -or $before[$name] -ne $after[$name]) { throw "Bundle payload changed: $name" }
    }
    Move-Item -LiteralPath $tmp -Destination $output
    Write-Host 'DEUTSCHNIVO SIGNING: SUCCESS' -ForegroundColor Green
    Write-Host "Verified payload entries: $($before.Count)"
    Write-Host "Signed AAB: $output"
    Write-Host "SHA256: $((Get-FileHash -LiteralPath $output -Algorithm SHA256).Hash)"
} finally {
    if (Test-Path -LiteralPath $tmp) { Remove-Item -LiteralPath $tmp -Force }
}
