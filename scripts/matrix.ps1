param([long]$Events=5000000)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$out=Join-Path $root 'build/classes'
$java=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME 'bin/java.exe'}else{'java'}
$reports=Join-Path $root 'reports'
New-Item -ItemType Directory -Force $reports | Out-Null
foreach($traffic in @('steady','burst')){
  foreach($readers in @(1,4,8)){
    $log=Join-Path $reports "${traffic}-${readers}-${Events}.txt"
    & $java -cp $out atomicbook.Main benchmark "--events=$Events" "--traffic=$traffic" "--readers=$readers" '--paced=true' 2>&1 | Tee-Object -FilePath $log
    if($LASTEXITCODE -ne 0){exit $LASTEXITCODE}
  }
}
