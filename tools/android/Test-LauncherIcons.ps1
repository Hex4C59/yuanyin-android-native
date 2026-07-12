[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$resourceRoot = Join-Path $projectRoot 'app\src\main\res'
$androidNamespace = 'http://schemas.android.com/apk/res/android'
$androidHome = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { 'D:\APP\code\Android\Sdk' }
$buildTools =
    Get-ChildItem -LiteralPath (Join-Path $androidHome 'build-tools') -Directory |
        Sort-Object { [version]$_.Name } -Descending |
        Select-Object -First 1
if (-not $buildTools) {
    throw "No Android build-tools installation found under $androidHome"
}
$aapt = Join-Path $buildTools.FullName 'aapt.exe'
if (-not (Test-Path -LiteralPath $aapt)) {
    throw "Required Android tool is missing: $aapt"
}

$expected = @(
    [pscustomobject]@{
        SourcePath = 'drawable-mdpi\ic_launcher.png'
        BadgingDensity = 160
        Width = 72
        Height = 72
        Sha256 = '327A38111CC691A15F6191390A95F31B90F98C005DA999AD1B79C019377C2069'
    },
    [pscustomobject]@{
        SourcePath = 'drawable-hdpi\ic_launcher.png'
        BadgingDensity = 240
        Width = 96
        Height = 96
        Sha256 = '8AD005BC90A95CE3A01CE02DB424108A5C169CF8504398F4415D4ABE5E4B4C55'
    },
    [pscustomobject]@{
        SourcePath = 'drawable-xhdpi\ic_launcher.png'
        BadgingDensity = 320
        Width = 114
        Height = 114
        Sha256 = '86DEA8276CFB3667DAB71E7B16587FAD3CC4EE63C89E123F6B393E6D4FD04D96'
    },
    [pscustomobject]@{
        SourcePath = 'drawable-xxhdpi\ic_launcher.png'
        BadgingDensity = 480
        Width = 144
        Height = 144
        Sha256 = 'F09ACE69DC269F786D32BE0A63DC59D7D985F247A9C49D277425323AACC5FA50'
    }
)

Add-Type -AssemblyName System.Drawing
Add-Type -AssemblyName System.IO.Compression.FileSystem

function Get-Sha256Hex {
    param(
        [Parameter(Mandatory = $true)]
        [System.IO.Stream]$Stream
    )

    $sha256 = [System.Security.Cryptography.SHA256]::Create()
    try {
        return [BitConverter]::ToString($sha256.ComputeHash($Stream)).Replace('-', '')
    } finally {
        $sha256.Dispose()
    }
}

function Get-PixelSha256Hex {
    param(
        [Parameter(Mandatory = $true)]
        [System.IO.Stream]$Stream,
        [Parameter(Mandatory = $true)]
        [int]$ExpectedWidth,
        [Parameter(Mandatory = $true)]
        [int]$ExpectedHeight
    )

    if ($Stream.CanSeek) {
        $Stream.Position = 0
    }
    $bitmap = [System.Drawing.Bitmap]::FromStream($Stream)
    try {
        if ($bitmap.Width -ne $ExpectedWidth -or $bitmap.Height -ne $ExpectedHeight) {
            throw "Decoded launcher dimensions are $($bitmap.Width)x$($bitmap.Height); expected ${ExpectedWidth}x${ExpectedHeight}"
        }
        $pixelStream = New-Object System.IO.MemoryStream
        $writer = New-Object System.IO.BinaryWriter($pixelStream)
        try {
            for ($y = 0; $y -lt $bitmap.Height; $y++) {
                for ($x = 0; $x -lt $bitmap.Width; $x++) {
                    $writer.Write([int]$bitmap.GetPixel($x, $y).ToArgb())
                }
            }
            $writer.Flush()
            $pixelStream.Position = 0
            return Get-Sha256Hex -Stream $pixelStream
        } finally {
            $writer.Dispose()
            $pixelStream.Dispose()
        }
    } finally {
        $bitmap.Dispose()
    }
}

$actualResources =
    Get-ChildItem -LiteralPath $resourceRoot -Recurse -File |
        Where-Object { $_.Name -like 'ic_launcher*' }
$expectedSourcePaths = $expected.SourcePath | Sort-Object
$resourcePrefix = $resourceRoot.TrimEnd([System.IO.Path]::DirectorySeparatorChar) + [System.IO.Path]::DirectorySeparatorChar
$actualSourcePaths =
    $actualResources |
        ForEach-Object { $_.FullName.Substring($resourcePrefix.Length) } |
        Sort-Object
if (Compare-Object $expectedSourcePaths $actualSourcePaths) {
    throw "Launcher resource set differs from the four approved legacy PNG files: $($actualSourcePaths -join ', ')"
}

foreach ($icon in $expected) {
    $path = Join-Path $resourceRoot $icon.SourcePath
    $fileStream = [System.IO.File]::OpenRead($path)
    try {
        $hash = Get-Sha256Hex -Stream $fileStream
    } finally {
        $fileStream.Dispose()
    }
    if ($hash -ne $icon.Sha256) {
        throw "Launcher hash mismatch for $($icon.SourcePath): $hash"
    }
    $fileStream = [System.IO.File]::OpenRead($path)
    try {
        $pixelHash = Get-PixelSha256Hex -Stream $fileStream -ExpectedWidth $icon.Width -ExpectedHeight $icon.Height
    } finally {
        $fileStream.Dispose()
    }
    $icon | Add-Member -NotePropertyName PixelSha256 -NotePropertyValue $pixelHash
}

[xml]$manifest = Get-Content -LiteralPath (Join-Path $projectRoot 'app\src\main\AndroidManifest.xml') -Raw
$application = $manifest.manifest.application
if ($application.GetAttribute('icon', $androidNamespace) -ne '@drawable/ic_launcher') {
    throw 'AndroidManifest.xml must use the approved traditional @drawable/ic_launcher resource.'
}
if ($application.GetAttribute('roundIcon', $androidNamespace)) {
    throw 'The source APK has no separate roundIcon; do not invent one for the migration.'
}

$apkPaths = [System.Collections.Generic.List[string]]@(
    'app\build\outputs\apk\debug\app-debug.apk',
    'app\build\outputs\apk\staging\app-staging.apk'
)
$releaseApks = Get-ChildItem -LiteralPath (Join-Path $projectRoot 'app\build\outputs\apk\release') -Filter 'app-release*.apk'
if ($releaseApks.Count -ne 1) {
    throw "Expected exactly one Release APK, found $($releaseApks.Count)."
}
$apkPaths.Add("app\build\outputs\apk\release\$($releaseApks[0].Name)")
foreach ($relativeApkPath in $apkPaths) {
    $apkPath = Join-Path $projectRoot $relativeApkPath
    if (-not (Test-Path -LiteralPath $apkPath)) {
        throw "Expected APK is missing: $relativeApkPath"
    }
    $badging = (& $aapt dump badging $apkPath) -join "`n"
    if ($LASTEXITCODE -ne 0) {
        throw "aapt failed for $relativeApkPath"
    }
    $archive = [System.IO.Compression.ZipFile]::OpenRead($apkPath)
    try {
        foreach ($icon in $expected) {
            $iconMatch =
                [regex]::Match(
                    $badging,
                    "application-icon-$($icon.BadgingDensity):'([^']+)'"
                )
            if (-not $iconMatch.Success) {
                throw "aapt did not report density $($icon.BadgingDensity) for $relativeApkPath"
            }
            $archivePath = $iconMatch.Groups[1].Value
            $entry = $archive.GetEntry($archivePath)
            if ($null -eq $entry) {
                throw "Packaged launcher is missing from ${relativeApkPath}: $archivePath"
            }
            $entryStream = $entry.Open()
            $content = New-Object System.IO.MemoryStream
            try {
                $entryStream.CopyTo($content)
            } finally {
                $entryStream.Dispose()
            }
            try {
                $content.Position = 0
                $hash = Get-Sha256Hex -Stream $content
                if ($relativeApkPath -notlike '*\release\*' -and $hash -ne $icon.Sha256) {
                    throw "Packaged launcher byte hash mismatch in ${relativeApkPath}: $archivePath"
                }
                $content.Position = 0
                $pixelHash = Get-PixelSha256Hex -Stream $content -ExpectedWidth $icon.Width -ExpectedHeight $icon.Height
                if ($pixelHash -ne $icon.PixelSha256) {
                    throw "Packaged launcher pixel hash mismatch in ${relativeApkPath}: $archivePath"
                }
            } finally {
                $content.Dispose()
            }
        }
    } finally {
        $archive.Dispose()
    }
    Write-Host "VERIFIED launcher APK $relativeApkPath"
}

Write-Host 'VERIFIED launcher source: legacy drawable PNGs, four densities, no adaptive or round icon'
