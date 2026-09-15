[CmdletBinding()]
param(
    [ValidateSet('debug', 'staging', 'release')]
    [string]$Variant = 'debug',
    [string]$OutputDirectory,
    [string]$GitExecutable
)

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
if ([string]::IsNullOrWhiteSpace($OutputDirectory)) {
    $OutputDirectory = Join-Path $projectRoot 'build\local-delivery'
}
if ([string]::IsNullOrWhiteSpace($GitExecutable)) {
    $gitCommand = Get-Command git.exe -ErrorAction SilentlyContinue
    $GitExecutable =
        if ($null -ne $gitCommand) {
            $gitCommand.Source
        } else {
            @('D:\APP\code\Git\cmd\git.exe', 'C:\Program Files\Git\cmd\git.exe') |
                Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } |
                Select-Object -First 1
        }
}
if ([string]::IsNullOrWhiteSpace($GitExecutable) -or -not (Test-Path -LiteralPath $GitExecutable -PathType Leaf)) {
    throw 'A Windows git.exe is required to create an exact-commit source archive.'
}

$gitArguments = @('-C', $projectRoot)
$gitMarker = Join-Path $projectRoot '.git'
if (Test-Path -LiteralPath $gitMarker -PathType Leaf) {
    $gitDirectory = ((Get-Content -LiteralPath $gitMarker -Raw) -replace '^gitdir:\s*', '').Trim()
    if ($gitDirectory -match '^/mnt/([A-Za-z])/(.+)$') {
        $gitDirectory = "$($Matches[1].ToUpperInvariant()):\$($Matches[2].Replace('/', '\'))"
    } elseif (-not [IO.Path]::IsPathRooted($gitDirectory)) {
        $gitDirectory = [IO.Path]::GetFullPath((Join-Path $projectRoot $gitDirectory))
    }
    if (-not (Test-Path -LiteralPath $gitDirectory -PathType Container)) {
        throw "Unable to resolve the Git worktree directory: $gitDirectory"
    }
    $gitArguments = @("--git-dir=$gitDirectory", "--work-tree=$projectRoot")
}

$status = @(& $GitExecutable @gitArguments status --porcelain=v1 --untracked-files=all)
if ($LASTEXITCODE -ne 0) { throw 'Unable to inspect Git status.' }
if ($status.Count -gt 0) {
    throw "Local delivery requires a clean Git worktree so the source archive exactly matches the APK commit."
}

$commit = (& $GitExecutable @gitArguments rev-parse HEAD).Trim()
if ($LASTEXITCODE -ne 0 -or $commit -notmatch '^[0-9a-f]{40}$') { throw 'Unable to resolve the delivery commit.' }
$shortCommit = $commit.Substring(0, 12)
$apkRelativePath =
    switch ($Variant) {
        'debug' { 'app\build\outputs\apk\debug\app-debug.apk' }
        'staging' { 'app\build\outputs\apk\staging\app-staging.apk' }
        'release' { 'app\build\outputs\apk\release\app-release-unsigned.apk' }
    }
$apkPath = Join-Path $projectRoot $apkRelativePath
if (-not (Test-Path -LiteralPath $apkPath -PathType Leaf)) { throw "APK is missing: $apkRelativePath" }

$bundleBaseName = "yuanyin-android-native-0.1.0-$Variant-$shortCommit"
$temporaryRoot = Join-Path ([IO.Path]::GetTempPath()) "$bundleBaseName-$([Guid]::NewGuid().ToString('N'))"
$bundlePath = Join-Path $OutputDirectory "$bundleBaseName.zip"
try {
    New-Item -ItemType Directory -Path $temporaryRoot | Out-Null
    New-Item -ItemType Directory -Force -Path $OutputDirectory | Out-Null
    $apkTarget = Join-Path $temporaryRoot (Split-Path $apkPath -Leaf)
    $sourceArchive = Join-Path $temporaryRoot "$bundleBaseName-source.zip"
    Copy-Item -LiteralPath $apkPath -Destination $apkTarget
    foreach ($name in @('LICENSE', 'NOTICE', 'THIRD_PARTY_NOTICES.md')) {
        Copy-Item -LiteralPath (Join-Path $projectRoot $name) -Destination (Join-Path $temporaryRoot $name)
    }

    & $GitExecutable @gitArguments archive --format=zip "--prefix=$bundleBaseName-source/" "--output=$sourceArchive" HEAD
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $sourceArchive -PathType Leaf)) {
        throw 'Unable to create the corresponding source archive.'
    }

    $manifest = [ordered]@{
        schemaVersion = 1
        applicationId = if ($Variant -eq 'debug') { 'com.yuanyin.children.debug' } elseif ($Variant -eq 'staging') { 'com.yuanyin.children.test' } else { 'com.yuanyin.children' }
        variant = $Variant
        sourceCommit = $commit
        license = 'GPL-3.0-or-later'
        sourceProvision = 'Complete corresponding source accompanies the APK in this bundle.'
        files = @(
            foreach ($path in @($apkTarget, $sourceArchive, (Join-Path $temporaryRoot 'LICENSE'), (Join-Path $temporaryRoot 'NOTICE'), (Join-Path $temporaryRoot 'THIRD_PARTY_NOTICES.md'))) {
                [ordered]@{
                    name = Split-Path $path -Leaf
                    sha256 = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash.ToLowerInvariant()
                    bytes = (Get-Item -LiteralPath $path).Length
                }
            }
        )
    }
    $manifest | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath (Join-Path $temporaryRoot 'manifest.json') -Encoding UTF8
    if (Test-Path -LiteralPath $bundlePath) { Remove-Item -LiteralPath $bundlePath -Force }
    Compress-Archive -Path (Join-Path $temporaryRoot '*') -DestinationPath $bundlePath -CompressionLevel Optimal
    Write-Output "CREATED local GPL delivery bundle: $bundlePath"
    Write-Output "SHA256 $((Get-FileHash -LiteralPath $bundlePath -Algorithm SHA256).Hash.ToLowerInvariant())"
} finally {
    if (Test-Path -LiteralPath $temporaryRoot) {
        $resolved = (Resolve-Path -LiteralPath $temporaryRoot).Path
        $tempBase = [IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd('\')
        if (-not $resolved.StartsWith("$tempBase\yuanyin-android-native-0.1.0-", [StringComparison]::OrdinalIgnoreCase)) {
            throw "Refusing to clean unexpected directory: $resolved"
        }
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
}
