<#
.SYNOPSIS
 Authenticode-sign ShinobiMate release binaries (opt-in). See docs/release/CODE-SIGNING.md.

.DESCRIPTION
 Signs every unsigned .exe/.dll under the given directories, plus any explicitly named file
 (Inno Setup passes its temporary Setup/uninstaller files this way), then verifies each one.
 Files that already carry a valid vendor signature (the Java runtime, Microsoft CRT) are left alone.

 Exactly one certificate source:
   -CertThumbprint          certificate in the Windows store (USB token, cloud-HSM virtual card,
                            or an imported PFX). Uses signtool when available, else PowerShell.
   -PfxPath                 PFX file; password ONLY from $env:SHINOBIMATE_PFX_PASSWORD
                            (never on a command line). Signed in-process with PowerShell.
   -TrustedSigningMetadata  Azure Artifact Signing (formerly Trusted Signing) metadata.json,
   -TrustedSigningDlib      with its Azure.CodeSigning.Dlib.dll. Requires signtool 10.0.22621+.

 -VerifyOnly checks signatures without signing.
 -TestCertificate / -NoTimestamp exist for offline dry-runs with a throwaway certificate only:
 they accept an untrusted chain (still requiring the expected signer) and skip the timestamp.
#>
param(
 [Parameter(Mandatory)][string[]]$Target,
 [string]$CertThumbprint,
 [string]$PfxPath,
 [string]$TrustedSigningMetadata,
 [string]$TrustedSigningDlib,
 [string]$SignTool=$env:SHINOBIMATE_SIGNTOOL,
 [string]$TimestampUrl,
 [string]$Description='ShinobiMate',
 [string]$DescriptionUrl='https://github.com/ahmadmol/shinobi-mate',
 [switch]$VerifyOnly,
 [switch]$NoTimestamp,
 [switch]$TestCertificate
)
$ErrorActionPreference='Stop'

$modes=@($CertThumbprint,$PfxPath,$TrustedSigningMetadata | Where-Object {$_})
if($modes.Count -ne 1){throw 'Give exactly one certificate source: -CertThumbprint, -PfxPath or -TrustedSigningMetadata (+ -TrustedSigningDlib).'}
if($TrustedSigningMetadata -and -not $TrustedSigningDlib){throw '-TrustedSigningMetadata needs -TrustedSigningDlib (Azure.CodeSigning.Dlib.dll).'}
if(-not $TimestampUrl){$TimestampUrl=if($TrustedSigningMetadata){'http://timestamp.acs.microsoft.com'}else{'http://timestamp.digicert.com'}}
if($TestCertificate){Write-Warning 'TEST CERTIFICATE MODE: untrusted chains are accepted. Never ship these files.'}

function Find-SignTool {
 if($SignTool){if(Test-Path -LiteralPath $SignTool){return (Resolve-Path -LiteralPath $SignTool).Path};throw "signtool not found at $SignTool"}
 $onPath=Get-Command signtool.exe -ErrorAction SilentlyContinue
 if($onPath){return $onPath.Source}
 $candidates=@()
 foreach($kits in @("${env:ProgramFiles(x86)}\Windows Kits\10\bin","$env:ProgramFiles\Windows Kits\10\bin")){
  if(Test-Path -LiteralPath $kits){$candidates+=Get-ChildItem -LiteralPath $kits -Directory | Where-Object {$_.Name -match '^\d+\.\d+\.\d+\.\d+$'} | ForEach-Object {Join-Path $_.FullName 'x64\signtool.exe'}}
 }
 $nuget=Join-Path $env:USERPROFILE '.nuget\packages\microsoft.windows.sdk.buildtools'
 if(Test-Path -LiteralPath $nuget){$candidates+=Get-ChildItem -LiteralPath $nuget -Recurse -Filter signtool.exe | Where-Object {$_.FullName -match '\\x64\\'} | ForEach-Object FullName}
 $found=$candidates | Where-Object {Test-Path -LiteralPath $_} | Sort-Object {[version]([regex]::Match($_,'\d+\.\d+\.\d+\.\d+').Value)} -Descending | Select-Object -First 1
 return $found
}

function Get-Thumbprint {
 if($CertThumbprint){return ($CertThumbprint -replace '[^0-9A-Fa-f]','').ToUpperInvariant()}
 if($PfxPath){return $script:Pfx.Thumbprint.ToUpperInvariant()}
 return $null  # Artifact Signing rotates short-lived certificates; trust is checked instead.
}

# Collect targets: explicit files always; directories contribute .exe/.dll files.
$files=New-Object System.Collections.Generic.List[string]
foreach($t in $Target){
 $full=[IO.Path]::GetFullPath($t)
 if(Test-Path -LiteralPath $full -PathType Container){
  # Filter by extension explicitly: -Include is unreliable with -LiteralPath in Windows PowerShell 5.1.
  Get-ChildItem -LiteralPath $full -Recurse -File | Where-Object {$_.Extension -in '.exe','.dll'} | ForEach-Object {$files.Add($_.FullName)}
 } elseif(Test-Path -LiteralPath $full -PathType Leaf){$files.Add($full)}
 else{throw "Target not found: $full"}
}
if($files.Count -eq 0){throw 'No files to sign or verify'}

if($PfxPath){
 if(-not $env:SHINOBIMATE_PFX_PASSWORD){throw 'Set $env:SHINOBIMATE_PFX_PASSWORD in this session (it is never accepted as a parameter).'}
 $secure=ConvertTo-SecureString $env:SHINOBIMATE_PFX_PASSWORD -AsPlainText -Force
 $script:Pfx=New-Object Security.Cryptography.X509Certificates.X509Certificate2((Resolve-Path -LiteralPath $PfxPath).Path,$secure,[Security.Cryptography.X509Certificates.X509KeyStorageFlags]::UserKeySet)
 if(-not $script:Pfx.HasPrivateKey){throw 'The PFX has no private key'}
}
$expected=Get-Thumbprint

function Test-Signed([string]$file){
 $s=Get-AuthenticodeSignature -LiteralPath $file
 if(-not $s.SignerCertificate){return $false}
 if($s.Status -eq 'Valid'){return $true}
 return [bool]($TestCertificate -and $expected -and $s.SignerCertificate.Thumbprint -eq $expected)
}

# Publisher checks (from tools/signing/README.md): a real, in-date, chain-trusted Code Signing certificate.
function Assert-PublisherCertificate($cert){
 if($TestCertificate){return}
 if($cert.Subject -eq $cert.Issuer){throw 'Self-signed certificates are not accepted for release signing.'}
 $now=Get-Date
 if($now -lt $cert.NotBefore -or $now -gt $cert.NotAfter){throw "Certificate is outside its validity period ($($cert.NotBefore) - $($cert.NotAfter))."}
 if('1.3.6.1.5.5.7.3.3' -notin @($cert.EnhancedKeyUsageList | ForEach-Object {$_.ObjectId})){throw 'The certificate has no Code Signing usage (EKU 1.3.6.1.5.5.7.3.3).'}
 $chain=New-Object Security.Cryptography.X509Certificates.X509Chain
 try{
  $chain.ChainPolicy.RevocationMode=[Security.Cryptography.X509Certificates.X509RevocationMode]::Online
  $null=$chain.ChainPolicy.ApplicationPolicy.Add((New-Object Security.Cryptography.Oid '1.3.6.1.5.5.7.3.3'))
  if(-not $chain.Build($cert)){throw ('Certificate chain/revocation check failed: '+(($chain.ChainStatus | ForEach-Object StatusInformation) -join '; '))}
 }finally{$chain.Dispose()}
}
function Assert-GenuineSignTool([string]$path){
 $s=Get-AuthenticodeSignature -LiteralPath $path
 if($s.Status -ne 'Valid' -or $s.SignerCertificate.Subject -notmatch 'O=Microsoft Corporation'){throw "Refusing ${path}: not a validly Microsoft-signed signtool.exe."}
}

try{
 if(-not $VerifyOnly){
  # Never re-sign vendor files; only files with no valid signature are ours to sign.
  $toSign=@($files | Where-Object {-not (Test-Signed $_)})
  if($toSign.Count -eq 0){Write-Output 'Nothing to sign: every target already has a valid signature.'}
  else{
   # jpackage writes its launcher read-only; signing rewrites the file, so lift the flag and restore it after.
   $readOnly=@($toSign | Where-Object {(Get-Item -LiteralPath $_).IsReadOnly})
   foreach($f in $readOnly){(Get-Item -LiteralPath $f).IsReadOnly=$false}
   try{
   $tool=Find-SignTool
   if($tool){Assert-GenuineSignTool $tool}
   if($TrustedSigningMetadata -and -not $tool){throw 'Azure Artifact Signing needs signtool.exe (Windows SDK 10.0.22621+). Install the Windows SDK "Signing Tools" or pass -SignTool.'}
   $cert=$null;$machineStore=$false
   if($PfxPath){$cert=$script:Pfx}
   elseif($CertThumbprint){
    $cert=Get-ChildItem Cert:\CurrentUser\My | Where-Object {$_.Thumbprint -eq $expected -and $_.HasPrivateKey} | Select-Object -First 1
    if(-not $cert){$cert=Get-ChildItem Cert:\LocalMachine\My | Where-Object {$_.Thumbprint -eq $expected -and $_.HasPrivateKey} | Select-Object -First 1;$machineStore=[bool]$cert}
    if(-not $cert){throw "No certificate with a private key and thumbprint $expected in CurrentUser\My or LocalMachine\My"}
   }
   if($cert){Assert-PublisherCertificate $cert}
   if($tool -and -not $PfxPath){
    $toolArgs=@('sign','/fd','SHA256','/d',$Description,'/du',$DescriptionUrl)
    if(-not $NoTimestamp){$toolArgs+=@('/tr',$TimestampUrl,'/td','SHA256')}
    if($TrustedSigningMetadata){$toolArgs+=@('/dlib',(Resolve-Path -LiteralPath $TrustedSigningDlib).Path,'/dmdf',(Resolve-Path -LiteralPath $TrustedSigningMetadata).Path)}
    else{$toolArgs+=@('/s','My','/sha1',$expected);if($machineStore){$toolArgs+='/sm'}}
    $attempt=0
    do{
     $attempt++
     & $tool @toolArgs @toSign
     $ok=$LASTEXITCODE -eq 0
     if(-not $ok -and $attempt -lt 3){Write-Warning "signtool failed (attempt $attempt); retrying in 5 s (timestamp servers are sometimes busy)";Start-Sleep -Seconds 5}
    }until($ok -or $attempt -ge 3)
    if(-not $ok){throw "signtool failed with exit code $LASTEXITCODE"}
   } else {
    foreach($f in $toSign){
     $attempt=0
     do{
      $attempt++
      $params=@{LiteralPath=$f;Certificate=$cert;HashAlgorithm='SHA256';IncludeChain='NotRoot'}
      if(-not $NoTimestamp){$params.TimestampServer=$TimestampUrl}
      $result=Set-AuthenticodeSignature @params
      $ok=$result.SignerCertificate -and $result.SignerCertificate.Thumbprint -eq $cert.Thumbprint
      if(-not $ok -and $attempt -lt 3){Write-Warning "Signing $f failed ($($result.StatusMessage)); retrying in 5 s";Start-Sleep -Seconds 5}
     }until($ok -or $attempt -ge 3)
     if(-not $ok){throw "Signing failed for ${f}: $($result.StatusMessage)"}
    }
   }
   }finally{foreach($f in $readOnly){(Get-Item -LiteralPath $f).IsReadOnly=$true}}
   Write-Output "Signed $($toSign.Count) file(s)."
  }
 }

 $bad=@()
 foreach($f in $files){
  $s=Get-AuthenticodeSignature -LiteralPath $f
  if(-not (Test-Signed $f)){$bad+="$f [$($s.Status)] $($s.StatusMessage)";continue}
  if(-not $NoTimestamp -and $expected -and $s.SignerCertificate.Thumbprint -eq $expected -and -not $s.TimeStamperCertificate){$bad+="$f [no timestamp]"}
 }
 if($bad){throw ("Signature check failed:`n  "+($bad -join "`n  "))}
 Write-Output "PASS signatures: $($files.Count) file(s) verified."
}finally{
 if($script:Pfx){$script:Pfx.Dispose()}
}
