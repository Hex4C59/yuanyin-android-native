[CmdletBinding()]
param(
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path,
    [switch]$FixtureMode
)

$ErrorActionPreference = 'Stop'
$errors = [System.Collections.Generic.List[string]]::new()

function Add-DocError([string]$Message) { $script:errors.Add($Message) }
function Get-Slug([string]$Heading) {
    $slug = $Heading.Trim().ToLowerInvariant() -replace '[`*_~]', ''
    $slug = $slug -replace '[^\p{L}\p{Nd}\s-]', ''
    return ($slug -replace '\s+', '-').Trim('-')
}

$root = (Resolve-Path $ProjectRoot).Path
$docs = @(Get-ChildItem -LiteralPath $root -Recurse -File -Filter '*.md' |
    Where-Object { $_.FullName -notmatch '[\\/](?:\.git|build|evidence[\\/]private)[\\/]' })
if ($docs.Count -eq 0) { throw "No Markdown files under $root" }

$headingCache = @{}
foreach ($file in $docs) {
    $lines = @(Get-Content -LiteralPath $file.FullName -Encoding UTF8)
    $slugs = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
    foreach ($line in $lines) {
        if ($line -match '^#{1,6}\s+(.+?)\s*$') { [void]$slugs.Add((Get-Slug $Matches[1])) }
        foreach ($anchorMatch in [regex]::Matches($line, '<a\s+[^>]*id=["'']([^"'']+)["''][^>]*>')) {
            [void]$slugs.Add((Get-Slug $anchorMatch.Groups[1].Value))
        }
    }
    $headingCache[$file.FullName] = $slugs

    $inFence = $false
    for ($i = 0; $i -lt $lines.Count; $i++) {
        $line = $lines[$i]
        if ($line -match '^\s*```') { $inFence = -not $inFence; continue }
        if ($inFence) { continue }
        $matches = [regex]::Matches($line, '!?(?:\[[^\]]*\])\(([^)]+)\)')
        foreach ($match in $matches) {
            $target = $match.Groups[1].Value.Trim()
            if ($target -match '^(?:https?://|mailto:)' -or $target -match '^<') { continue }
            $parts = $target -split '#', 2
            $pathPart = [Uri]::UnescapeDataString($parts[0])
            $anchor = if ($parts.Count -eq 2) { Get-Slug ([Uri]::UnescapeDataString($parts[1])) } else { '' }
            $targetFile = if ([string]::IsNullOrWhiteSpace($pathPart)) { $file.FullName } else { [IO.Path]::GetFullPath((Join-Path $file.DirectoryName $pathPart)) }
            if (-not (Test-Path -LiteralPath $targetFile -PathType Leaf)) {
                Add-DocError "$($file.FullName):$($i + 1): missing local target '$target'"
                continue
            }
            if ($anchor) {
                if (-not $headingCache.ContainsKey($targetFile)) {
                    $targetLines = @(Get-Content -LiteralPath $targetFile -Encoding UTF8)
                    $targetSlugs = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
                    foreach ($targetLine in $targetLines) {
                        if ($targetLine -match '^#{1,6}\s+(.+?)\s*$') { [void]$targetSlugs.Add((Get-Slug $Matches[1])) }
                        foreach ($anchorMatch in [regex]::Matches($targetLine, '<a\s+[^>]*id=["'']([^"'']+)["''][^>]*>')) {
                            [void]$targetSlugs.Add((Get-Slug $anchorMatch.Groups[1].Value))
                        }
                    }
                    $headingCache[$targetFile] = $targetSlugs
                }
                if (-not $headingCache[$targetFile].Contains($anchor)) { Add-DocError "$($file.FullName):$($i + 1): missing anchor '$anchor' in '$targetFile'" }
            }
        }
    }
}

if (-not $FixtureMode) {
    $required = @('AGENTS.md','docs\README.md','docs\PROGRESS.md','docs\ROADMAP.md','docs\tasks\current.md','docs\decisions\applicability.md','docs\archive\README.md')
    foreach ($relative in $required) { if (-not (Test-Path -LiteralPath (Join-Path $root $relative) -PathType Leaf)) { Add-DocError "missing required entry: $relative" } }

    $current = Get-Content -LiteralPath (Join-Path $root 'docs\tasks\current.md') -Raw -Encoding UTF8
    foreach ($sentinel in @('P7.4b','P3.16','ADR-056','P7.3g','P7.5c','Nginx','partID + turn')) { if (-not $current.Contains($sentinel)) { Add-DocError "current task sentinel missing: $sentinel" } }
    foreach ($status in [regex]::Matches($current, '状态：`([^`]+)`')) { if ($status.Groups[1].Value -notin @('NOT_STARTED','IN_PROGRESS','BLOCKED','VERIFIED')) { Add-DocError "invalid status: $($status.Groups[1].Value)" } }

    $archive = Get-Content -LiteralPath (Join-Path $root 'docs\archive\README.md') -Raw -Encoding UTF8
    foreach ($hash in @('b59586dae6a8692a6bff11887cae93476960bb66','b87ba3ecfa32493e8c96e38901de029fb9bdd737')) { if (-not $archive.Contains($hash)) { Add-DocError "historical blob missing: $hash" } }

    $applicability = Get-Content -LiteralPath (Join-Path $root 'docs\decisions\applicability.md') -Raw -Encoding UTF8
    $pairs = @(
        [pscustomobject]@{ Current = 'ADR-084'; Previous = 'ADR-016' }
        [pscustomobject]@{ Current = 'ADR-057'; Previous = 'ADR-021' }
        [pscustomobject]@{ Current = 'ADR-075'; Previous = 'ADR-057' }
        [pscustomobject]@{ Current = 'ADR-086'; Previous = 'ADR-030' }
        [pscustomobject]@{ Current = 'ADR-074'; Previous = 'ADR-073' }
        [pscustomobject]@{ Current = 'ADR-088'; Previous = 'ADR-087' }
    )
    foreach ($pair in $pairs) {
        if (-not ($applicability.Contains($pair.Current) -and $applicability.Contains($pair.Previous))) {
            Add-DocError "decision replacement coverage missing: $($pair.Current) -> $($pair.Previous)"
        }
    }

    $budgets = @{
        'AGENTS.md' = 6000; 'docs\README.md' = 8000; 'docs\PROGRESS.md' = 5000; 'docs\ROADMAP.md' = 9000; 'docs\tasks\current.md' = 12000
    }
    foreach ($item in $budgets.GetEnumerator()) {
        $length = (Get-Content -LiteralPath (Join-Path $root $item.Key) -Raw -Encoding UTF8).Length
        Write-Output ("CONTEXT {0} {1}/{2}" -f $item.Key, $length, $item.Value)
        if ($length -gt $item.Value) { Add-DocError "context budget exceeded: $($item.Key) $length/$($item.Value)" }
    }
}

if ($errors.Count -gt 0) { throw ("Documentation verification failed:`n" + ($errors -join "`n")) }
Write-Output "VERIFIED documentation: $($docs.Count) Markdown files"
