# Compila o NetworkCore no Windows. Requisitos: JDK 25 e Maven 3.9+.
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Error "Maven (mvn) não encontrado no PATH."
    exit 1
}
java -version
mvn -B -ntp clean package
Write-Host "Jar gerado:"
Get-ChildItem target\NetworkCore-*.jar
