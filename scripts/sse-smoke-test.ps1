param(
    [string]$BaseUrl = "http://127.0.0.1:18080/api",
    [string]$Password = "Password123"
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Net.Http
$base = $BaseUrl.TrimEnd("/")
$suffix = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$username = "sse_$suffix"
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
    param([object]$Response, [string]$Step)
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
    nickname = "SSE Test"
}
Assert-Ok -Response $register -Step "register"

$login = Invoke-Api -Method "POST" -Path "/auth/login" -Body @{
    account = $username
    password = $Password
}
Assert-Ok -Response $login -Step "login"

$tokenName = [string]$login.data.tokenName
$tokenValue = [string]$login.data.tokenValue
$headers = @{}
$headers[$tokenName] = $tokenValue

$kb = Invoke-Api -Method "POST" -Path "/kbs" -Headers $headers -Body @{
    name = "SSE KB $suffix"
    description = "Created by sse-smoke-test.ps1"
}
Assert-Ok -Response $kb -Step "create knowledge base"

$client = [System.Net.Http.HttpClient]::new()
$client.Timeout = [TimeSpan]::FromSeconds(60)
$request = [System.Net.Http.HttpRequestMessage]::new(
    [System.Net.Http.HttpMethod]::Post,
    "$base/kbs/$($kb.data.id)/chat/ask/stream"
)
$request.Headers.Add($tokenName, $tokenValue)
$body = @{
    question = "Show me a streaming answer"
    topK = 3
} | ConvertTo-Json -Compress
$request.Content = [System.Net.Http.StringContent]::new($body, [Text.Encoding]::UTF8, "application/json")

$response = $client.SendAsync($request, [System.Net.Http.HttpCompletionOption]::ResponseHeadersRead).GetAwaiter().GetResult()
if (-not $response.IsSuccessStatusCode) {
    throw "stream request failed: status=$($response.StatusCode)"
}

$stream = $response.Content.ReadAsStreamAsync().GetAwaiter().GetResult()
$reader = [System.IO.StreamReader]::new($stream)
$events = New-Object System.Collections.Generic.List[string]
$deltas = New-Object System.Collections.Generic.List[string]
$done = $false
$currentEvent = $null

while (-not $reader.EndOfStream) {
    $line = $reader.ReadLine()
    if ($line -eq $null) {
        break
    }
    if ($line.StartsWith("event:")) {
        $currentEvent = $line.Substring(6).Trim()
        $events.Add($currentEvent)
    } elseif ($line.StartsWith("data:")) {
        $data = $line.Substring(5).Trim()
        if ($currentEvent -eq "delta") {
            $json = $data | ConvertFrom-Json
            $deltas.Add([string]$json.content)
        } elseif ($currentEvent -eq "done") {
            $done = $true
            break
        } elseif ($currentEvent -eq "error") {
            throw "stream error event: $data"
        }
    }
}

if (-not $done) {
    throw "stream did not receive done event"
}
if ($deltas.Count -le 0) {
    throw "stream did not receive delta events"
}

[pscustomobject]@{
    baseUrl = $base
    username = $username
    knowledgeBaseId = $kb.data.id
    events = $events
    deltaCount = $deltas.Count
    answerPreview = (($deltas -join "")).Substring(0, [Math]::Min(80, (($deltas -join "")).Length))
    status = "PASS"
} | ConvertTo-Json -Depth 8
