[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
Add-Type -AssemblyName System.IO.Compression.FileSystem
$sourceExtensions = @(
    '.c',
    '.cmake',
    '.cpp',
    '.gradle',
    '.h',
    '.html',
    '.java',
    '.json',
    '.kts',
    '.kt',
    '.properties',
    '.pro',
    '.toml',
    '.txt',
    '.xml'
)
$forbiddenMarkers = @(
    'qiniuUpfile',
    'com.qiniu',
    'com/qiniu',
    'qiniu.android',
    'qbox.me',
    'qiniup.com',
    'org.apache.cordova',
    'org/apache/cordova',
    'cordova-plugin-',
    'assets/www/',
    'smsVerification',
    'cn.smssdk',
    'cn/smssdk',
    'com.mob',
    'com/mob',
    'wxPayPlus',
    'wxPlus',
    'com.tencent.mm.opensdk',
    'com/tencent/mm/opensdk',
    'WXAPIFactory',
    'com.alipay',
    'com/alipay',
    'cn.jpush',
    'cn/jpush',
    'ACCESS_KEY',
    'API_SECRET',
    'CLIENT_SECRET',
    'ANDROID_APP_SECRET',
    'UPLOAD_TOKEN',
    'ACCESS_TOKEN',
    'PRIVATE_KEY'
)
$credentialAssignment =
    '(?im)\b(?:access_?key|secret_?key|api_?(?:key|secret)|app_?secret|android_app_secret|client_?secret|upload_?token|access_?token|private_?key)\b\s*(?:=|:)\s*["'']([A-Za-z0-9+/_=-]{8,})["'']'

function Test-TextContent {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Text,
        [Parameter(Mandatory = $true)]
        [string]$Location
    )

    foreach ($marker in $forbiddenMarkers) {
        if ($Text.IndexOf($marker, [StringComparison]::OrdinalIgnoreCase) -ge 0) {
            throw "Forbidden legacy provider marker '$marker' found in $Location"
        }
    }
    if ([regex]::IsMatch($Text, $credentialAssignment)) {
        throw "Potential long-lived client credential assignment found in $Location"
    }
}

function Test-ArchiveEntry {
    param(
        [Parameter(Mandatory = $true)]
        [System.IO.Compression.ZipArchiveEntry]$Entry,
        [Parameter(Mandatory = $true)]
        [string]$ApkName
    )

    Test-TextContent -Text $Entry.FullName -Location "$ApkName entry name"
    if ($Entry.Length -eq 0) {
        return
    }

    $stream = $Entry.Open()
    $buffer = New-Object byte[] 65536
    $tail = ''
    try {
        while (($read = $stream.Read($buffer, 0, $buffer.Length)) -gt 0) {
            $chunk = $tail + [Text.Encoding]::ASCII.GetString($buffer, 0, $read)
            Test-TextContent -Text $chunk -Location "$ApkName entry $($Entry.FullName)"
            $tailLength = [Math]::Min(256, $chunk.Length)
            $tail = $chunk.Substring($chunk.Length - $tailLength, $tailLength)
        }
    } finally {
        $stream.Dispose()
    }
}

function Assert-AuditRejects {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Text,
        [Parameter(Mandatory = $true)]
        [string]$ExpectedMessagePrefix
    )

    try {
        Test-TextContent -Text $Text -Location 'internal negative control'
    } catch {
        if ($_.Exception.Message.StartsWith($ExpectedMessagePrefix, [StringComparison]::Ordinal)) {
            return
        }
        throw
    }
    throw "Client secret audit failed to reject its $ExpectedMessagePrefix negative control"
}

Assert-AuditRejects -Text 'qiniuUpfile' -ExpectedMessagePrefix 'Forbidden legacy provider marker'
Assert-AuditRejects -Text 'secretKey = "synthetic-long-lived-value"' -ExpectedMessagePrefix 'Potential long-lived client credential assignment'

$sourceRoots = @(
    (Join-Path $projectRoot 'app\src\main'),
    (Join-Path $projectRoot 'gradle')
)
$sourceFiles = [Collections.Generic.List[System.IO.FileInfo]]::new()
foreach ($root in $sourceRoots) {
    Get-ChildItem -LiteralPath $root -Recurse -File |
        Where-Object { $sourceExtensions -contains $_.Extension } |
        ForEach-Object { $sourceFiles.Add($_) }
}
foreach ($relativePath in @('build.gradle.kts', 'settings.gradle.kts', 'gradle.properties', 'app\build.gradle.kts')) {
    $sourceFiles.Add((Get-Item -LiteralPath (Join-Path $projectRoot $relativePath)))
}
$sourceFiles.Add((Get-Item -LiteralPath (Join-Path $projectRoot 'app\src\main\cpp\CMakeLists.txt')))

$projectPrefix = $projectRoot.TrimEnd([IO.Path]::DirectorySeparatorChar) + [IO.Path]::DirectorySeparatorChar
foreach ($sourceFile in $sourceFiles) {
    $relativePath = $sourceFile.FullName.Substring($projectPrefix.Length)
    Test-TextContent -Text (Get-Content -LiteralPath $sourceFile.FullName -Raw) -Location $relativePath
}

$apkPaths = @(
    'app\build\outputs\apk\debug\app-debug.apk',
    'app\build\outputs\apk\staging\app-staging.apk',
    'app\build\outputs\apk\release\app-release-unsigned.apk'
)
foreach ($relativeApkPath in $apkPaths) {
    $apkPath = Join-Path $projectRoot $relativeApkPath
    if (-not (Test-Path -LiteralPath $apkPath)) {
        throw "Expected APK is missing: $relativeApkPath"
    }
    $archive = [IO.Compression.ZipFile]::OpenRead($apkPath)
    try {
        foreach ($entry in $archive.Entries) {
            Test-ArchiveEntry -Entry $entry -ApkName $relativeApkPath
        }
    } finally {
        $archive.Dispose()
    }
    Write-Output "VERIFIED client secret boundary: $relativeApkPath"
}

Write-Output "VERIFIED client source boundary: $($sourceFiles.Count) files; no legacy provider or long-lived credential markers"
