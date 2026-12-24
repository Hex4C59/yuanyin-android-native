[CmdletBinding()]
param(
    [string]$WidgetRoot = 'D:\Projects\Applications\Yuanyin-Web\frontend\widget',
    [string]$OutputPath = 'evidence\p0\backend-contract.json'
)

$ErrorActionPreference = 'Stop'
$backendScript = Join-Path $WidgetRoot 'scripts\backend.ps1'
$documentLines = @(& $backendScript docs)
if ($LASTEXITCODE -ne 0) {
    throw 'Unable to read remote docs/api-reference.md'
}

$hashLine = @(& $backendScript run 'sha256sum docs/api-reference.md') | Select-Object -First 1
if ($LASTEXITCODE -ne 0 -or $hashLine -notmatch '^(?<hash>[0-9a-fA-F]{64})') {
    throw 'Unable to hash remote docs/api-reference.md'
}
$documentHash = $Matches.hash

$byKey = [ordered]@{}
foreach ($line in $documentLines) {
    if ($line -notmatch '^\|\s*`(?<method>GET|POST|PUT|DELETE)`\s*\|\s*`(?<path>[^`]+)`\s*\|') {
        continue
    }

    $cells = @($line.Trim().Trim('|').Split('|') | ForEach-Object { $_.Trim().Trim('`') })
    if ($cells.Count -lt 5) {
        continue
    }

    $parameters = if ($cells.Count -ge 6) { $cells[3] } else { '' }
    $response = if ($cells.Count -ge 6) { $cells[4] } else { $cells[3] }
    $description = if ($cells.Count -ge 6) { $cells[5] } else { $cells[4] }

    $key = "$($Matches.method) $($Matches.path)"
    if (-not $byKey.Contains($key)) {
        $byKey[$key] = [ordered]@{
            method = $Matches.method
            path = $Matches.path
            auth = $cells[2]
            parameters = $parameters
            response = $response
            description = $description
        }
    }
}

$snapshot = [ordered]@{
    schemaVersion = 1
    source = [ordered]@{
        remotePath = 'docs/api-reference.md'
        sha256 = $documentHash.ToLowerInvariant()
        documentedUpdate = '2026-05-18'
    }
    basePath = '/lansys'
    authentication = [ordered]@{
        mechanism = 'HttpSession'
        cookie = 'JSESSIONID'
        unauthenticatedStatus = 401
        forbiddenStatus = 403
    }
    commonResultValues = @('success', 'fail')
    endpoints = @($byKey.Values | Sort-Object method, path)
}

$output = [System.IO.Path]::GetFullPath((Join-Path (Get-Location) $OutputPath))
New-Item -ItemType Directory -Path (Split-Path -Parent $output) -Force | Out-Null
$snapshot | ConvertTo-Json -Depth 7 | Set-Content -LiteralPath $output -Encoding utf8
Write-Output "BACKEND_CONTRACT=$output"
Write-Output "ENDPOINTS=$($snapshot.endpoints.Count)"
Write-Output "SOURCE_SHA256=$($snapshot.source.sha256)"
