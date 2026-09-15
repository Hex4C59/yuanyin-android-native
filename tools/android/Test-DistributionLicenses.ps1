[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
Add-Type -AssemblyName System.IO.Compression.FileSystem

function Assert-FileHash {
    param(
        [Parameter(Mandatory = $true)] [string]$RelativePath,
        [Parameter(Mandatory = $true)] [string]$ExpectedSha256
    )

    $path = Join-Path $projectRoot $RelativePath
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
        throw "Required license file is missing: $RelativePath"
    }
    $actual = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($actual -ne $ExpectedSha256) {
        throw "License text hash mismatch: $RelativePath expected=$ExpectedSha256 actual=$actual"
    }
}

function Get-StreamHash {
    param([Parameter(Mandatory = $true)] [IO.Stream]$Stream)

    $sha = [Security.Cryptography.SHA256]::Create()
    try {
        return ([BitConverter]::ToString($sha.ComputeHash($Stream))).Replace('-', '').ToLowerInvariant()
    } finally {
        $sha.Dispose()
    }
}

function Assert-SameSet {
    param(
        [Parameter(Mandatory = $true)] [string]$Name,
        [Parameter(Mandatory = $true)] [string[]]$Expected,
        [Parameter(Mandatory = $true)] [string[]]$Actual
    )

    $difference = @(Compare-Object ($Expected | Sort-Object -Unique) ($Actual | Sort-Object -Unique))
    if ($difference.Count -gt 0) {
        throw "$Name mismatch: $($difference | ForEach-Object { "$($_.SideIndicator)$($_.InputObject)" } | Join-String -Separator ', ')"
    }
}

Assert-FileHash 'LICENSE' '3972dc9744f6499f0f9b2dbf76696f2ae7ad8af9b23dde66d6af86c9dfb36986'
Assert-FileHash 'licenses\Apache-2.0.txt' 'cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30'
Assert-FileHash 'licenses\BSD-3-Clause-LIBSVM.txt' 'b36ef526c8788900f52e7c3750bfbefe3744e33d434cff91bc822f58b3e6028e'
Assert-FileHash 'licenses\GPL-2.0-Praat.txt' '77c63bae29442b28c1c1351578f126f54668d89f6df86f27327a1da023b9accf'

$noticePath = Join-Path $projectRoot 'NOTICE'
$thirdPartyPath = Join-Path $projectRoot 'THIRD_PARTY_NOTICES.md'
$nativeInventoryPath = Join-Path $projectRoot 'licenses\native-components.json'
$runtimeInventoryPath = Join-Path $projectRoot 'licenses\runtime-components.txt'
$packagerPath = Join-Path $projectRoot 'tools\release\New-LocalDelivery.ps1'
foreach ($path in @($noticePath, $thirdPartyPath, $nativeInventoryPath, $runtimeInventoryPath, $packagerPath)) {
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
        throw "Required distribution control is missing: $path"
    }
}

$notice = Get-Content -LiteralPath $noticePath -Raw -Encoding UTF8
$thirdParty = Get-Content -LiteralPath $thirdPartyPath -Raw -Encoding UTF8
foreach ($marker in @('GPL-3.0-or-later', 'packageLocalDelivery', 'complete corresponding source')) {
    if (-not $notice.Contains($marker)) { throw "NOTICE is missing required marker: $marker" }
}
foreach ($marker in @('Praat 5.0.20', 'GPL-2.0-or-later', 'LIBSVM 3.0', 'Apache-2.0', 'LLVM-exception')) {
    if (-not $thirdParty.Contains($marker)) { throw "Third-party notice is missing required marker: $marker" }
}

$nativeInventory = Get-Content -LiteralPath $nativeInventoryPath -Raw -Encoding UTF8 | ConvertFrom-Json
if ($nativeInventory.schemaVersion -ne 1 -or $nativeInventory.components.Count -lt 3) {
    throw 'Native license inventory schema is invalid.'
}
$declaredLegacyFiles = @($nativeInventory.components.files | ForEach-Object { $_ })
$actualLegacyFiles =
    @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'app\src\main\cpp\libdetecttone\legacy') -File |
        ForEach-Object { "app/src/main/cpp/libdetecttone/legacy/$($_.Name)" })
Assert-SameSet 'Native source license inventory' $declaredLegacyFiles $actualLegacyFiles

$cmake = Get-Content -LiteralPath (Join-Path $projectRoot 'app\src\main\cpp\CMakeLists.txt') -Raw -Encoding UTF8
$cmakeSources =
    @([regex]::Matches($cmake, 'libdetecttone/legacy/[A-Za-z0-9_.]+\.(?:cpp|c)') |
        ForEach-Object { $_.Value })
Assert-SameSet 'CMake GPL source inventory' @($nativeInventory.cmakeSources) $cmakeSources
if ($cmake -notmatch 'target_link_libraries\(yuanyin_audio_jni PRIVATE yuanyin_audio_core\)') {
    throw 'JNI library no longer has the audited direct link to the GPL-covered native core.'
}

$praatHeader = Get-Content -LiteralPath (Join-Path $projectRoot 'app\src\main\cpp\libdetecttone\legacy\NUM2.cpp') -Raw
$praatTransform = Get-Content -LiteralPath (Join-Path $projectRoot 'app\src\main\cpp\libdetecttone\legacy\Sound_to_Pitch.h') -Raw
$libsvmHeader = Get-Content -LiteralPath (Join-Path $projectRoot 'app\src\main\cpp\libdetecttone\legacy\svm.h') -Raw
if ($praatHeader -notmatch 'Copyright \(C\) 1993-2008 David Weenink' -or $praatHeader -notmatch 'either version 2') {
    throw 'Praat copyright or GPL-2.0-or-later notice was removed from NUM2.cpp.'
}
if ($praatTransform -notmatch 'Praat 5\.0\.20') {
    throw 'Praat 5.0.20 transformation provenance was removed.'
}
if ($libsvmHeader -notmatch 'LIBSVM_VERSION 300') {
    throw 'LIBSVM 3.0 provenance marker was removed.'
}

$assetSources = [ordered]@{
    'assets/licenses/LICENSE' = 'LICENSE'
    'assets/licenses/NOTICE' = 'NOTICE'
    'assets/licenses/THIRD_PARTY_NOTICES.md' = 'THIRD_PARTY_NOTICES.md'
    'assets/licenses/third_party/Apache-2.0.txt' = 'licenses\Apache-2.0.txt'
    'assets/licenses/third_party/BSD-3-Clause-LIBSVM.txt' = 'licenses\BSD-3-Clause-LIBSVM.txt'
    'assets/licenses/third_party/GPL-2.0-Praat.txt' = 'licenses\GPL-2.0-Praat.txt'
    'assets/licenses/third_party/native-components.json' = 'licenses\native-components.json'
    'assets/licenses/third_party/runtime-components.txt' = 'licenses\runtime-components.txt'
}
$apkPaths = @(
    'app\build\outputs\apk\debug\app-debug.apk',
    'app\build\outputs\apk\staging\app-staging.apk',
    'app\build\outputs\apk\release\app-release-unsigned.apk'
)
foreach ($relativeApkPath in $apkPaths) {
    $apkPath = Join-Path $projectRoot $relativeApkPath
    if (-not (Test-Path -LiteralPath $apkPath -PathType Leaf)) {
        throw "Expected APK is missing: $relativeApkPath"
    }
    $archive = [IO.Compression.ZipFile]::OpenRead($apkPath)
    try {
        foreach ($entryName in $assetSources.Keys) {
            $entry = $archive.GetEntry($entryName)
            if ($null -eq $entry) { throw "License asset missing from $relativeApkPath`: $entryName" }
            $stream = $entry.Open()
            try {
                $actualHash = Get-StreamHash $stream
            } finally {
                $stream.Dispose()
            }
            $expectedHash =
                (Get-FileHash -LiteralPath (Join-Path $projectRoot $assetSources[$entryName]) -Algorithm SHA256).Hash.ToLowerInvariant()
            if ($actualHash -ne $expectedHash) {
                throw "License asset differs in $relativeApkPath`: $entryName"
            }
        }
    } finally {
        $archive.Dispose()
    }
    Write-Output "VERIFIED distribution notices in $relativeApkPath"
}

Write-Output "VERIFIED distribution license controls: native=$($actualLegacyFiles.Count) runtime-inventory=$((Get-Content $runtimeInventoryPath | Where-Object { $_ -and -not $_.StartsWith('#') }).Count)"
