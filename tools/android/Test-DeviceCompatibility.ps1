[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Serial,

    [ValidateSet('4096', '16384')]
    [string]$ExpectedPageSize = '4096',

    [Parameter(Mandatory = $true)]
    [string]$ApkPath
)

$ErrorActionPreference = 'Stop'
$androidHome = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { 'D:\APP\code\Android\Sdk' }
$adb = Join-Path $androidHome 'platform-tools\adb.exe'
if (-not (Test-Path -LiteralPath $adb)) {
    throw "adb is missing: $adb"
}
if (-not (Test-Path -LiteralPath $ApkPath)) {
    throw "Debug APK is missing: $ApkPath"
}

$deviceState = (& $adb -s $Serial get-state 2>$null).Trim()
if ($LASTEXITCODE -ne 0 -or $deviceState -ne 'device') {
    throw "ADB device is unavailable or unauthorized: $Serial"
}

$sdk = (& $adb -s $Serial shell getprop ro.build.version.sdk).Trim()
$abiList = (& $adb -s $Serial shell getprop ro.product.cpu.abilist).Trim()
$pageSize = (& $adb -s $Serial shell getconf PAGE_SIZE).Trim()
if ([int]$sdk -lt 31) {
    throw "$Serial runs API $sdk; minimum supported API is 31"
}
if ($abiList -notmatch '(^|,)(arm64-v8a|x86_64)(,|$)') {
    throw "$Serial has no approved 64-bit ABI: $abiList"
}
if ($pageSize -ne $ExpectedPageSize) {
    throw "$Serial page size is $pageSize; expected $ExpectedPageSize"
}

& $adb -s $Serial install -r $ApkPath | Out-Host
if ($LASTEXITCODE -ne 0) {
    throw "Failed to install Debug APK on $Serial"
}
& $adb -s $Serial shell am force-stop com.yuanyin.children.debug | Out-Null
& $adb -s $Serial shell monkey -p com.yuanyin.children.debug -c android.intent.category.LAUNCHER 1 | Out-Null
Start-Sleep -Seconds 1
$appPid = (& $adb -s $Serial shell pidof com.yuanyin.children.debug).Trim()
if (-not $appPid) {
    throw "Debug app did not stay running on $Serial"
}

Write-Output "VERIFIED device=$Serial api=$sdk abi=$abiList pageSize=$pageSize pid=$appPid"
