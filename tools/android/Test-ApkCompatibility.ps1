[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$androidHome = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { 'D:\APP\code\Android\Sdk' }
$buildToolsRoot = Join-Path $androidHome 'build-tools'
$buildTools = Get-ChildItem -LiteralPath $buildToolsRoot -Directory |
    Sort-Object { [version]$_.Name } -Descending |
    Select-Object -First 1

if (-not $buildTools) {
    throw "No Android build-tools installation found under $buildToolsRoot"
}

$aapt = Join-Path $buildTools.FullName 'aapt.exe'
$zipalign = Join-Path $buildTools.FullName 'zipalign.exe'
foreach ($tool in @($aapt, $zipalign)) {
    if (-not (Test-Path -LiteralPath $tool)) {
        throw "Required Android tool is missing: $tool"
    }
}

$expectations = @(
    @{ Variant = 'debug'; ApplicationId = 'com.yuanyin.children.debug'; Abis = @('arm64-v8a', 'x86_64') },
    @{ Variant = 'staging'; ApplicationId = 'com.yuanyin.children.test'; Abis = @('arm64-v8a', 'x86_64') },
    @{ Variant = 'release'; ApplicationId = 'com.yuanyin.children'; Abis = @('arm64-v8a') }
)

foreach ($expectation in $expectations) {
    $variant = $expectation.Variant
    $suffix = if ($variant -eq 'release') { '-unsigned' } else { '' }
    $apk = Join-Path $projectRoot "app\build\outputs\apk\$variant\app-$variant$suffix.apk"
    if (-not (Test-Path -LiteralPath $apk)) {
        throw "Expected $variant APK is missing: $apk"
    }

    $badging = (& $aapt dump badging $apk) -join "`n"
    if ($LASTEXITCODE -ne 0) {
        throw "aapt failed for $apk"
    }

    $packageMatch = [regex]::Match($badging, "package: name='([^']+)'.*compileSdkVersion='([^']+)'")
    $minSdkMatch = [regex]::Match($badging, "sdkVersion:'([^']+)'")
    $targetSdkMatch = [regex]::Match($badging, "targetSdkVersion:'([^']+)'")
    $nativeCodeMatch = [regex]::Match($badging, "native-code: (.+)")
    if (-not ($packageMatch.Success -and $minSdkMatch.Success -and $targetSdkMatch.Success -and $nativeCodeMatch.Success)) {
        throw "Unable to parse package compatibility metadata for $apk"
    }

    $actualApplicationId = $packageMatch.Groups[1].Value
    $compileSdk = $packageMatch.Groups[2].Value
    $minSdk = $minSdkMatch.Groups[1].Value
    $targetSdk = $targetSdkMatch.Groups[1].Value
    $actualAbis = [regex]::Matches($nativeCodeMatch.Groups[1].Value, "'([^']+)'") |
        ForEach-Object { $_.Groups[1].Value }
    $expectedAbis = $expectation.Abis

    if ($actualApplicationId -ne $expectation.ApplicationId) {
        throw "$variant applicationId is $actualApplicationId; expected $($expectation.ApplicationId)"
    }
    if ($minSdk -ne '31' -or $targetSdk -ne '36' -or $compileSdk -ne '36') {
        throw "$variant SDK levels are min=$minSdk target=$targetSdk compile=$compileSdk; expected 31/36/36"
    }
    if ((Compare-Object $actualAbis $expectedAbis).Count -ne 0) {
        throw "$variant ABIs are $($actualAbis -join ','); expected $($expectedAbis -join ',')"
    }

    & $zipalign -c -P 16 4 $apk
    if ($LASTEXITCODE -ne 0) {
        throw "$variant APK failed 16 KB zip alignment verification"
    }

    Write-Output "VERIFIED ${variant}: id=$actualApplicationId sdk=$minSdk/$targetSdk/$compileSdk abi=$($actualAbis -join ',') 16k-aligned"
}
