$ErrorActionPreference = "Stop"

$RootDir = Split-Path -Parent $PSScriptRoot
$OutDir = Join-Path $RootDir "out\main"
$DriverJar = Join-Path $RootDir "lib\postgresql-42.7.5.jar"

if (-not (Test-Path $DriverJar)) {
    throw "PostgreSQL JDBC driver not found at $DriverJar"
}

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

$Sources = Get-ChildItem -Path (Join-Path $RootDir "src\main\java") -Recurse -Filter "*.java" |
    ForEach-Object { $_.FullName }

javac -encoding UTF-8 -d $OutDir -cp $DriverJar $Sources
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

$Classpath = "$OutDir;$DriverJar"
java -cp $Classpath com.swynex.dbapp.Main $args
