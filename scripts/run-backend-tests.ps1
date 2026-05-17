$ErrorActionPreference = "Stop"

Push-Location "$PSScriptRoot\..\backend"
try {
    . "$PSScriptRoot\use-dev-env.ps1"
    mvn test
} finally {
    Pop-Location
}
