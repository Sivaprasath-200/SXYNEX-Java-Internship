$ErrorActionPreference = "Stop"

$RootDir = Split-Path -Parent $PSScriptRoot
$MainOut = Join-Path $RootDir "out\main"
$TestOut = Join-Path $RootDir "out\test"
$DriverJar = Join-Path $RootDir "lib\postgresql-42.7.5.jar"

New-Item -ItemType Directory -Force -Path $MainOut, $TestOut | Out-Null

$MainSources = Get-ChildItem -Path (Join-Path $RootDir "src\main\java") -Recurse -Filter "*.java" |
    ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d $MainOut -cp $DriverJar $MainSources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$TestSources = Get-ChildItem -Path (Join-Path $RootDir "src\test\java") -Recurse -Filter "*.java" |
    ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d $TestOut -cp "$MainOut;$DriverJar" $TestSources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

java -cp "$TestOut;$MainOut;$DriverJar" com.swynex.dbapp.ApplicationTestRunner $args
