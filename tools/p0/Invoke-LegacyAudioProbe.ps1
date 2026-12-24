[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Serial,
    [ValidateSet('arm64-v8a', 'x86_64')]
    [string]$Abi = 'arm64-v8a',
    [string]$WidgetRoot = 'D:\Projects\Applications\Yuanyin-Web\frontend\widget',
    [string]$AndroidSdk = 'D:\APP\code\Android\Sdk',
    [string]$PullOutputDirectory
)

$ErrorActionPreference = 'Stop'
$adb = Join-Path $AndroidSdk 'platform-tools\adb.exe'
$d8 = Join-Path $AndroidSdk 'build-tools\36.1.0\d8.bat'
$archive = Join-Path $WidgetRoot 'native-migration\legacy-audio-modules'
$detect = Join-Path $archive 'libdetecttone\current-module-package\libdetecttone'
$hcopy = Join-Path $archive 'hcopyCustom\current-module-package\hcopyCustom'
$build = Join-Path $env:TEMP 'yuanyin-p0-probe-build'
$remote = '/data/local/tmp/yuanyin-p0'
$createdModelFiles = [System.Collections.Generic.List[string]]::new()

function Invoke-Checked([scriptblock]$Command, [string]$Failure) {
    & $Command
    if ($LASTEXITCODE -ne 0) {
        throw $Failure
    }
}

try {
    if (Test-Path -LiteralPath $build) {
        Remove-Item -LiteralPath $build -Recurse -Force
    }
    New-Item -ItemType Directory -Path $build | Out-Null

    $detectJar = Join-Path $detect 'classes.jar'
    $hcopyJar = Join-Path $hcopy 'classes.jar'
    Invoke-Checked {
        javac -source 8 -target 8 -encoding UTF-8 -cp "$detectJar;$hcopyJar" -d $build 'tools\p0\LegacyAudioProbe.java'
    } 'javac failed'
    Invoke-Checked {
        & $d8 --min-api 19 --output (Join-Path $build 'probe.jar') (Join-Path $build 'LegacyAudioProbe.class') $detectJar $hcopyJar
    } 'd8 failed'

    Invoke-Checked { & $adb -s $Serial get-state | Out-Null } "ADB device unavailable: $Serial"
    Invoke-Checked { & $adb -s $Serial shell "rm -rf $remote; mkdir -p $remote /sdcard/model_svm" } 'Unable to prepare device probe directory'

    $pushes = @(
        @((Join-Path $build 'probe.jar'), "$remote/probe.jar"),
        @((Join-Path $detect "jni\$Abi\libmyJNI.so"), "$remote/libmyJNI.so"),
        @((Join-Path $hcopy "jni\$Abi\libhello-jni.so"), "$remote/libhello-jni.so"),
        @((Join-Path $detect 'assets\test.pcm'), "$remote/test.pcm"),
        @((Join-Path $hcopy 'assets\config-plp'), "$remote/config-plp")
    )
    foreach ($push in $pushes) {
        Invoke-Checked { & $adb -s $Serial push $push[0] $push[1] | Out-Null } "Unable to push $($push[0])"
    }

    foreach ($name in @('rang', 'test.txt', 'test.scale', 'test.scale.model')) {
        $devicePath = "/sdcard/model_svm/$name"
        & $adb -s $Serial shell test -e $devicePath
        if ($LASTEXITCODE -ne 0) {
            Invoke-Checked { & $adb -s $Serial push (Join-Path $detect "assets\$name") $devicePath | Out-Null } "Unable to push $name"
            $createdModelFiles.Add($devicePath)
        }
    }

    Invoke-Checked {
        & $adb -s $Serial shell "export CLASSPATH=$remote/probe.jar; export LD_LIBRARY_PATH=$remote; app_process /system/bin LegacyAudioProbe $remote/test.pcm $remote/test.wav $remote/config-plp $remote/test.plp"
    } 'Legacy audio probe failed'
    Invoke-Checked {
        & $adb -s $Serial shell "sha256sum $remote/test.pcm $remote/test.wav $remote/test.plp $remote/libmyJNI.so $remote/libhello-jni.so"
    } 'Unable to hash probe outputs'
    if ($PullOutputDirectory) {
        New-Item -ItemType Directory -Path $PullOutputDirectory -Force | Out-Null
        Invoke-Checked {
            & $adb -s $Serial pull "$remote/test.wav" (Join-Path $PullOutputDirectory 'legacy-test.wav') | Out-Null
        } 'Unable to pull legacy WAV output'
        Invoke-Checked {
            & $adb -s $Serial pull "$remote/test.plp" (Join-Path $PullOutputDirectory 'legacy-test.plp') | Out-Null
        } 'Unable to pull legacy PLP output'
    }
}
finally {
    if (Test-Path -LiteralPath $adb) {
        & $adb -s $Serial shell "rm -rf $remote" 2>$null | Out-Null
        foreach ($devicePath in $createdModelFiles) {
            & $adb -s $Serial shell rm -f $devicePath 2>$null | Out-Null
        }
        if ($createdModelFiles.Count -gt 0) {
            & $adb -s $Serial shell rmdir /sdcard/model_svm 2>$null | Out-Null
        }
    }
    if (Test-Path -LiteralPath $build) {
        Remove-Item -LiteralPath $build -Recurse -Force
    }
}
