param([string]$Compiler='C:\Program Files (x86)\Inno Setup 6\ISCC.exe',
 # Optional code signing (docs/release/CODE-SIGNING.md): same certificate source as build-portable.ps1.
 [string]$CertThumbprint,[string]$PfxPath,[string]$TrustedSigningMetadata,[string]$TrustedSigningDlib,[string]$SignTool,[string]$TimestampUrl,
 # Dry-run overrides (default: the real release image and dist/).
 [string]$PortableRoot,[string]$OutputRoot,[switch]$TestCertificate,[switch]$NoTimestamp)
$ErrorActionPreference='Stop'
$taskRoot=[IO.Path]::GetFullPath((Split-Path $PSScriptRoot -Parent))
if(-not(Test-Path -LiteralPath $Compiler)){throw 'Install official Inno Setup 6.7.3, including ISCC.exe. Expected path: C:\Program Files (x86)\Inno Setup 6\ISCC.exe. See tools/installer/README.md. No compiler is downloaded automatically.'}
$taskPortable=if($PortableRoot){[IO.Path]::GetFullPath($PortableRoot)}else{Join-Path $taskRoot 'output/release-image/ShinobiMate-Portable'}
$taskOutput=if($OutputRoot){[IO.Path]::GetFullPath($OutputRoot)}else{Join-Path $taskRoot 'dist'}
if(-not(Test-Path "$taskPortable/ShinobiMate.exe")){throw 'Run tools/build-portable.ps1 first'}
$taskMetadata=ConvertFrom-StringData ([IO.File]::ReadAllText((Join-Path $taskPortable 'app/build-info.properties')))
$taskNumeric=$taskMetadata.version.Split('-')[0]
$taskIsccArgs=@("/DPortableRoot=$taskPortable","/DOutputRoot=$taskOutput","/DAppRelease=$($taskMetadata.version)","/DNumericVersion=$taskNumeric","/DPublisher=$($taskMetadata.publisher)")

$taskSigning=[bool]($CertThumbprint -or $PfxPath -or $TrustedSigningMetadata)
$taskSign=@{}
if($taskSigning){
 foreach($taskKey in 'CertThumbprint','PfxPath','TrustedSigningMetadata','TrustedSigningDlib','SignTool','TimestampUrl'){
  $taskValue=Get-Variable -Name $taskKey -ValueOnly
  if($taskValue){$taskSign[$taskKey]=$taskValue}
 }
 if($TestCertificate){$taskSign.TestCertificate=$true}
 if($NoTimestamp){$taskSign.NoTimestamp=$true}
 # The payload must already be signed by the portable build; never wrap unsigned binaries in a signed Setup.
 & (Join-Path $PSScriptRoot 'sign-release.ps1') -Target $taskPortable -VerifyOnly @taskSign
 # Inno signs Setup.exe and the uninstaller by running this command ($f = file, $q = quote).
 # It calls sign-release.ps1, so PFX passwords stay in $env:SHINOBIMATE_PFX_PASSWORD (inherited), never on a command line.
 $taskCommand='powershell.exe -NoProfile -NonInteractive -File $q'+(Join-Path $PSScriptRoot 'sign-release.ps1')+'$q -Target $f'
 foreach($taskKey in $taskSign.Keys){
  $taskValue=$taskSign[$taskKey]
  if($taskValue -is [bool]){$taskCommand+=" -$taskKey"}
  else{
   if($taskKey -in 'PfxPath','TrustedSigningMetadata','TrustedSigningDlib','SignTool'){$taskValue=[IO.Path]::GetFullPath($taskValue)}
   if("$taskValue" -match '["$]'){throw "Unsupported character in -$taskKey"}
   $taskCommand+=" -$taskKey `$q$taskValue`$q"
  }
 }
 $taskIsccArgs+=@('/DReleaseSignTool=shinobisign',"/Sshinobisign=$taskCommand")
} else {
 Write-Warning 'UNSIGNED installer: Smart App Control will block it and SmartScreen will warn. See docs/release/CODE-SIGNING.md.'
}

& $Compiler @taskIsccArgs (Join-Path $taskRoot 'tools/installer/ShinobiMate.iss')
if($LASTEXITCODE -ne 0){throw 'Installer compilation failed'}
$taskSetup=Join-Path $taskOutput "ShinobiMate-Setup-$($taskMetadata.version).exe"
if($taskSigning){& (Join-Path $PSScriptRoot 'sign-release.ps1') -Target $taskSetup -VerifyOnly @taskSign}
if(-not $OutputRoot){& (Join-Path $PSScriptRoot 'write-checksums.ps1')}
