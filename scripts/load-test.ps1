param(
    [string]$BaseUrl = "http://127.0.0.1:18080/api",
    [int]$Concurrency = 10,
    [int]$Requests = 20,
    [string]$Question = "What can this personal knowledge base system do?",
    [string]$Password = "Password123"
)

$ErrorActionPreference = "Stop"
$base = $BaseUrl.TrimEnd("/")
$suffix = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$username = "load_$suffix"
$email = "$username@example.com"

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [hashtable]$Body,
        [hashtable]$Headers = @{}
    )

    $uri = "$base$Path"
    if ($null -eq $Body) {
        return Invoke-RestMethod -Method $Method -Uri $uri -Headers $Headers -TimeoutSec 30
    }
    $json = $Body | ConvertTo-Json -Depth 8 -Compress
    return Invoke-RestMethod -Method $Method -Uri $uri -Headers $Headers -Body $json -ContentType "application/json" -TimeoutSec 30
}

function Assert-Ok {
    param(
        [object]$Response,
        [string]$Step
    )
    if ($Response.code -ne 0) {
        throw "$Step failed: code=$($Response.code), message=$($Response.message)"
    }
}

$health = Invoke-Api -Method "GET" -Path "/health" -Body $null
Assert-Ok -Response $health -Step "health"

$register = Invoke-Api -Method "POST" -Path "/auth/register" -Body @{
    username = $username
    email = $email
    password = $Password
    nickname = "Load Test"
}
Assert-Ok -Response $register -Step "register"

$login = Invoke-Api -Method "POST" -Path "/auth/login" -Body @{
    account = $username
    password = $Password
}
Assert-Ok -Response $login -Step "login"

$headers = @{}
$headers[$login.data.tokenName] = $login.data.tokenValue

$kb = Invoke-Api -Method "POST" -Path "/kbs" -Headers $headers -Body @{
    name = "Load KB $suffix"
    description = "Created by load-test.ps1"
}
Assert-Ok -Response $kb -Step "create knowledge base"

$jobs = @()
$startedAt = Get-Date
for ($i = 0; $i -lt $Requests; $i++) {
    while (@($jobs | Where-Object { $_.State -eq "Running" }).Count -ge $Concurrency) {
        Start-Sleep -Milliseconds 100
    }

    $jobs += Start-Job -ArgumentList $base, $login.data.tokenName, $login.data.tokenValue, $kb.data.id, $Question, $i -ScriptBlock {
        param($base, $tokenName, $tokenValue, $kbId, $question, $index)

        $headers = @{}
        $headers[$tokenName] = $tokenValue
        $body = @{
            question = $question
            topK = 3
        } | ConvertTo-Json -Compress

        $sw = [Diagnostics.Stopwatch]::StartNew()
        try {
            $resp = Invoke-RestMethod -Method "POST" -Uri "$base/kbs/$kbId/chat/ask" -Headers $headers -Body $body -ContentType "application/json" -TimeoutSec 60
            $sw.Stop()
            [pscustomobject]@{
                index = $index
                success = ($resp.code -eq 0)
                code = $resp.code
                message = $resp.message
                latencyMs = [int]$sw.ElapsedMilliseconds
                cached = [bool]$resp.data.cached
            }
        } catch {
            $sw.Stop()
            [pscustomobject]@{
                index = $index
                success = $false
                code = -1
                message = $_.Exception.Message
                latencyMs = [int]$sw.ElapsedMilliseconds
                cached = $false
            }
        }
    }
}

Wait-Job -Job $jobs | Out-Null
$results = @($jobs | Receive-Job)
$jobs | Remove-Job
$finishedAt = Get-Date

$latencies = @($results | Where-Object { $_.success } | ForEach-Object { $_.latencyMs } | Sort-Object)
$successCount = @($results | Where-Object { $_.success }).Count
$failedCount = $results.Count - $successCount
$cachedCount = @($results | Where-Object { $_.cached }).Count
$avg = if ($latencies.Count -gt 0) { [math]::Round(($latencies | Measure-Object -Average).Average, 2) } else { 0 }
$p95Index = if ($latencies.Count -gt 0) { [Math]::Min($latencies.Count - 1, [Math]::Ceiling($latencies.Count * 0.95) - 1) } else { 0 }
$p95 = if ($latencies.Count -gt 0) { $latencies[$p95Index] } else { 0 }
$samples = @($results | Sort-Object index | Select-Object -First 10 -Property index, success, code, message, latencyMs, cached)

[pscustomobject]@{
    baseUrl = $base
    username = $username
    knowledgeBaseId = $kb.data.id
    concurrency = $Concurrency
    requests = $Requests
    success = $successCount
    failed = $failedCount
    cached = $cachedCount
    avgLatencyMs = $avg
    p95LatencyMs = $p95
    startedAt = $startedAt.ToString("o")
    finishedAt = $finishedAt.ToString("o")
    statusSamples = $samples
} | ConvertTo-Json -Depth 8
