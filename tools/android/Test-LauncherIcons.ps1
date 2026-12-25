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

$expectedSources = @(
    [pscustomobject]@{
        ResourcePath = 'drawable\ic_launcher_background.xml'
        Sha256 = '9268600F8580FC0409490DC406BC229D54B42B853978CCB36DF797C50A9F1037'
    },
    [pscustomobject]@{
        ResourcePath = 'drawable\ic_launcher_foreground.xml'
        Sha256 = '38A1183FF30799820B1A700A7C389B14F2979AA03FCC6FBC7413ACBC9C24FA1E'
    },
    [pscustomobject]@{
        ResourcePath = 'mipmap-anydpi\ic_launcher.xml'
        Sha256 = '6D0988175971F41BDC83EADB144AF3D84C40052FA125E90EDBE7D89227BE4B25'
    },
    [pscustomobject]@{
        ResourcePath = 'mipmap-anydpi\ic_launcher_round.xml'
        Sha256 = '6D0988175971F41BDC83EADB144AF3D84C40052FA125E90EDBE7D89227BE4B25'
    }
)

$expectedApkResources = @(
    [pscustomobject]@{
        Name = 'drawable/ic_launcher_background'
        PackagedSha256 = '8BD504026F4884763BE1F4ECCF571D539172003D07D644C5256E846DF268DAA4'
    },
    [pscustomobject]@{
        Name = 'drawable/ic_launcher_foreground'
        PackagedSha256 = '01532C543204389E8733FE06912AF0074FA355B8E754DC4B7CF59340F026FB83'
    },
    [pscustomobject]@{
        Name = 'mipmap/ic_launcher'
        PackagedSha256 = '2FEA1DA6FE8CD33D67BAE5C0B6003BF368DE2132A966599E03BD53BA44BF2538'
    },
    [pscustomobject]@{
        Name = 'mipmap/ic_launcher_round'
        PackagedSha256 = '2FEA1DA6FE8CD33D67BAE5C0B6003BF368DE2132A966599E03BD53BA44BF2538'
    }
)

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

function Get-FileSha256Hex {
    param(
        [Parameter(Mandatory = $true)]
        [string]$LiteralPath
    )

    $stream = [System.IO.File]::OpenRead($LiteralPath)
    try {
        return Get-Sha256Hex -Stream $stream
    } finally {
        $stream.Dispose()
    }
}

function Assert-AdaptiveIconXml {
    param(
        [Parameter(Mandatory = $true)]
        [string]$LiteralPath
    )

    [xml]$xml = Get-Content -LiteralPath $LiteralPath -Raw -Encoding UTF8
    $root = $xml.DocumentElement
    if ($root.LocalName -ne 'adaptive-icon') {
        throw "Launcher icon XML must use adaptive-icon root: $LiteralPath"
    }
    $expectedChildren = @{
        background = '@drawable/ic_launcher_background'
        foreground = '@drawable/ic_launcher_foreground'
        monochrome = '@drawable/ic_launcher_foreground'
    }
    foreach ($childName in $expectedChildren.Keys) {
        $children = @($root.ChildNodes | Where-Object { $_.NodeType -eq [System.Xml.XmlNodeType]::Element -and $_.LocalName -eq $childName })
        if ($children.Count -ne 1) {
            throw "Adaptive launcher must contain exactly one $childName element: $LiteralPath"
        }
        if ($children[0].GetAttribute('drawable', $androidNamespace) -ne $expectedChildren[$childName]) {
            throw "Adaptive launcher $childName drawable reference is invalid: $LiteralPath"
        }
    }
    $elementChildren = @($root.ChildNodes | Where-Object { $_.NodeType -eq [System.Xml.XmlNodeType]::Element })
    if ($elementChildren.Count -ne $expectedChildren.Count) {
        throw "Adaptive launcher contains unexpected elements: $LiteralPath"
    }
}

function Assert-VectorXml {
    param(
        [Parameter(Mandatory = $true)]
        [string]$LiteralPath
    )

    [xml]$xml = Get-Content -LiteralPath $LiteralPath -Raw -Encoding UTF8
    $root = $xml.DocumentElement
    if ($root.LocalName -ne 'vector') {
        throw "Launcher drawable XML must use vector root: $LiteralPath"
    }
    foreach ($dimension in @('width', 'height')) {
        if ($root.GetAttribute($dimension, $androidNamespace) -ne '108dp') {
            throw "Launcher vector $dimension must be 108dp: $LiteralPath"
        }
    }
    foreach ($viewport in @('viewportWidth', 'viewportHeight')) {
        if ($root.GetAttribute($viewport, $androidNamespace) -ne '108') {
            throw "Launcher vector $viewport must be 108: $LiteralPath"
        }
    }
}

$actualResources =
    @(Get-ChildItem -LiteralPath $resourceRoot -Recurse -File |
        Where-Object { $_.Name -like 'ic_launcher*' })
$expectedSourcePaths = @($expectedSources | ForEach-Object { $_.ResourcePath } | Sort-Object)
$resourcePrefix = $resourceRoot.TrimEnd([System.IO.Path]::DirectorySeparatorChar) + [System.IO.Path]::DirectorySeparatorChar
$actualSourcePaths =
    @($actualResources |
        ForEach-Object { $_.FullName.Substring($resourcePrefix.Length) } |
        Sort-Object)
if (@(Compare-Object $expectedSourcePaths $actualSourcePaths).Count -ne 0) {
    throw "Launcher resource set differs from the approved adaptive vector assets: $($actualSourcePaths -join ', ')"
}

foreach ($source in $expectedSources) {
    $path = Join-Path $resourceRoot $source.ResourcePath
    $hash = Get-FileSha256Hex -LiteralPath $path
    if ($hash -ne $source.Sha256) {
        throw "Launcher hash mismatch for $($source.ResourcePath): $hash"
    }
}

Assert-AdaptiveIconXml -LiteralPath (Join-Path $resourceRoot 'mipmap-anydpi\ic_launcher.xml')
Assert-AdaptiveIconXml -LiteralPath (Join-Path $resourceRoot 'mipmap-anydpi\ic_launcher_round.xml')
Assert-VectorXml -LiteralPath (Join-Path $resourceRoot 'drawable\ic_launcher_background.xml')
Assert-VectorXml -LiteralPath (Join-Path $resourceRoot 'drawable\ic_launcher_foreground.xml')

[xml]$manifest = Get-Content -LiteralPath (Join-Path $projectRoot 'app\src\main\AndroidManifest.xml') -Raw -Encoding UTF8
$application = $manifest.manifest.application
if ($application.GetAttribute('icon', $androidNamespace) -ne '@mipmap/ic_launcher') {
    throw 'AndroidManifest.xml must use the approved @mipmap/ic_launcher adaptive icon.'
}
if ($application.GetAttribute('roundIcon', $androidNamespace) -ne '@mipmap/ic_launcher_round') {
    throw 'AndroidManifest.xml must use the approved @mipmap/ic_launcher_round adaptive icon.'
}

$apkPaths = [System.Collections.Generic.List[string]]@(
    'app\build\outputs\apk\debug\app-debug.apk',
    'app\build\outputs\apk\staging\app-staging.apk'
)
$releaseApks = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'app\build\outputs\apk\release') -Filter 'app-release*.apk')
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
        throw "aapt badging failed for $relativeApkPath"
    }

    $resourceDumpLines = @(& $aapt dump --values resources $apkPath)
    if ($LASTEXITCODE -ne 0) {
        throw "aapt resource dump failed for $relativeApkPath"
    }
    $resources = @()
    for ($i = 0; $i -lt $resourceDumpLines.Count; $i++) {
        if ($resourceDumpLines[$i] -match '^\s+resource (0x[0-9a-fA-F]+) [^:]+:([^:\s]+):\s+t=0x03') {
            $resourceId = $Matches[1]
            $resourceName = $Matches[2]
            if ($resourceName -match 'ic_launcher') {
                $entryPath = $null
                if ($i + 1 -lt $resourceDumpLines.Count -and $resourceDumpLines[$i + 1] -match '"([^"]+)"') {
                    $entryPath = $Matches[1]
                }
                $resources += [pscustomobject]@{
                    Id = $resourceId
                    Name = $resourceName
                    EntryPath = $entryPath
                }
            }
        }
    }

    if ($resources.Count -ne $expectedApkResources.Count) {
        throw "Packaged launcher resource count mismatch in ${relativeApkPath}: expected $($expectedApkResources.Count), found $($resources.Count)"
    }
    foreach ($expected in $expectedApkResources) {
        $matching = @($resources | Where-Object { $_.Name -eq $expected.Name })
        if ($matching.Count -ne 1) {
            throw "Expected exactly one packaged launcher resource $($expected.Name) in ${relativeApkPath}, found $($matching.Count)"
        }
        if (-not $matching[0].EntryPath) {
            throw "Packaged launcher resource has no file entry in ${relativeApkPath}: $($expected.Name)"
        }
    }

    $archive = [System.IO.Compression.ZipFile]::OpenRead($apkPath)
    try {
        foreach ($expected in $expectedApkResources) {
            $resource = @($resources | Where-Object { $_.Name -eq $expected.Name })[0]
            $entry = $archive.GetEntry($resource.EntryPath)
            if ($null -eq $entry) {
                throw "Packaged launcher is missing from ${relativeApkPath}: $($resource.EntryPath)"
            }
            $entryStream = $entry.Open()
            try {
                $hash = Get-Sha256Hex -Stream $entryStream
            } finally {
                $entryStream.Dispose()
            }
            if ($hash -ne $expected.PackagedSha256) {
                throw "Packaged launcher hash mismatch in ${relativeApkPath}: $($resource.EntryPath)"
            }
        }
    } finally {
        $archive.Dispose()
    }

    $launcherResource = @($resources | Where-Object { $_.Name -eq 'mipmap/ic_launcher' })[0]
    $roundResource = @($resources | Where-Object { $_.Name -eq 'mipmap/ic_launcher_round' })[0]
    $applicationMatch = [regex]::Match($badging, "(?m)^application:.* icon='([^']+)'")
    if (-not $applicationMatch.Success) {
        throw "aapt badging did not report the application icon for $relativeApkPath"
    }
    if ($applicationMatch.Groups[1].Value -ne $launcherResource.EntryPath) {
        throw "Packaged application icon mismatch in ${relativeApkPath}: $($applicationMatch.Groups[1].Value)"
    }
    $densityMatches = [regex]::Matches($badging, "application-icon-\d+:'([^']+)'")
    if ($densityMatches.Count -eq 0) {
        throw "aapt badging did not report launcher icon densities for $relativeApkPath"
    }
    foreach ($densityMatch in $densityMatches) {
        if ($densityMatch.Groups[1].Value -ne $launcherResource.EntryPath) {
            throw "Packaged launcher density mismatch in ${relativeApkPath}: $($densityMatch.Groups[1].Value)"
        }
    }

    $manifestTree = (& $aapt dump xmltree $apkPath AndroidManifest.xml) -join "`n"
    if ($LASTEXITCODE -ne 0) {
        throw "aapt manifest dump failed for $relativeApkPath"
    }
    $launcherId = $launcherResource.Id.ToLowerInvariant()
    $roundId = $roundResource.Id.ToLowerInvariant()
    if ($manifestTree -notmatch ('android:icon\(0x01010002\)=@' + [regex]::Escape($launcherId))) {
        throw "Packaged manifest icon reference mismatch in $relativeApkPath"
    }
    if ($manifestTree -notmatch ('android:roundIcon\(0x0101052c\)=@' + [regex]::Escape($roundId))) {
        throw "Packaged manifest roundIcon reference mismatch in $relativeApkPath"
    }

    Write-Host "VERIFIED launcher APK $relativeApkPath"
}

Write-Host 'VERIFIED launcher source: approved Theme 1 adaptive vector assets, four XML files, icon and roundIcon'
