#Requires -Version 7.0
<#
.SYNOPSIS
    对照实际 PMD 报告校验正反例。请在仓库根目录执行 Maven verify 后运行。
#>
[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    $classesPath = Join-Path (Get-Location) 'examples/target/classes'
    if (-not (Test-Path -LiteralPath $classesPath -PathType Container)) {
        throw 'Run Maven verify for examples/pom.xml before verifying PMD examples.'
    }
    # 只生成报告，包含平时 verify 明确排除的教学反例。按类、方法和规则比对，避免依赖易漂移的行号。
    mvn -f examples/pom.xml -B pmd:pmd '-Dlingxiao.pmd.exclude=none' '-Dpmd.analysisCache=false'
    if ($LASTEXITCODE -ne 0) { throw 'PMD report generation failed' }
    $reportPath = Join-Path (Get-Location) 'examples/target/pmd.xml'
    if (-not (Test-Path -LiteralPath $reportPath -PathType Leaf)) {
        throw 'PMD did not write examples/target/pmd.xml.'
    }
    $settings = [System.Xml.XmlReaderSettings]::new()
    $settings.DtdProcessing = [System.Xml.DtdProcessing]::Prohibit
    $settings.XmlResolver = $null
    $reader = [System.Xml.XmlReader]::Create($reportPath, $settings)
    try {
        $report = [System.Xml.XmlDocument]::new()
        $report.XmlResolver = $null
        $report.Load($reader)
    } finally {
        $reader.Dispose()
    }
    if ($report.SelectNodes("//*[local-name()='error' or local-name()='configerror']").Count) {
        throw 'PMD reported processing or configuration errors. See examples/target/pmd.xml.'
    }
    $actual = foreach ($v in $report.SelectNodes("//*[local-name()='violation']")) {
        if ($v.GetAttribute('package') -cne 'com.lingxiao.guidelines.violations') {
            throw "Unexpected PMD violation in $($v.ParentNode.GetAttribute('name')) at line $($v.beginline): $($v.rule)"
        }
        "$($v.class)/$($v.method)/$($v.rule)"
    }
    $expected = @(
        'ConcurrencyAndResourceViolations/demonstrateCollectionAndConcurrencyViolations/ControlStatementBraces'
        'ConcurrencyAndResourceViolations/demonstrateCollectionAndConcurrencyViolations/CloseResource'
        'ConcurrencyAndResourceViolations/demonstrateCollectionAndConcurrencyViolations/SystemPrintln'
        'ConcurrencyAndResourceViolations/demonstrateExceptionAndResourceViolations/SystemPrintln'
        'ConcurrencyAndResourceViolations/demonstrateExceptionAndResourceViolations/AvoidPrintStackTrace'
        'ConcurrencyAndResourceViolations/demonstrateExceptionAndResourceViolations/EmptyCatchBlock'
        'ConcurrencyAndResourceViolations/demonstrateExceptionAndResourceViolations/ReturnFromFinallyBlock'
        'ConcurrencyAndResourceViolations/catchThrowableInBusinessCode/AvoidCatchingThrowable'
        'ConcurrencyAndResourceViolations/tooManyParametersViolation/ExcessiveParameterList'
        'ConcurrencyAndResourceViolations/tooManyParametersViolation/AvoidDeeplyNestedIfStmts'
        'NumericAndTimeViolations/demonstrateNumericViolations/AvoidDecimalLiteralsInBigDecimalConstructor'
        'NumericAndTimeViolations/demonstrateNumericViolations/CompareObjectsWithEquals'
    )
    if (-not $actual) { throw 'PMD did not detect any teaching violations' }
    $diff = Compare-Object -ReferenceObject $expected -DifferenceObject $actual -CaseSensitive
    if ($diff) { throw "PMD examples differ (<= missing, => unexpected) $($diff | Out-String)" }
    Write-Host "Verified $($expected.Count) expected PMD violations and no unexpected violations."
} finally {
    Pop-Location
}
