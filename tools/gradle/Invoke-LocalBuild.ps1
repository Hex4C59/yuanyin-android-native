[CmdletBinding()]
param(
    [string[]]$Tasks = @('quickCheck'),
    [switch]$NoDaemon
)

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$androidHome = 'D:\APP\code\Android\Sdk'
$gradleUserHome = 'D:\APP\code\Android\Gradle'
$javaHome = 'D:\APP\base\Java\Eclipse Adoptium\jdk-17.0.19.10-hotspot'

foreach ($requiredPath in @($androidHome, $gradleUserHome, $javaHome)) {
    if (-not (Test-Path -LiteralPath $requiredPath)) {
        throw "Required build path is missing: $requiredPath"
    }
}

$env:ANDROID_HOME = $androidHome
$env:ANDROID_SDK_ROOT = $androidHome
$env:GRADLE_USER_HOME = $gradleUserHome
$env:JAVA_HOME = $javaHome

$gradleArguments = @()
if ($NoDaemon) {
    $gradleArguments += '--no-daemon'
}

& (Join-Path $projectRoot 'gradlew.bat') @gradleArguments @Tasks
exit $LASTEXITCODE
