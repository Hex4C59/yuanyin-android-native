[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Serial,
    [Parameter(Mandatory = $true)]
    [string]$InputDirectory,
    [Parameter(Mandatory = $true)]
    [string]$OutputDirectory,
    [string]$WidgetRoot = 'D:\Projects\Applications\Yuanyin-Web\frontend\widget',
    [string]$AndroidSdk = 'D:\APP\code\Android\Sdk'
)

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$inputRoot = (Resolve-Path -LiteralPath $InputDirectory).Path
$outputRoot = [IO.Path]::GetFullPath((Join-Path $projectRoot $OutputDirectory))
$adb = Join-Path $AndroidSdk 'platform-tools\adb.exe'
$d8 = Join-Path $AndroidSdk 'build-tools\36.1.0\d8.bat'
$archive = Join-Path $WidgetRoot 'native-migration\legacy-audio-modules'
$detect = Join-Path $archive 'libdetecttone\current-module-package\libdetecttone'
$hcopy = Join-Path $archive 'hcopyCustom\current-module-package\hcopyCustom'
$build = Join-Path $env:TEMP 'yuanyin-p65-legacy-probe'
$remote = '/data/local/tmp/yuanyin-p65'
$modelRoot = '/sdcard/model_svm'
$createdModelFiles = [Collections.Generic.List[string]]::new()

function Invoke-Checked([scriptblock]$Command, [string]$Failure) {
    & $Command
    if ($LASTEXITCODE -ne 0) { throw $Failure }
}

try {
    if (Test-Path -LiteralPath $build) { Remove-Item -LiteralPath $build -Recurse -Force }
    New-Item -ItemType Directory -Path $build | Out-Null
    New-Item -ItemType Directory -Path $outputRoot -Force | Out-Null
    if ((Get-ChildItem -LiteralPath $outputRoot -Force | Measure-Object).Count -ne 0) {
        throw "Output directory must be empty: $outputRoot"
    }

    $detectJar = Join-Path $detect 'classes.jar'
    $hcopyJar = Join-Path $hcopy 'classes.jar'
    Invoke-Checked {
        javac -source 8 -target 8 -encoding UTF-8 -cp "$detectJar;$hcopyJar" -d $build (Join-Path $projectRoot 'tools\p0\LegacyAudioProbe.java')
    } 'javac failed'
    Invoke-Checked {
        & $d8 --min-api 19 --output (Join-Path $build 'probe.jar') (Join-Path $build 'LegacyAudioProbe.class') $detectJar $hcopyJar
    } 'd8 failed'

    Invoke-Checked { & $adb -s $Serial get-state | Out-Null } "ADB device unavailable: $Serial"
    $abi = (& $adb -s $Serial shell getprop ro.product.cpu.abi).Trim()
    if ($abi -ne 'arm64-v8a') { throw "Legacy matrix requires arm64-v8a, found $abi" }
    Invoke-Checked { & $adb -s $Serial shell "rm -rf $remote; mkdir -p $remote/input $remote/output $modelRoot" } 'Unable to prepare device directories'

    $pushes = @(
        @((Join-Path $build 'probe.jar'), "$remote/probe.jar"),
        @((Join-Path $detect 'jni\arm64-v8a\libmyJNI.so'), "$remote/libmyJNI.so"),
        @((Join-Path $hcopy 'jni\arm64-v8a\libhello-jni.so'), "$remote/libhello-jni.so"),
        @((Join-Path $hcopy 'assets\config-plp'), "$remote/config-plp")
    )
    foreach ($push in $pushes) {
        Invoke-Checked { & $adb -s $Serial push $push[0] $push[1] | Out-Null } "Unable to push $($push[0])"
    }
    foreach ($name in @('rang', 'test.txt', 'test.scale', 'test.scale.model')) {
        $devicePath = "$modelRoot/$name"
        & $adb -s $Serial shell test -e $devicePath
        if ($LASTEXITCODE -ne 0) {
            Invoke-Checked { & $adb -s $Serial push (Join-Path $detect "assets\$name") $devicePath | Out-Null } "Unable to push $name"
            $createdModelFiles.Add($devicePath)
        }
    }
    foreach ($sample in Get-ChildItem -LiteralPath $inputRoot -Filter '*.pcm' | Sort-Object Name) {
        Invoke-Checked { & $adb -s $Serial push $sample.FullName "$remote/input/$($sample.Name)" | Out-Null } "Unable to push $($sample.Name)"
    }

    $rows = [Collections.Generic.List[string]]::new()
    $rows.Add("name`texitCode`tsilence`tpitch`tduration`tstrength`ttone`tplpBytes`tplpSha256")
    foreach ($sample in Get-ChildItem -LiteralPath $inputRoot -Filter '*.pcm' | Sort-Object Name) {
        $name = $sample.BaseName
        $command = "export CLASSPATH=$remote/probe.jar; export LD_LIBRARY_PATH=$remote; cd /sdcard; app_process /system/bin LegacyAudioProbe $remote/input/$($sample.Name) $remote/output/$name.wav $remote/config-plp $remote/output/$name.plp"
        $lines = @(& $adb -s $Serial shell $command 2>&1)
        $exitCode = $LASTEXITCODE
        $values = @{}
        foreach ($line in $lines) {
            if ($line -match '^(silence|pitch|duration|strength|tone|plpBytes)=(.*)$') {
                $values[$matches[1]] = $matches[2].Trim()
            }
        }
        $plpHash = ''
        & $adb -s $Serial shell test -f "$remote/output/$name.plp"
        if ($LASTEXITCODE -eq 0) {
            Invoke-Checked { & $adb -s $Serial pull "$remote/output/$name.plp" (Join-Path $outputRoot "$name.plp") | Out-Null } "Unable to pull $name.plp"
            $plpHash = (Get-FileHash -Algorithm SHA256 -LiteralPath (Join-Path $outputRoot "$name.plp")).Hash.ToLowerInvariant()
        }
        $rows.Add(
            "$name`t$exitCode`t$($values['silence'])`t$($values['pitch'])`t$($values['duration'])`t$($values['strength'])`t$($values['tone'])`t$($values['plpBytes'])`t$plpHash"
        )
    }
    [IO.File]::WriteAllLines((Join-Path $outputRoot 'legacy-results.tsv'), $rows, [Text.UTF8Encoding]::new($false))
    $rows
} finally {
    if (Test-Path -LiteralPath $adb) {
        & $adb -s $Serial shell "rm -rf $remote" 2>$null | Out-Null
        foreach ($devicePath in $createdModelFiles) {
            & $adb -s $Serial shell rm -f $devicePath 2>$null | Out-Null
        }
        if ($createdModelFiles.Count -gt 0) {
            & $adb -s $Serial shell rmdir $modelRoot 2>$null | Out-Null
        }
    }
    if (Test-Path -LiteralPath $build) {
        $resolved = (Resolve-Path -LiteralPath $build).Path
        if ($resolved -ne [IO.Path]::GetFullPath((Join-Path $env:TEMP 'yuanyin-p65-legacy-probe'))) {
            throw "Refusing to clean unexpected directory: $resolved"
        }
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
}
