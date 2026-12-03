param(
 [Parameter(Mandatory)][string]$ImageDir,
 [Parameter(Mandatory)][string]$SetupExe,
 [Parameter(Mandatory)][string]$OutputDir,
 [string[]]$AdditionalFiles=@()
)
$ErrorActionPreference='Stop'
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$taskFiles=@(Get-ChildItem -LiteralPath $ImageDir -Recurse -File | Where-Object Extension -in @('.exe','.dll','.sys','.ocx','.cpl','.scr'))
$taskFiles+=Get-Item -LiteralPath $SetupExe
foreach($taskExtra in $AdditionalFiles){$taskFiles+=Get-Item -LiteralPath $taskExtra}
$taskRows=@(foreach($taskFile in $taskFiles | Sort-Object FullName -Unique){
 $taskSignature=Get-AuthenticodeSignature -LiteralPath $taskFile.FullName
 [pscustomobject]@{Path=$taskFile.FullName;Bytes=$taskFile.Length;SHA256=(Get-FileHash -LiteralPath $taskFile.FullName -Algorithm SHA256).Hash;
  Status=$taskSignature.Status.ToString();SignatureType=$taskSignature.SignatureType.ToString();StatusMessage=$taskSignature.StatusMessage;
  Signer=$taskSignature.SignerCertificate.Subject;Issuer=$taskSignature.SignerCertificate.Issuer;
  Thumbprint=$taskSignature.SignerCertificate.Thumbprint;TimestampSigner=$taskSignature.TimeStamperCertificate.Subject}
})
$taskRows | Export-Csv -LiteralPath (Join-Path $OutputDir 'authenticode-inventory.csv') -NoTypeInformation -Encoding utf8
$taskRows | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath (Join-Path $OutputDir 'authenticode-inventory.json') -Encoding utf8
$taskRows | Group-Object Status | Select-Object Name,Count
$taskCerts=@(Get-ChildItem Cert:/CurrentUser/My,Cert:/LocalMachine/My -CodeSigningCert | Select-Object PSParentPath,Subject,Issuer,Thumbprint,NotBefore,NotAfter,HasPrivateKey)
ConvertTo-Json -InputObject $taskCerts -Depth 4 | Set-Content -LiteralPath (Join-Path $OutputDir 'code-signing-certificates.json') -Encoding utf8
Write-Output "Inspected $($taskRows.Count) native files; Code Signing certificates in accessible My stores: $($taskCerts.Count)"
