param()
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$out = Join-Path $root 'build/classes'
New-Item -ItemType Directory -Force $out | Out-Null
$javac = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/javac.exe' } else { 'javac' }
$files = Get-ChildItem (Join-Path $root 'src/main/java'),(Join-Path $root 'src/test/java') -Recurse -Filter '*.java' | ForEach-Object FullName
& $javac --release 17 -encoding UTF-8 -d $out $files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host "Built $($files.Count) Java files into $out"
