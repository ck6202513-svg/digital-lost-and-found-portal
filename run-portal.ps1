param(
    [ValidateSet("dev", "mysql")]
    [string]$Mode = "dev",
    [int]$Port = 8080
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
if (-not $ProjectRoot) { $ProjectRoot = Get-Location }

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  CampusFind 3D - Digital Lost & Found Portal Launcher" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

$M2Repo = Join-Path $env:USERPROFILE ".m2\repository"
if (-not (Test-Path $M2Repo)) {
    throw "Maven local cache not found at $M2Repo. Please install Maven or open in IntelliJ/VS Code."
}

$ClassesDir = Join-Path $ProjectRoot "target\classes"
New-Item -ItemType Directory -Force -Path $ClassesDir | Out-Null

# Collect deduplicated runtime jars (Spring Boot 3.5.x / Hibernate 6.6 / Spring Security 6.5)
$SkipDirs = @(
    "org\apache\maven", "org\codehaus\plexus", "org\eclipse\aether", "org\eclipse\sisu",
    "org\apache\httpcomponents", "org\apache\commons\commons-lang3", "commons-io", "commons-cli",
    "org\xerial\sqlite-jdbc", "org\hibernate\orm\hibernate-community-dialects",
    "org\junit", "org\mockito", "org\assertj", "org\springframework\boot\spring-boot-test",
    "org\springframework\spring-test", "org\hamcrest", "net\bytebuddy\byte-buddy-agent"
)
$SkipVers = @("3.3.5", "3.4.1", "6.3.4", "6.4.2", "6.0.23", "6.1.14", "6.2.1", "3.1.2.RELEASE", "2.2.224", "1.7.36", "1.7.30", "1.2.13", "1.4.14")

function Convert-VerKey([string]$v) {
    $parts = $v -split '[.\-]'
    return ($parts | ForEach-Object {
        if ($_ -match '^\d+$') { "{0:D6}" -f [int]$_ } else { $_ }
    }) -join "."
}

$ArtifactMap = @{}
Get-ChildItem -Path $M2Repo -Filter "*.jar" -Recurse | Where-Object {
    $_.Name -notlike "*-sources.jar" -and $_.Name -notlike "*-javadoc.jar"
} | ForEach-Object {
    $rel = $_.FullName.Substring($M2Repo.Length + 1)
    $segs = $rel.Split([IO.Path]::DirectorySeparatorChar)
    if ($segs.Length -ge 3) {
        $ver = $segs[$segs.Length - 2]
        $artDir = ($segs[0..($segs.Length - 3)] -join "\")
        $skip = $false
        foreach ($sd in $SkipDirs) { if ($artDir -like "*$sd*") { $skip = $true; break } }
        if (-not $skip -and ($SkipVers -notcontains $ver)) {
            $k = Convert-VerKey $ver
            if (-not $ArtifactMap.ContainsKey($artDir) -or $k -gt $ArtifactMap[$artDir].Key) {
                $ArtifactMap[$artDir] = @{ Key = $k; Path = $_.FullName }
            }
        }
    }
}

$JarList = $ArtifactMap.Values | ForEach-Object { $_.Path }
$Classpath = (@($ClassesDir) + $JarList) -join ";"

# Compile Java sources
Write-Host "[1/3] Compiling Java sources..." -ForegroundColor Yellow
$JavaFiles = Get-ChildItem -Path (Join-Path $ProjectRoot "src\main\java") -Filter "*.java" -Recurse | ForEach-Object {
    '"' + $_.FullName.Replace("\", "/") + '"'
}
$ArgFile = Join-Path $ProjectRoot "target\javac_args.txt"
$CpArg = '"' + $Classpath.Replace("\", "/") + '"'
$Utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$ArgLines = @("-parameters", "-cp", $CpArg, "-d", ('"' + $ClassesDir.Replace("\", "/") + '"')) + $JavaFiles
[System.IO.File]::WriteAllLines($ArgFile, $ArgLines, $Utf8NoBom)

& javac "@$ArgFile"
if ($LASTEXITCODE -ne 0) {
    throw "Compilation failed with exit code $LASTEXITCODE"
}

# Copy resources
Write-Host "[2/3] Syncing templates, CSS, JS, and config..." -ForegroundColor Yellow
$ResDir = Join-Path $ProjectRoot "src\main\resources"
Copy-Item -Path "$ResDir\*" -Destination $ClassesDir -Recurse -Force

# Launch Spring Boot application
Write-Host "[3/3] Starting Digital Lost & Found Portal on http://localhost:$Port (mode: $Mode)..." -ForegroundColor Green
Write-Host ""
Write-Host "  Open in browser: http://localhost:$Port" -ForegroundColor White
Write-Host "  Student Login  : aarav.sharma@campus.edu / Student@123" -ForegroundColor Cyan
Write-Host "  Admin Login    : admin@campus.edu        / Admin@123" -ForegroundColor Magenta
Write-Host "  Press Ctrl+C to stop the server." -ForegroundColor DarkGray
Write-Host ""

$RunArgFile = Join-Path $ProjectRoot "target\java_run.txt"
$AppArgs = @("-cp", $CpArg, "com.campus.lostfound.DigitalLostFoundApplication", "--server.port=$Port")
if ($Mode -eq "dev") {
    $AppArgs += "--spring.profiles.active=dev"
}
[System.IO.File]::WriteAllLines($RunArgFile, $AppArgs, $Utf8NoBom)

Set-Location $ProjectRoot
& java "@$RunArgFile"
