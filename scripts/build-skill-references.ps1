#Requires -Version 7.0
<#
.SYNOPSIS
    从《现代 Java 开发手册（凌霄版）.md》同步提取 Agent Skill 的按需参考文档。
.DESCRIPTION
    按顶级章节切分手册正文并写入 skills/modern-java-guidelines/references/，保持 UTF-8 无 BOM 与 LF 换行。
#>
[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent $PSScriptRoot
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

$manualPath = Join-Path $repoRoot '现代 Java 开发手册（凌霄版）.md'
if (-not [System.IO.File]::Exists($manualPath)) {
    throw "Manual file not found: $manualPath"
}

$rawText = [System.IO.File]::ReadAllText($manualPath, $utf8NoBom) -replace "`r`n", "`n"
$lines = $rawText -split "`n"

function Find-HeadingLine {
    param([string]$Heading)
    for ($i = 0; $i -lt $lines.Count; $i++) {
        if ($lines[$i] -eq $Heading) {
            return $i
        }
    }
    throw "Heading not found in manual: $Heading"
}

$idxOverview = Find-HeadingLine '## 凡例、标签约定与 AI 执行协议'
$idxToc      = Find-HeadingLine '## 目录'
$idxCh1      = Find-HeadingLine '## 第一章 编程规约'
$idxCh2      = Find-HeadingLine '## 第二章 异常、错误码、日志与资源安全'
$idxCh3      = Find-HeadingLine '## 第三章 单元测试与契约测试规约'
$idxCh4      = Find-HeadingLine '## 第四章 工程结构与多版本混合治理'
$idxCh5      = Find-HeadingLine '## 第五章 MySQL 数据库、事务与缓存规约'
$idxCh6      = Find-HeadingLine '## 第六章 安全编码规约'
$idxCh7      = Find-HeadingLine '## 第七章 AI 智能体协同编码专项规约'

function Get-LineSlice {
    param([int]$StartIdx, [int]$EndExclusiveIdx)
    $slice = ($lines[$StartIdx..($EndExclusiveIdx - 1)] -join "`n").Trim()
    $slice = $slice -replace '(\n---\s*)+$', ''
    return ($slice.Trim() + "`n")
}

$refDir = Join-Path (Join-Path (Join-Path $repoRoot 'skills') 'modern-java-guidelines') 'references'
[System.IO.Directory]::CreateDirectory($refDir) | Out-Null
Get-ChildItem -LiteralPath $refDir -Filter '*.md' -File -ErrorAction SilentlyContinue | Remove-Item -Force

$headerBlock = Get-LineSlice 0 $idxOverview
$overviewBlock = Get-LineSlice $idxOverview $idxToc
$ch1Block = (Get-LineSlice $idxCh1 $idxCh2).Replace(
    '](#73-现代-java-端到端标杆代码样板)',
    '](./ai-guardrails-and-gates.md#73-现代-java-端到端标杆代码样板)'
)
$ch2And3Block = Get-LineSlice $idxCh2 $idxCh4
$ch4Block = Get-LineSlice $idxCh4 $idxCh5
$ch5And6Block = Get-LineSlice $idxCh5 $idxCh7
$ch7AndAppendixBlock = Get-LineSlice $idxCh7 $lines.Count

$outputs = @(
    @{
        Name = 'version-and-architecture.md'
        Content = $headerBlock + "`n" + $overviewBlock + "`n" + $ch4Block
    }
    @{
        Name = 'coding-and-dop.md'
        Content = "# 编程规约与面向数据编程参考（第一章）`n`n" + $ch1Block
    }
    @{
        Name = 'exceptions-logs-testing.md'
        Content = "# 异常、错误码、日志、资源与测试参考（第二至三章）`n`n" + $ch2And3Block
    }
    @{
        Name = 'mysql-tx-security.md'
        Content = "# MySQL、事务一致性与安全编码参考（第五至六章）`n`n" + $ch5And6Block
    }
    @{
        Name = 'ai-guardrails-and-gates.md'
        Content = "# AI 协同专项规约与自动化门禁映射参考（第七章及附录）`n`n" + $ch7AndAppendixBlock
    }
)

foreach ($item in $outputs) {
    $dest = Join-Path $refDir $item.Name
    [System.IO.File]::WriteAllText($dest, $item.Content, $utf8NoBom)
    Write-Output "Generated: $dest"
}
