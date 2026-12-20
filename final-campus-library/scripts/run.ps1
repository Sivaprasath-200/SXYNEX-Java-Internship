param(
    [ValidateSet("run", "test", "compile")]
    [string]$Mode = "run"
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $ProjectRoot

try {
    $JdbcJar = Get-ChildItem -Path (Join-Path $ProjectRoot "lib") -Filter "postgresql-*.jar" -ErrorAction SilentlyContinue |
        Select-Object -First 1

    if (-not $JdbcJar) {
        Write-Error "PostgreSQL JDBC driver not found in 'lib\'. Download postgresql-42.7.5.jar into lib\ or build with Maven."
    }

    $MainOut = Join-Path $ProjectRoot "out\main"
    $TestOut = Join-Path $ProjectRoot "out\test"
    New-Item -ItemType Directory -Force -Path $MainOut | Out-Null
    New-Item -ItemType Directory -Force -Path $TestOut | Out-Null

    $MainSources = Get-ChildItem -Path (Join-Path $ProjectRoot "src\main\java") -Filter "*.java" -Recurse |
        ForEach-Object { $_.FullName }

    Write-Host "Compiling main sources with Java 17..." -ForegroundColor Cyan
    & javac --release 17 -encoding UTF-8 -cp $JdbcJar.FullName -d $MainOut $MainSources
    if ($LASTEXITCODE -ne 0) {
        throw "Main compilation failed."
    }

    if ($Mode -eq "compile") {
        Write-Host "Compilation succeeded -> $MainOut" -ForegroundColor Green
        exit 0
    }

    if ($Mode -eq "test") {
        $TestSources = Get-ChildItem -Path (Join-Path $ProjectRoot "src\test\java") -Filter "*.java" -Recurse |
            ForEach-Object { $_.FullName }
        $TestCp = "$MainOut;$($JdbcJar.FullName)"
        Write-Host "Compiling test sources..." -ForegroundColor Cyan
        & javac --release 17 -encoding UTF-8 -cp $TestCp -d $TestOut $TestSources
        if ($LASTEXITCODE -ne 0) {
            throw "Test compilation failed."
        }

        $RunCp = "$TestOut;$MainOut;$($JdbcJar.FullName)"
        Write-Host "Running ApplicationTestRunner..." -ForegroundColor Cyan
        & java -cp $RunCp com.swynex.library.ApplicationTestRunner
        exit $LASTEXITCODE
    }

    $AppCp = "$MainOut;$($JdbcJar.FullName)"
    Write-Host "Starting SWYNEX Smart Campus & Library Resource Management System..." -ForegroundColor Green
    & java -cp $AppCp com.swynex.library.Main
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
