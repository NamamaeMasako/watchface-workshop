$ErrorActionPreference='Stop'
if(!$env:JAVA_HOME){throw 'Set JAVA_HOME to JDK 17'}
$java=Join-Path $env:JAVA_HOME 'bin\java.exe'
$javac=Join-Path $env:JAVA_HOME 'bin\javac.exe'
$dir=Join-Path $PSScriptRoot ("build\tests-"+[Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $dir -Force|Out-Null
$fixture=Join-Path $PSScriptRoot 'fixtures\space-orbit.face'
# Second offline fixture is the same generic art with another ID. Never install it.
$file2=Join-Path $dir 'synthetic-id.face'
$bytes=[IO.File]::ReadAllBytes($fixture);$id=[Text.Encoding]::ASCII.GetBytes('120930123102');[Array]::Copy($id,0,$bytes,40,12);[IO.File]::WriteAllBytes($file2,$bytes)
$sources=Get-ChildItem "$PSScriptRoot\src\*.java"|Where-Object { $_.Name -notin @('MainActivity.java','Band7Gatt.java') }|ForEach-Object FullName
$tests=Get-ChildItem "$PSScriptRoot\tests\*.java"|ForEach-Object FullName
& $javac -encoding UTF-8 -d $dir $sources $tests;if($LASTEXITCODE){throw 'compile failed'}
& $java -cp $dir com.watchfacebridge.preview.DirectTest;if($LASTEXITCODE){throw 'DirectTest failed'}
& $java -cp $dir com.watchfacebridge.preview.TransferTest $fixture;if($LASTEXITCODE){throw 'TransferTest failed'}
& $java -cp $dir com.watchfacebridge.preview.PreviewTest $fixture $file2;if($LASTEXITCODE){throw 'PreviewTest failed'}
& $java -cp $dir com.watchfacebridge.preview.HistoryTest $fixture $file2;if($LASTEXITCODE){throw 'HistoryTest failed'}
& $java -cp $dir com.watchfacebridge.preview.ImportTest $fixture;if($LASTEXITCODE){throw 'ImportTest failed'}

& $java -cp $dir com.watchfacebridge.preview.BandDevicesTest;if($LASTEXITCODE){throw 'BandDevicesTest failed'}

Push-Location $PSScriptRoot
try { & $java -cp $dir com.watchfacebridge.preview.MultiModelTest;if($LASTEXITCODE){throw 'MultiModelTest failed'} } finally {Pop-Location}
Push-Location $PSScriptRoot;try { & $java -cp $dir com.watchfacebridge.preview.Band7ProtocolTest;if($LASTEXITCODE){throw "Band7ProtocolTest failed"} } finally {Pop-Location}

& $java -cp $dir com.watchfacebridge.preview.PairingScopeTest;if($LASTEXITCODE){throw "PairingScopeTest failed"}
