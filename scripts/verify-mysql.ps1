#Requires -Version 7.0
<#
.SYNOPSIS
    在一次性本机 Docker 容器中用 MySQL 8.4 复验 §7.3 的全部订单用券用例。
#>
[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
# 启动期间允许探活暂时失败，所有本机命令均显式检查退出码。
$PSNativeCommandUseErrorActionPreference = $false
$repoRoot = Split-Path -Parent $PSScriptRoot
$container = $null
$containerLabel = 'lingxiao.test=' + [Guid]::NewGuid().ToString('N')
$failure = $null
$oldRoot = $env:MYSQL_ROOT_PASSWORD
$oldPassword = $env:LINGXIAO_IT_PASSWORD
$oldPort = $env:LINGXIAO_IT_PORT
Push-Location $repoRoot
try {
    # Docker 和测试 JVM 只通过环境变量接收本轮生成的口令，命令行不含口令。
    $bytes = [byte[]]::new(32)
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    $env:MYSQL_ROOT_PASSWORD = [Convert]::ToBase64String($bytes)
    $idOutput = @(docker run --rm --detach --publish 127.0.0.1::3306 --env MYSQL_ROOT_PASSWORD `
        --tmpfs /var/lib/mysql:rw --label $containerLabel mysql:8.4.11)
    $runExitCode = $LASTEXITCODE
    $containerCandidates = @($idOutput | ForEach-Object { "$($_)".Trim() } | Where-Object { $_ -match '^[a-f0-9]{64}$' })
    if ($containerCandidates.Count -eq 1) { $container = $containerCandidates[0] }
    if ($runExitCode -ne 0 -or $idOutput.Count -ne 1 -or $null -eq $container) {
        throw 'Failed to start MySQL test container or received unexpected Docker output'
    }
    $env:LINGXIAO_IT_PASSWORD = $env:MYSQL_ROOT_PASSWORD
    $env:MYSQL_ROOT_PASSWORD = $null
    $binding = docker port $container 3306/tcp
    if ($LASTEXITCODE -ne 0 -or $binding -notmatch '^127\.0\.0\.1:(\d+)$') { throw 'No loopback port for MySQL' }
    $env:LINGXIAO_IT_PORT = $Matches[1]
    Write-Host "MySQL container $($container.Substring(0,12)) on temporary loopback port $env:LINGXIAO_IT_PORT"
    $deadline = [DateTime]::UtcNow.AddMinutes(2)
    do {
        # 初始化阶段的临时服务器只监听 Unix socket，必须等待最终的 TCP 监听器。
        docker exec $container mysqladmin --protocol=tcp -h 127.0.0.1 ping --silent *> $null
        if ($LASTEXITCODE -eq 0) { break }
        if ([DateTime]::UtcNow -ge $deadline) { throw 'MySQL did not become ready' }
        Start-Sleep -Seconds 1
    } while ($true)
    mvn -f examples/pom.xml -B -Pmysql-it '-Dtest=OrderCoupon*IntegrationTest,OrderCouponUpgradeIT,RecoveryProtocolIntegrationTest' test
    if ($LASTEXITCODE -ne 0) { throw 'MySQL order coupon tests failed' }
} catch {
    $failure = $_
} finally {
    $env:MYSQL_ROOT_PASSWORD = $oldRoot
    $env:LINGXIAO_IT_PASSWORD = $oldPassword
    $env:LINGXIAO_IT_PORT = $oldPort
    Pop-Location
    try {
        $cleanupTargets = @(docker ps -aq --filter "label=$containerLabel")
        if ($LASTEXITCODE -ne 0) { throw 'Could not locate the MySQL test container for cleanup' }
        foreach ($target in $cleanupTargets) {
            docker rm -f $target | Out-Null
            if ($LASTEXITCODE -ne 0) { throw "Could not remove MySQL test container $target" }
        }
    } catch {
        if ($failure) {
            Write-Warning "MySQL container cleanup also failed. The primary verification failure is preserved."
        } else {
            $failure = $_
        }
    }
}
if ($failure) { throw $failure }
