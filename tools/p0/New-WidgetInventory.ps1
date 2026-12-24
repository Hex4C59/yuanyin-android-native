[CmdletBinding()]
param(
    [string]$WidgetRoot = 'D:\Projects\Applications\Yuanyin-Web\frontend\widget',
    [string]$OutputPath = 'evidence\p0\widget-inventory.json'
)

$ErrorActionPreference = 'Stop'
$WidgetRoot = (Resolve-Path -LiteralPath $WidgetRoot).Path
$output = [System.IO.Path]::GetFullPath((Join-Path (Get-Location) $OutputPath))
$outputDirectory = Split-Path -Parent $output
New-Item -ItemType Directory -Path $outputDirectory -Force | Out-Null

$htmlFiles = @(Get-ChildItem (Join-Path $WidgetRoot 'html') -Recurse -File -Filter *.html)
$scriptFiles = @(Get-ChildItem (Join-Path $WidgetRoot 'script') -Recurse -File -Filter *.js)
$sourceFiles = @((Get-Item (Join-Path $WidgetRoot 'index.html'))) + $htmlFiles + $scriptFiles

function Get-RelativePath([string]$Path) {
    return $Path.Substring($WidgetRoot.Length + 1).Replace('\', '/')
}

$requiredModules = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::Ordinal)
$nativeApiMethods = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::Ordinal)
$stageFiles = [System.Collections.Generic.List[string]]::new()
$navigation = [System.Collections.Generic.List[object]]::new()
$ajaxFiles = [System.Collections.Generic.List[string]]::new()

foreach ($file in $sourceFiles) {
    $content = Get-Content -LiteralPath $file.FullName -Raw
    $relative = Get-RelativePath $file.FullName

    if ($content -match 'stageEnName') {
        $stageFiles.Add($relative)
    }
    if ($content -match 'api\.ajax') {
        $ajaxFiles.Add($relative)
    }
    foreach ($match in [regex]::Matches($content, 'api\.require\s*\(\s*[''"](?<name>[^''"]+)')) {
        [void]$requiredModules.Add($match.Groups['name'].Value)
    }
    foreach ($match in [regex]::Matches($content, '(?<!\$)api\.(?<name>[A-Za-z_][A-Za-z0-9_]*)')) {
        [void]$nativeApiMethods.Add($match.Groups['name'].Value)
    }
    foreach ($match in [regex]::Matches($content, 'url\s*:\s*[''"](?<url>[^''"]+\.html)')) {
        $navigation.Add([pscustomobject][ordered]@{ source = $relative; target = $match.Groups['url'].Value })
    }
}

[xml]$config = Get-Content -LiteralPath (Join-Path $WidgetRoot 'config.xml') -Raw
$features = @($config.widget.feature | ForEach-Object {
    [ordered]@{
        name = [string]$_.name
        parameterNames = @($_.param | ForEach-Object { [string]$_.name })
    }
})

$project = Get-Content -LiteralPath (Join-Path $WidgetRoot '.yonstudio\.project') -Raw | ConvertFrom-Json
$gitHead = (& git -C $WidgetRoot rev-parse HEAD).Trim()

$inventory = [ordered]@{
    schemaVersion = 1
    source = [ordered]@{
        root = $WidgetRoot
        gitHead = $gitHead
        packageName = $project.packagename
        appId = $project.appid
        appType = $project.apptype
        hashes = [ordered]@{
            configXmlSha256 = (Get-FileHash (Join-Path $WidgetRoot 'config.xml') -Algorithm SHA256).Hash.ToLowerInvariant()
            projectSha256 = (Get-FileHash (Join-Path $WidgetRoot '.yonstudio\.project') -Algorithm SHA256).Hash.ToLowerInvariant()
            indexSha256 = (Get-FileHash (Join-Path $WidgetRoot 'index.html') -Algorithm SHA256).Hash.ToLowerInvariant()
        }
    }
    pages = @($htmlFiles | ForEach-Object { Get-RelativePath $_.FullName } | Sort-Object)
    scripts = @($scriptFiles | ForEach-Object { Get-RelativePath $_.FullName } | Sort-Object)
    trainingTemplates = @(Get-ChildItem (Join-Path $WidgetRoot 'html\training\templates') -Directory | Select-Object -ExpandProperty Name | Sort-Object)
    evaluationTemplates = @(Get-ChildItem (Join-Path $WidgetRoot 'html\evaluation\templates') -Directory | Select-Object -ExpandProperty Name | Sort-Object)
    stageRoutingFiles = @($stageFiles | Sort-Object -Unique)
    navigationReferences = @($navigation | Sort-Object source, target -Unique)
    ajaxFiles = @($ajaxFiles | Sort-Object -Unique)
    nativeApiMethods = @($nativeApiMethods | Sort-Object)
    requiredModules = @($requiredModules | Sort-Object)
    configuredFeatures = $features
    permissions = @($config.widget.permission | ForEach-Object { [string]$_.name })
    preferences = @($config.widget.preference | ForEach-Object {
        [ordered]@{ name = [string]$_.name; value = [string]$_.value }
    })
}

$inventory | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $output -Encoding utf8
Write-Output "WIDGET_INVENTORY=$output"
Write-Output "PAGES=$($inventory.pages.Count)"
Write-Output "SCRIPTS=$($inventory.scripts.Count)"
Write-Output "TRAINING_TEMPLATES=$($inventory.trainingTemplates.Count)"
Write-Output "EVALUATION_TEMPLATES=$($inventory.evaluationTemplates.Count)"
Write-Output "REQUIRED_MODULES=$($inventory.requiredModules.Count)"
