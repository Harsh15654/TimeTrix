# Smart ITCA - runs the independent clash-proof harness on the scheduling engine.
# Needs only the JDK (javac). No database, no Spring, nothing is changed.
# Run from D:\TimeTableGenerator\backend\timetable-backend
$ErrorActionPreference = "Stop"
$src = "src\main\java\com\itca\timetable"
$out = Join-Path $env:TEMP "itca-clash-proof"
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Force $out | Out-Null

$files = @()
$files += Get-ChildItem "$src\enums" -Filter *.java | ForEach-Object { $_.FullName }
$files += (Resolve-Path "$src\entity\RoomType.java").Path
$files += (Resolve-Path "$src\entity\SubjectType.java").Path
$files += Get-ChildItem "$src\service\scheduler" -Filter *.java | ForEach-Object { $_.FullName }
$files += (Resolve-Path "tools\SolverClashProof.java").Path

javac -d $out $files
if ($LASTEXITCODE -ne 0) { Write-Host "Compile failed" -ForegroundColor Red; exit 1 }

java -cp $out SolverClashProof
exit $LASTEXITCODE
