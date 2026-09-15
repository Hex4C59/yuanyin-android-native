[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$validator = Join-Path $PSScriptRoot 'Test-Documentation.ps1'
$temp = Join-Path ([IO.Path]::GetTempPath()) ("yuanyin-doc-test-" + [Guid]::NewGuid().ToString('N'))
try {
    New-Item -ItemType Directory -Path (Join-Path $temp '子 目录') -Force | Out-Null
    Set-Content -LiteralPath (Join-Path $temp 'README.md') -Encoding UTF8 -Value "# 入口`n`n[中文链接](子%20目录/目标.md#稳定-标题)`n`n[显式锚点](子%20目录/目标.md#risk-id)`n`n[外部](https://example.invalid/a)`n"
    Set-Content -LiteralPath (Join-Path $temp '子 目录\目标.md') -Encoding UTF8 -Value "# 稳定 标题`n`n<a id=`"risk-id`"></a>风险项`n`n历史远程来源 ``docs/api-reference.md`` 与私有路径 ``evidence/private/example`` 不应被打开。`n"
    & $validator -ProjectRoot $temp -FixtureMode | Out-Null

    Add-Content -LiteralPath (Join-Path $temp 'README.md') -Encoding UTF8 -Value "`n[断链](missing.md)`n"
    $failed = $false
    try { & $validator -ProjectRoot $temp -FixtureMode 2>$null | Out-Null } catch { $failed = $_.Exception.Message -match 'missing local target' }
    if (-not $failed) { throw 'Broken-link fixture did not fail as expected.' }

    $other = Join-Path $temp '子 目录'
    Push-Location $other
    try {
        Set-Content -LiteralPath (Join-Path $temp 'README.md') -Encoding UTF8 -Value "# 入口`n`n[目标](子%20目录/目标.md#稳定-标题)`n`n[风险](子%20目录/目标.md#risk-id)`n"
        & $validator -ProjectRoot $temp -FixtureMode | Out-Null
    } finally { Pop-Location }
    Write-Output 'VERIFIED documentation self-test'
} finally {
    if (Test-Path -LiteralPath $temp) { Remove-Item -LiteralPath $temp -Recurse -Force }
}
