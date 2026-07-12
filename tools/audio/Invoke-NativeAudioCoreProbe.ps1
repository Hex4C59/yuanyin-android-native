[CmdletBinding()]
param(
    [string]$Serial = 'emulator-5554',
    [string]$AndroidSdk = 'D:\APP\code\Android\Sdk',
    [string]$NdkVersion = '28.2.13676358'
)

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$adb = Join-Path $AndroidSdk 'platform-tools\adb.exe'
$readelf = Join-Path $AndroidSdk "ndk\$NdkVersion\toolchains\llvm\prebuilt\windows-x86_64\bin\llvm-readelf.exe"
$remote = '/data/local/tmp/yuanyin-p61'
$expectedPcmHash = '42f7e78e24db42c9e15a4a548564de8cba3fc9c51574327c17291b74e83f6578'
$expectedWavHash = '5df387fb5f1fcb907a6e5e88da33f04c96b5cb87dcec8754f184b7cbad149e16'
$expectedRangeHash = 'd78ddc8927c5a8ba8472df900faf6dfb093e186da9f88a9950994fb62991fb1a'
$expectedModelHash = 'df67fbb323dfc8b87fc8fc066e05a94e270f4c498bf8935d9da8a6964bc0fbc9'

function Invoke-Checked([scriptblock]$Command, [string]$Failure) {
    & $Command
    if ($LASTEXITCODE -ne 0) {
        throw $Failure
    }
}

function Test-ElfAlignment([string]$Library) {
    $loadSegments = & $readelf -lW $Library | Where-Object { $_ -match '^\s*LOAD\s+' }
    if ($LASTEXITCODE -ne 0 -or $loadSegments.Count -eq 0) {
        throw "Unable to inspect ELF LOAD segments: $Library"
    }
    foreach ($segment in $loadSegments) {
        $match = [regex]::Match($segment, '(0x[0-9a-fA-F]+)\s*$')
        if (-not $match.Success -or [Convert]::ToInt64($match.Groups[1].Value.Substring(2), 16) -lt 0x4000) {
            throw "ELF LOAD segment is not 16 KB aligned: $segment"
        }
    }
}

foreach ($tool in @($adb, $readelf)) {
    if (-not (Test-Path -LiteralPath $tool)) {
        throw "Required Android tool is missing: $tool"
    }
}

$pcm = Join-Path $projectRoot 'app\src\androidTest\assets\audio\legacy\reference-big-endian.pcm'
$range = Join-Path $projectRoot 'app\src\main\assets\audio\tone\rang'
$model = Join-Path $projectRoot 'app\src\main\assets\audio\tone\tone.scale.model'
$actualPcmHash = (Get-FileHash -Algorithm SHA256 -LiteralPath $pcm).Hash.ToLowerInvariant()
if ($actualPcmHash -ne $expectedPcmHash) {
    throw "Golden PCM hash changed: $actualPcmHash"
}
$actualRangeHash = (Get-FileHash -Algorithm SHA256 -LiteralPath $range).Hash.ToLowerInvariant()
$actualModelHash = (Get-FileHash -Algorithm SHA256 -LiteralPath $model).Hash.ToLowerInvariant()
if ($actualRangeHash -ne $expectedRangeHash -or $actualModelHash -ne $expectedModelHash) {
    throw "Tone resource hash changed: range=$actualRangeHash model=$actualModelHash"
}

& (Join-Path $projectRoot 'tools\gradle\Invoke-LocalBuild.ps1') -Tasks ':app:externalNativeBuildDebug'
if ($LASTEXITCODE -ne 0) {
    throw 'Native debug build failed'
}

foreach ($abi in @('arm64-v8a', 'x86_64')) {
    $library = Join-Path $projectRoot "app\build\intermediates\cmake\debug\obj\$abi\libyuanyin_audio_core.so"
    Test-ElfAlignment $library
}

Invoke-Checked { & $adb -s $Serial get-state | Out-Null } "ADB device unavailable: $Serial"
$deviceAbi = (& $adb -s $Serial shell getprop ro.product.cpu.abi).Trim()
if ($LASTEXITCODE -ne 0 -or $deviceAbi -notin @('arm64-v8a', 'x86_64')) {
    throw "Unsupported probe device ABI: $deviceAbi"
}
$objects = Join-Path $projectRoot "app\build\intermediates\cmake\debug\obj\$deviceAbi"

try {
    Invoke-Checked { & $adb -s $Serial shell "rm -rf $remote; mkdir -p $remote" | Out-Null } 'Unable to prepare native probe directory'
    $pushes = @(
        @((Join-Path $objects 'yuanyin_audio_core_probe'), "$remote/probe"),
        @((Join-Path $objects 'libyuanyin_audio_core.so'), "$remote/libyuanyin_audio_core.so"),
        @($pcm, "$remote/input.pcm"),
        @($range, "$remote/rang"),
        @($model, "$remote/model")
    )
    foreach ($push in $pushes) {
        Invoke-Checked { & $adb -s $Serial push $push[0] $push[1] | Out-Null } "Unable to push $($push[0])"
    }

    Invoke-Checked {
        & $adb -s $Serial shell "chmod 700 $remote/probe; export LD_LIBRARY_PATH=$remote; $remote/probe $remote/input.pcm $remote/output.wav $remote/rang $remote/model $remote/work"
    } 'Native audio core probe failed'

    $hashes = (& $adb -s $Serial shell "sha256sum $remote/input.pcm $remote/output.wav") -join "`n"
    if ($LASTEXITCODE -ne 0 -or $hashes -notmatch $expectedPcmHash -or $hashes -notmatch $expectedWavHash) {
        throw "Native probe artifact hash mismatch:`n$hashes"
    }
    Write-Output "VERIFIED native audio core: abi=$deviceAbi pcm=$expectedPcmHash wav=$expectedWavHash elf-align=0x4000"
}
finally {
    if (Test-Path -LiteralPath $adb) {
        & $adb -s $Serial shell "rm -rf $remote" 2>$null | Out-Null
    }
}
