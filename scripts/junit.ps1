param()
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$out=Join-Path $root 'build/classes'
$jar=Join-Path $root 'lib/junit-platform-console-standalone.jar'
if(!(Test-Path $jar)){throw 'Provide a local JUnit 5 standalone console jar in lib/; no downloads.'}
$javac=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME 'bin/javac.exe'}else{'javac'}
$java=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME 'bin/java.exe'}else{'java'}
& $javac --release 17 -cp "$out;$jar" -d $out (Join-Path $root 'src/junit/java/atomicbook/JUnitAdapter.java')
if($LASTEXITCODE -ne 0){exit $LASTEXITCODE}
& $java -jar $jar execute --class-path $out --select-class atomicbook.JUnitAdapter
exit $LASTEXITCODE
