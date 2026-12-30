param([string]$SigningKeystore,[string]$KeyAlias,[string]$BuildToolsVersion='37.0.0',[string]$Platform='android-34')
$ErrorActionPreference='Stop'
$sdk=$env:ANDROID_HOME
if(!$sdk){$sdk=$env:ANDROID_SDK_ROOT}
if(!$sdk){$sdk=Join-Path $env:LOCALAPPDATA 'Android\Sdk'}
if(!$env:JAVA_HOME){throw 'Set JAVA_HOME to JDK 17'}
$bt=Join-Path $sdk "build-tools\$BuildToolsVersion"
$android=Join-Path $sdk "platforms\$Platform\android.jar"
$javac=Join-Path $env:JAVA_HOME 'bin\javac.exe'
$jar=Join-Path $env:JAVA_HOME 'bin\jar.exe'
$dir=Join-Path $PSScriptRoot ("build\apk-"+[Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $dir,"$dir\classes","$dir\dex" -Force|Out-Null
function Check {if($LASTEXITCODE -ne 0){throw "Build command failed: $LASTEXITCODE"}}
& "$bt\aapt2.exe" compile --dir "$PSScriptRoot\res" -o "$dir\res.zip";Check
& "$bt\aapt2.exe" link -I $android --manifest "$PSScriptRoot\AndroidManifest.xml" -o "$dir\unsigned.apk" "$dir\res.zip";Check
& $javac -encoding UTF-8 -source 8 -target 8 -classpath $android -d "$dir\classes" (Get-ChildItem "$PSScriptRoot\src\*.java"|ForEach-Object FullName);Check
& "$bt\d8.bat" --min-api 26 --lib $android --output "$dir\dex" (Get-ChildItem "$dir\classes" -Recurse -Filter '*.class'|ForEach-Object FullName);Check
& $jar uf "$dir\unsigned.apk" -C "$dir\dex" classes.dex;Check
& "$bt\zipalign.exe" -f 4 "$dir\unsigned.apk" "$dir\aligned.apk";Check
if($SigningKeystore){
 if(!$KeyAlias -or !$env:WORKSHOP_KS_PASSWORD -or !$env:WORKSHOP_KEY_PASSWORD){throw 'Supply alias and passwords through environment variables'}
 if(!(Test-Path -LiteralPath $SigningKeystore -PathType Leaf)){throw 'Signing keystore missing'}
 $apk="$dir\WatchfaceWorkshop-signed.apk"
 & "$bt\apksigner.bat" sign --ks $SigningKeystore --ks-key-alias $KeyAlias --ks-pass env:WORKSHOP_KS_PASSWORD --key-pass env:WORKSHOP_KEY_PASSWORD --out $apk "$dir\aligned.apk";Check
 & "$bt\apksigner.bat" verify --verbose $apk;Check
}else{$apk="$dir\aligned.apk";Write-Host 'Unsigned APK; use -SigningKeystore for installation-ready output.'}
Get-FileHash $apk -Algorithm SHA256
