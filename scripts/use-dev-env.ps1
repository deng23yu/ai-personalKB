$jdk = Resolve-Path "$PSScriptRoot\..\.jdks\temurin-17"
$maven = Resolve-Path "$PSScriptRoot\..\.tools\apache-maven-3.9.9"

$env:JAVA_HOME = $jdk.Path
$env:MAVEN_HOME = $maven.Path

$javaBin = "$($jdk.Path)\bin"
$mavenBin = "$($maven.Path)\bin"
$remainingPath = $env:Path -split ';' | Where-Object {
    $_ -and $_ -ne $javaBin -and $_ -ne $mavenBin
}
$env:Path = "$javaBin;$mavenBin;" + ($remainingPath -join ';')

Write-Host "JAVA_HOME=$env:JAVA_HOME"
Write-Host "MAVEN_HOME=$env:MAVEN_HOME"
java -version
mvn -version
