#Requires -Version 7.0
<#
.SYNOPSIS
    根据 IDEA 配置源文件生成团队模板、示例项目的检查方案和可导入的设置 ZIP。
.DESCRIPTION
    生成 IntelliJ IDEA 的 Import Settings 归档，使用固定条目顺序、时间戳和正斜杠路径，兼容 Windows / Linux / macOS PowerShell 7。
#>
[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent $PSScriptRoot
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Resolve-RepoPath {
    param([Parameter(Mandatory)][string[]]$Segments)
    $p = $repoRoot
    foreach ($seg in $Segments) {
        $p = Join-Path $p $seg
    }
    return $p
}

function Read-SafeXml {
    param([Parameter(Mandatory)][string]$Path)
    $settings = [System.Xml.XmlReaderSettings]::new()
    $settings.DtdProcessing = [System.Xml.DtdProcessing]::Prohibit
    $settings.XmlResolver = $null
    $reader = [System.Xml.XmlReader]::Create($Path, $settings)
    try {
        $document = [System.Xml.XmlDocument]::new()
        $document.XmlResolver = $null
        $document.Load($reader)
        return $document
    } finally {
        $reader.Dispose()
    }
}

function Assert-InspectionProfile {
    param([Parameter(Mandatory)][xml]$Document, [Parameter(Mandatory)][string]$ExpectedName)
    if ($Document.DocumentElement.LocalName -cne 'profile') {
        throw "Expected an IDEA inspection profile named $ExpectedName"
    }
    $name = $Document.SelectSingleNode("/profile/option[@name='myName']")
    if ($null -eq $name -or $name.GetAttribute('value') -cne $ExpectedName) {
        throw "Unexpected IDEA inspection profile name. Expected $ExpectedName"
    }
    if ($Document.SelectNodes('/profile/inspection_tool').Count -eq 0) {
        throw "IDEA inspection profile $ExpectedName has no inspection_tool entries"
    }
    foreach ($tool in $Document.SelectNodes('/profile/inspection_tool')) {
        if (!$tool.GetAttribute('class') -or !$tool.GetAttribute('enabled') -or !$tool.GetAttribute('level')) {
            throw "Incomplete inspection_tool entry in IDEA profile $ExpectedName"
        }
    }
}

# Validate every XML source that is copied into the distributable archive before any output is changed.
$profileSources = @(
    @{ Name = 'Lingxiao-JDK8'; Path = (Resolve-RepoPath @('idea', 'inspections', 'lingxiao-jdk8.xml')) }
    @{ Name = 'Lingxiao-JDK21'; Path = (Resolve-RepoPath @('idea', 'inspections', 'lingxiao-jdk21.xml')) }
    @{ Name = 'Lingxiao-JDK25'; Path = (Resolve-RepoPath @('idea', 'inspections', 'lingxiao-jdk25.xml')) }
)
foreach ($item in $profileSources) {
    $profileDocument = Read-SafeXml $item.Path
    Assert-InspectionProfile $profileDocument $item.Name
}
$codeStyleDocument = Read-SafeXml (Resolve-RepoPath @('idea', 'codestyle', 'lingxiao-codestyle.xml'))
if ($codeStyleDocument.DocumentElement.LocalName -cne 'code_scheme' -or
        $codeStyleDocument.DocumentElement.GetAttribute('name') -cne 'Lingxiao') {
    throw 'Expected code_scheme name Lingxiao in lingxiao-codestyle.xml'
}
$templateDocument = Read-SafeXml (Resolve-RepoPath @('idea', 'templates', 'Lingxiao.xml'))
if ($templateDocument.DocumentElement.LocalName -cne 'templateSet' -or
        $templateDocument.DocumentElement.GetAttribute('group') -cne 'Lingxiao' -or
        $templateDocument.SelectNodes('/templateSet/template').Count -eq 0) {
    throw 'Expected non-empty templateSet group Lingxiao in idea/templates/Lingxiao.xml'
}
$scopeFile = Resolve-RepoPath @('examples', '.idea', 'scopes', 'Lingxiao_Example_Scenarios.xml')
$scopeDocument = Read-SafeXml $scopeFile
if ($scopeDocument.DocumentElement.LocalName -cne 'component' -or
        $scopeDocument.DocumentElement.GetAttribute('name') -cne 'DependencyValidationManager' -or
        $null -eq $scopeDocument.SelectSingleNode('/component/scope[@name]')) {
    throw 'Expected a named IDEA scope in Lingxiao_Example_Scenarios.xml'
}
$scopeName = $scopeDocument.SelectSingleNode('/component/scope').GetAttribute('name')

function Indent-XmlLines {
    param([string]$Text, [string]$Prefix = '  ')
    $normalized = $Text -replace "`r`n", "`n"
    $lines = $normalized.TrimEnd("`n") -split "`n"
    return ($lines | ForEach-Object { if ($_.Length -gt 0) { "$Prefix$_" } else { '' } }) -join "`n"
}

# 将共享代码样式转换为项目级 Project.xml。
$codeStyleSrcPath = Resolve-RepoPath @('idea', 'codestyle', 'lingxiao-codestyle.xml')
$codeStyleSrc = [System.IO.File]::ReadAllText($codeStyleSrcPath, $utf8NoBom) -replace '^\s*<\?xml[^?]*\?>\s*', ''
if ($codeStyleSrc -notmatch '<code_scheme name="Lingxiao"') {
    throw 'Expected <code_scheme name="Lingxiao"> in lingxiao-codestyle.xml'
}
$projectCodeStyleInner = $codeStyleSrc -replace '<code_scheme name="Lingxiao"', '<code_scheme name="Project"'
$projectCodeStyleXml = "<component name=`"ProjectCodeStyleConfiguration`">`n" + (Indent-XmlLines $projectCodeStyleInner) + "`n</component>`n"
$projectCodeStyleDest = Resolve-RepoPath @('idea', 'project-template', '.idea', 'codeStyles', 'Project.xml')
[System.IO.Directory]::CreateDirectory((Split-Path -Parent $projectCodeStyleDest)) | Out-Null
[System.IO.File]::WriteAllText($projectCodeStyleDest, $projectCodeStyleXml, $utf8NoBom)

# 团队模板和示例项目的检查配置均来自已验证的 JDK 21 方案。
$sourceXml = Read-SafeXml (Resolve-RepoPath @('idea', 'inspections', 'lingxiao-jdk21.xml'))

function Write-ProjectInspectionProfile([string]$Destination, [string]$Name, [xml]$Source) {
    $profile = $Source.DocumentElement.CloneNode($true)
    $profileName = $profile.SelectSingleNode("option[@name='myName' and @value='Lingxiao-JDK21']")
    if ($null -eq $profileName) { throw 'JDK 21 inspection profile name missing' }
    $profileName.SetAttribute('value', $Name)

    # 由 XML 写入器处理缩进，避免修改跨行属性内的 SSR 条件。
    $settings = [System.Xml.XmlWriterSettings]::new()
    $settings.Encoding = $utf8NoBom
    $settings.OmitXmlDeclaration = $true
    $settings.Indent = $true
    $settings.NewLineChars = "`n"
    $settings.NewLineHandling = [System.Xml.NewLineHandling]::Entitize
    [System.IO.Directory]::CreateDirectory((Split-Path -Parent $Destination)) | Out-Null
    $writer = [System.Xml.XmlWriter]::Create($Destination, $settings)
    try {
        $writer.WriteStartElement('component')
        $writer.WriteAttributeString('name', 'InspectionProjectProfileManager')
        $profile.WriteTo($writer)
        $writer.WriteEndElement()
        $writer.WriteWhitespace("`n")
    } finally {
        $writer.Dispose()
    }
}

$projectInspDest = Resolve-RepoPath @('idea', 'project-template', '.idea', 'inspectionProfiles', 'Project_Default.xml')
$exampleInspDest = Resolve-RepoPath @('examples', '.idea', 'inspectionProfiles', 'Lingxiao_Examples_JDK21.xml')
Write-ProjectInspectionProfile $projectInspDest 'Project Default' $sourceXml

# 对公开正反例启用相同的七个上下文检查，使配对样例在同一条件下接受验证。
$contextChecks = @($sourceXml.SelectNodes("//inspection_tool[@class='SSBasedInspection']/searchConfiguration") |
    Where-Object { $_.name -match '^\[(TIM-06|COL-09|AGT-08|SEC-04|RES-04)\]' })
if ($contextChecks.Count -ne 7) { throw 'Expected seven scoped example inspections' }
foreach ($check in $contextChecks) {
    $tool = $sourceXml.SelectSingleNode("/profile/inspection_tool[@class='$($check.uuid)']")
    if ($null -eq $tool -or $tool.enabled -ne 'false' -or $tool.level -ne 'WARNING' -or $tool.enabled_by_default -ne 'false') {
        throw "Unexpected source inspection state: $($check.name)"
    }
    $tool.SetAttribute('enabled', 'true')
    $scope = $sourceXml.CreateElement('scope')
    $scope.SetAttribute('name', $scopeName)
    $scope.SetAttribute('level', 'WARNING')
    $scope.SetAttribute('enabled', 'true')
    [void]$tool.AppendChild($scope)
}
Write-ProjectInspectionProfile $exampleInspDest 'Lingxiao Examples JDK21' $sourceXml

# 按 IDEA 设置归档格式写入文件，ZIP 条目路径使用正斜杠。
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

$distDir = Resolve-RepoPath @('idea', 'dist')
[System.IO.Directory]::CreateDirectory($distDir) | Out-Null
$zipPath = Join-Path $distDir 'lingxiao-idea-settings.zip'
$tempZip = Join-Path $distDir ([System.IO.Path]::GetRandomFileName())

$entries = @(
    @{ Entry = 'codestyles/Lingxiao.xml'; Source = (Resolve-RepoPath @('idea', 'codestyle', 'lingxiao-codestyle.xml')) }
    @{ Entry = 'inspection/Lingxiao-JDK21.xml'; Source = (Resolve-RepoPath @('idea', 'inspections', 'lingxiao-jdk21.xml')) }
    @{ Entry = 'inspection/Lingxiao-JDK25.xml'; Source = (Resolve-RepoPath @('idea', 'inspections', 'lingxiao-jdk25.xml')) }
    @{ Entry = 'inspection/Lingxiao-JDK8.xml'; Source = (Resolve-RepoPath @('idea', 'inspections', 'lingxiao-jdk8.xml')) }
    @{ Entry = 'templates/Lingxiao.xml'; Source = (Resolve-RepoPath @('idea', 'templates', 'Lingxiao.xml')) }
)

$archive = [System.IO.Compression.ZipFile]::Open($tempZip, [System.IO.Compression.ZipArchiveMode]::Create)
try {
    try {
        # 固定 ZIP 时间戳，便于使用相同源文件与工具链复现 SHA-256。
        $zipTime = [DateTimeOffset]::new(1980, 1, 1, 0, 0, 0, [TimeSpan]::Zero)
        $marker = $archive.CreateEntry('IntelliJ IDEA Global Settings', [System.IO.Compression.CompressionLevel]::Optimal)
        $marker.LastWriteTime = $zipTime
        $markerStream = $marker.Open()
        $markerStream.Close()

        foreach ($item in $entries) {
            $bytes = [System.IO.File]::ReadAllBytes($item.Source)
            $entry = $archive.CreateEntry($item.Entry, [System.IO.Compression.CompressionLevel]::Optimal)
            $entry.LastWriteTime = $zipTime
            $entryStream = $entry.Open()
            try {
                $entryStream.Write($bytes, 0, $bytes.Length)
            } finally {
                $entryStream.Close()
            }
        }
    } finally {
        $archive.Dispose()
    }

    [System.IO.File]::Move($tempZip, $zipPath, $true)
} finally {
    if ([System.IO.File]::Exists($tempZip)) {
        [System.IO.File]::Delete($tempZip)
    }
}

Write-Output "Generated:"
Write-Output "  - $projectCodeStyleDest"
Write-Output "  - $projectInspDest"
Write-Output "  - $exampleInspDest"
Write-Output "  - $zipPath"
