param([string]$Suite='baseline')
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$out=Join-Path $root 'build/classes'
$java=if($env:JAVA_HOME){ Join-Path $env:JAVA_HOME 'bin/java.exe' }else{'java'}
& $java -cp $out atomicbook.TestMain $Suite
exit $LASTEXITCODE
