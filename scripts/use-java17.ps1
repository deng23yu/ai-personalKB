$jdk = Resolve-Path "$PSScriptRoot\..\.jdks\temurin-17"
$env:JAVA_HOME = $jdk.Path
$env:Path = "$($jdk.Path)\bin;" + (($env:Path -split ';' | Where-Object { $_ -and $_ -ne "$($jdk.Path)\bin" }) -join ';')

Write-Host "JAVA_HOME=$env:JAVA_HOME"
java -version
