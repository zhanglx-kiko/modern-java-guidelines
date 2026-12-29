#Requires -Version 7.0
<#
.SYNOPSIS
    检查仓库的 JDK 21 Profile。可选传入 SonarQube 导出的备份，核对规则、优先级及显式参数。
#>
[CmdletBinding()]
param([ValidateNotNullOrEmpty()][string]$BackupPath)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function Read-JavaProfile([string]$Path) {
    $file = Get-Item -LiteralPath $Path -ErrorAction Stop
    $settings = [System.Xml.XmlReaderSettings]::new()
    $settings.DtdProcessing = [System.Xml.DtdProcessing]::Prohibit
    $settings.XmlResolver = $null
    $reader = [System.Xml.XmlReader]::Create($file.FullName, $settings)
    try {
        $xml = [System.Xml.XmlDocument]::new()
        $xml.Load($reader)
    } finally {
        $reader.Dispose()
    }
    if ($xml.profile.language -cne 'java' -or $xml.profile.name -cne 'Lingxiao Modern Java (JDK 21)') {
        throw 'Expected Lingxiao Modern Java (JDK 21) Java profile'
    }
    $rules = [hashtable]::new([StringComparer]::Ordinal)
    foreach ($rule in $xml.SelectNodes('/profile/rules/rule')) {
        $id = "$($rule.repositoryKey):$($rule.key)"
        if ($id -cnotmatch '^[\w.-]+:S\d+$' -or $rules.ContainsKey($id)) { throw "Invalid or duplicate rule $id" }
        $params = [hashtable]::new([StringComparer]::Ordinal)
        foreach ($param in $rule.SelectNodes('parameters/parameter')) {
            $params.Add($param.key, $param.value)
        }
        $rules.Add($id, @{ Priority = $rule.priority; Params = $params })
    }
    return $rules
}

$source = Read-JavaProfile (Join-Path $PSScriptRoot '../configs/sonar/lingxiao-sonar-profile-jdk21.xml')
if ($source.Count -ne 41) { throw "Expected 41 rules, found $($source.Count)" }
$mandatoryRulePriorities = @{
    'java:S125' = 'CRITICAL'
    'java:S2093' = 'CRITICAL'
    'java:S5612' = 'CRITICAL'
    'java:S6201' = 'CRITICAL'
    'java:S6204' = 'CRITICAL'
    'java:S6881' = 'CRITICAL'
}
foreach ($id in $mandatoryRulePriorities.Keys) {
    if ($source[$id].Priority -cne $mandatoryRulePriorities[$id]) {
        throw "Unexpected mandatory-rule priority for $id. Expected $($mandatoryRulePriorities[$id]), found $($source[$id].Priority)."
    }
}
$limits = @{
    'java:S104' = @{ Max = '500' }
    'java:S107' = @{ max = '5'; constructorMax = '255' }
    'java:S134' = @{ max = '3' }
    'java:S138' = @{ max = '80' }
    'java:S3776' = @{ Threshold = '15' }
    'java:S5612' = @{ Max = '5' }
}
foreach ($id in $limits.Keys) {
    foreach ($key in $limits[$id].Keys) {
        if ($source[$id].Params[$key] -cne $limits[$id][$key]) { throw "Unexpected threshold $id/$key" }
    }
}
Write-Host "Verified $($source.Count) source rules and [AGT-09] thresholds."
if ($PSBoundParameters.ContainsKey('BackupPath')) {
    $backup = Read-JavaProfile $BackupPath
    $diff = foreach ($id in ($source.Keys | Sort-Object)) {
        if (!$backup.ContainsKey($id)) { "Missing $id"; continue }
        if ($source[$id].Priority -cne $backup[$id].Priority) { "Priority mismatch $id" }
        # SonarQube 导出时可能补充分析器默认参数，只要求源文件显式指定的参数一致。
        foreach ($key in $source[$id].Params.Keys) {
            if ($source[$id].Params[$key] -cne $backup[$id].Params[$key]) { "Parameter mismatch $id/$key" }
        }
    }
    foreach ($id in ($backup.Keys | Where-Object { !$source.ContainsKey($_) } | Sort-Object)) {
        $diff += "Unexpected rule $id"
    }
    if ($diff) { throw ($diff -join ', ') }
    Write-Host 'Verified that the backup includes all source rules, priorities and explicit parameters.'
}
