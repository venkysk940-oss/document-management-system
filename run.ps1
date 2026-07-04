# DMS Run script for systems without Maven installed.
# It checks for H2 jar, downloads it if missing, compiles the sources, and launches the app.

$H2_VERSION = "2.2.224"
$JAR_NAME = "h2-$H2_VERSION.jar"
$DOWNLOAD_URL = "https://repo1.maven.org/maven2/com/h2database/h2/$H2_VERSION/$JAR_NAME"

# 1. Download H2 jar if not present
if (-not (Test-Path $JAR_NAME)) {
    Write-Host "Downloading H2 Database Driver ($JAR_NAME)..." -ForegroundColor Cyan
    Invoke-WebRequest -Uri $DOWNLOAD_URL -OutFile $JAR_NAME
}

# 2. Find all java source files
Write-Host "Locating Java source files..." -ForegroundColor Cyan
$Sources = Get-ChildItem -Path "src/main/java" -Filter "*.java" -Recurse | ForEach-Object { $_.FullName }
$Sources | Out-File -FilePath "sources.txt" -Encoding ascii

# 3. Create bin directory
if (-not (Test-Path "bin")) {
    New-Item -ItemType Directory -Path "bin" | Out-Null
}

# 4. Compile sources
Write-Host "Compiling project..." -ForegroundColor Cyan
javac -d bin -cp $JAR_NAME '@sources.txt'
if ($LASTEXITCODE -ne 0) {
    Write-Host "Compilation failed." -ForegroundColor Red
    Remove-Item "sources.txt" -ErrorAction SilentlyContinue
    exit $LASTEXITCODE
}

# 5. Copy resources to bin directory
if (Test-Path "src/main/resources") {
    Copy-Item -Path "src/main/resources\*" -Destination "bin" -Recurse -Force
}

# 6. Clean up temp files
Remove-Item "sources.txt" -ErrorAction SilentlyContinue

# 6. Run Main Class
Write-Host "Launching Document Management System..." -ForegroundColor Green
java -cp "bin;$JAR_NAME" com.dms.Main
