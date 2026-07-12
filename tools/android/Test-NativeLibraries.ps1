[CmdletBinding()]
param(
    [string]$AndroidSdk = 'D:\APP\code\Android\Sdk',
    [string]$NdkVersion = '28.2.13676358'
)

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$readelf = Join-Path $AndroidSdk "ndk\$NdkVersion\toolchains\llvm\prebuilt\windows-x86_64\bin\llvm-readelf.exe"
$buildFile = Join-Path $projectRoot 'app\build.gradle.kts'
$temporaryRoot = Join-Path ([IO.Path]::GetTempPath()) "yuanyin-native-audit-$([Guid]::NewGuid().ToString('N'))"

if (-not (Test-Path -LiteralPath $readelf)) {
    throw "Required readelf is missing: $readelf"
}
if ((Get-Content -LiteralPath $buildFile -Raw) -notmatch "ndkVersion\s*=\s*`"$([regex]::Escape($NdkVersion))`"") {
    throw "Android build does not pin NDK $NdkVersion"
}

$libraryNames = @(
    'libandroidx.graphics.path.so',
    'libyuanyin_audio_core.so',
    'libyuanyin_audio_jni.so'
)
$systemDependencies = @('libc.so', 'libdl.so', 'libm.so')
$variantAbis = @{
    debug = @('arm64-v8a', 'x86_64')
    staging = @('arm64-v8a', 'x86_64')
    release = @('arm64-v8a')
}
$apkPaths = @{
    debug = Join-Path $projectRoot 'app\build\outputs\apk\debug\app-debug.apk'
    staging = Join-Path $projectRoot 'app\build\outputs\apk\staging\app-staging.apk'
    release = Join-Path $projectRoot 'app\build\outputs\apk\release\app-release-unsigned.apk'
}

Add-Type -AssemblyName System.IO.Compression.FileSystem

function Test-Library([string]$Path, [string]$Abi, [string]$Name) {
    $header = (& $readelf -h $Path) -join "`n"
    if ($LASTEXITCODE -ne 0 -or $header -notmatch 'Class:\s+ELF64') {
        throw "Native library is not ELF64: $Abi/$Name"
    }
    $expectedMachine = if ($Abi -eq 'arm64-v8a') { 'AArch64' } else { 'Advanced Micro Devices X86-64' }
    if ($header -notmatch "Machine:\s+$([regex]::Escape($expectedMachine))") {
        throw "Native library machine mismatch: $Abi/$Name"
    }

    $segments = & $readelf -lW $Path | Where-Object { $_ -match '^\s*LOAD\s+' }
    if ($LASTEXITCODE -ne 0 -or $segments.Count -eq 0) {
        throw "Unable to inspect ELF LOAD segments: $Abi/$Name"
    }
    foreach ($segment in $segments) {
        $match = [regex]::Match($segment, '(0x[0-9a-fA-F]+)\s*$')
        if (-not $match.Success -or [Convert]::ToInt64($match.Groups[1].Value.Substring(2), 16) -lt 0x4000) {
            throw "ELF LOAD segment is not 16 KB aligned: $Abi/$Name $segment"
        }
    }

    $allowed = [Collections.Generic.HashSet[string]]::new([string[]]$systemDependencies)
    if ($Name -eq 'libyuanyin_audio_jni.so') {
        $null = $allowed.Add('libyuanyin_audio_core.so')
    }
    $dependencies =
        & $readelf -dW $Path |
            ForEach-Object {
                $match = [regex]::Match($_, '\(NEEDED\).*\[(.+)\]')
                if ($match.Success) { $match.Groups[1].Value }
            }
    if ($LASTEXITCODE -ne 0) {
        throw "Unable to inspect ELF dependencies: $Abi/$Name"
    }
    $unexpected = @($dependencies | Where-Object { -not $allowed.Contains($_) })
    if ($unexpected.Count -gt 0) {
        throw "Unexpected ELF dependency in $Abi/$Name`: $($unexpected -join ',')"
    }
}

try {
    New-Item -ItemType Directory -Path $temporaryRoot | Out-Null
    foreach ($variant in @('debug', 'staging', 'release')) {
        $apk = $apkPaths[$variant]
        if (-not (Test-Path -LiteralPath $apk)) {
            throw "APK is missing: $apk"
        }
        $expected =
            @(
                foreach ($abi in $variantAbis[$variant]) {
                    foreach ($name in $libraryNames) { "lib/$abi/$name" }
                }
            ) | Sort-Object
        $archive = [IO.Compression.ZipFile]::OpenRead($apk)
        try {
            $entries = @($archive.Entries | Where-Object { $_.FullName -match '^lib/.+\.so$' })
            $actual = @($entries.FullName | Sort-Object)
            if (Compare-Object $expected $actual) {
                throw "Unexpected native library set in $variant APK: expected=$($expected -join ',') actual=$($actual -join ',')"
            }
            foreach ($entry in $entries) {
                if ($entry.Name -match 'hello-jni|myJNI|mp3lame|jcore|libsec') {
                    throw "Legacy native library is forbidden: $($entry.FullName)"
                }
                $parts = $entry.FullName.Split('/')
                $abi = $parts[1]
                $target = Join-Path $temporaryRoot "$variant-$abi-$($entry.Name)"
                [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
                Test-Library $target $abi $entry.Name
            }
        } finally {
            $archive.Dispose()
        }
        Write-Output "VERIFIED native APK $variant`: abi=$($variantAbis[$variant] -join ',') libs=$($libraryNames -join ',') elf-align=0x4000"
    }
} finally {
    if (Test-Path -LiteralPath $temporaryRoot) {
        $resolved = (Resolve-Path -LiteralPath $temporaryRoot).Path
        $tempBase = [IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd('\')
        if (-not $resolved.StartsWith("$tempBase\yuanyin-native-audit-", [StringComparison]::OrdinalIgnoreCase)) {
            throw "Refusing to clean unexpected directory: $resolved"
        }
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
}
