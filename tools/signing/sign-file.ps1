param(
 [ValidateSet('Verify','Sign')][string]$Mode='Verify',
 [Parameter(Mandatory)][string]$File,
 [Parameter(Mandatory)][string]$SignToolPath,
 [string]$Thumbprint,
 [ValidateSet('CurrentUser','LocalMachine')][string]$Store='CurrentUser',
 [uri]$TimestampUrl
)
$ErrorActionPreference='Stop'
# Never select a certificate automatically or accept passwords/private keys on the command line.
$taskFile=(Get-Item -LiteralPath $File).FullName
$taskTool=(Get-Item -LiteralPath $SignToolPath).FullName
$taskToolSignature=Get-AuthenticodeSignature -LiteralPath $taskTool
if($taskToolSignature.Status -ne 'Valid' -or $taskToolSignature.SignerCertificate.Subject -notmatch 'Microsoft Corporation'){
 throw 'Use the genuine, validly Microsoft-signed SignTool from Windows SDK.'
}
if($Mode -eq 'Sign'){
 if($Thumbprint -notmatch '^[A-Fa-f0-9]{40}$'){throw 'Supply an explicitly authorized certificate thumbprint.'}
 if(-not $TimestampUrl -or $TimestampUrl.Scheme -notin @('http','https')){throw 'Supply the CA-approved RFC3161 timestamp URL.'}
 $taskCert=Get-Item -LiteralPath "Cert:/$Store/My/$Thumbprint"
 if(-not $taskCert.HasPrivateKey){throw 'The certificate has no accessible private-key provider.'}
 if($taskCert.Subject -eq $taskCert.Issuer){throw 'Self-signed publisher certificates are not accepted.'}
 if((Get-Date) -lt $taskCert.NotBefore -or (Get-Date) -gt $taskCert.NotAfter){throw 'Publisher certificate is outside its validity period.'}
 if('1.3.6.1.5.5.7.3.3' -notin @($taskCert.EnhancedKeyUsageList | ForEach-Object {$_.ObjectId.Value})){throw 'Code Signing EKU is required.'}
 $taskChain=[Security.Cryptography.X509Certificates.X509Chain]::new()
 try{
  $taskChain.ChainPolicy.RevocationMode=[Security.Cryptography.X509Certificates.X509RevocationMode]::Online
  $taskChain.ChainPolicy.ApplicationPolicy.Add([Security.Cryptography.Oid]::new('1.3.6.1.5.5.7.3.3'))
  if(-not $taskChain.Build($taskCert)){throw 'Publisher trust/revocation chain validation failed. Do not weaken validation.'}
 }finally{$taskChain.Dispose()}
 $taskArgs=@('sign','/v','/s','My','/sha1',$Thumbprint,'/fd','SHA256','/tr',$TimestampUrl.AbsoluteUri,'/td','SHA256','/d','ShinobiMate')
 if($Store -eq 'LocalMachine'){$taskArgs+='/sm'}
 & $taskTool @taskArgs $taskFile
 if($LASTEXITCODE -ne 0){throw "SignTool signing/timestamp failed or warned: exit $LASTEXITCODE"}
}
& $taskTool verify /pa /all /v /tw $taskFile
if($LASTEXITCODE -ne 0){throw "SignTool verification failed or warned: exit $LASTEXITCODE"}
$taskSignature=Get-AuthenticodeSignature -LiteralPath $taskFile
if($taskSignature.Status -ne 'Valid' -or -not $taskSignature.TimeStamperCertificate){throw 'Valid Authenticode and timestamp are required.'}
if($Thumbprint -and $taskSignature.SignerCertificate.Thumbprint -ne $Thumbprint){throw 'Unexpected signing certificate.'}
Get-FileHash -LiteralPath $taskFile -Algorithm SHA256
