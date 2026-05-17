param(
    [string]$BaseUrl = "http://127.0.0.1:18080/api",
    [string]$Password = "Password123"
)

$ErrorActionPreference = "Stop"
$base = $BaseUrl.TrimEnd("/")
$suffix = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$username = "smoke_$suffix"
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
    nickname = "Smoke Test"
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
    name = "Smoke KB $suffix"
    description = "Created by smoke-test.ps1"
}
Assert-Ok -Response $kb -Step "create knowledge base"

$question = "What can this personal knowledge base system do?"
$firstAsk = Invoke-Api -Method "POST" -Path "/kbs/$($kb.data.id)/chat/ask" -Headers $headers -Body @{
    question = $question
    topK = 3
}
Assert-Ok -Response $firstAsk -Step "first ask"

$secondAsk = Invoke-Api -Method "POST" -Path "/kbs/$($kb.data.id)/chat/ask" -Headers $headers -Body @{
    sessionId = $firstAsk.data.sessionId
    question = $question
    topK = 3
}
Assert-Ok -Response $secondAsk -Step "second ask"

if ($secondAsk.data.cached -ne $true) {
    throw "qa cache check failed: second ask expected cached=true, actual=$($secondAsk.data.cached)"
}

$sessions = Invoke-Api -Method "GET" -Path "/chats?pageNo=1&pageSize=10" -Headers $headers -Body $null
Assert-Ok -Response $sessions -Step "chat sessions"

$messages = Invoke-Api -Method "GET" -Path "/chats/$($firstAsk.data.sessionId)/messages?pageNo=1&pageSize=10" -Headers $headers -Body $null
Assert-Ok -Response $messages -Step "chat messages"

[pscustomobject]@{
    baseUrl = $base
    username = $username
    knowledgeBaseId = $kb.data.id
    firstAskCached = $firstAsk.data.cached
    secondAskCached = $secondAsk.data.cached
    sessionTotal = $sessions.data.total
    messageTotal = $messages.data.total
    status = "PASS"
} | ConvertTo-Json -Depth 8
