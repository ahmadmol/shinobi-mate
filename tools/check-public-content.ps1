param([Parameter(Mandatory=$true)][string]$Root)
# Fails a public build if it contains any character pack that is not on conf/public-packs.txt,
# or any folder name/manifest that references known third-party franchises.
$ErrorActionPreference='Stop'
$repo=[IO.Path]::GetFullPath((Split-Path $PSScriptRoot -Parent))
$allowed=@(Get-Content -LiteralPath (Join-Path $repo 'conf/public-packs.txt') -Encoding utf8 | ForEach-Object {$_.Trim()} | Where-Object {$_ -and -not $_.StartsWith('#')})
$blockedWords='naruto','sasuke','gojo','sukuna','asta','blackclover','jujutsu','eren','titan','shippuden','tomandjerry','^tom$','^jerry$'
$img=Join-Path $Root 'img'
$problems=@()
if(Test-Path -LiteralPath $img){
 foreach($pack in Get-ChildItem -LiteralPath $img -Directory){
  if($allowed -notcontains $pack.Name){$problems+="Pack not on public allowlist: $($pack.Name)"}
  foreach($word in $blockedWords){if($pack.Name.ToLowerInvariant() -match $word){$problems+="Pack name matches a third-party franchise ($word): $($pack.Name)"}}
  $manifest=Join-Path $pack.FullName 'manifest.json'
  if(Test-Path -LiteralPath $manifest){
   $text=(Get-Content -LiteralPath $manifest -Raw -Encoding utf8).ToLowerInvariant()
   foreach($word in 'naruto','sasuke','gojo','sukuna','black clover','jujutsu','attack on titan','tom and jerry'){if($text.Contains($word)){$problems+="Manifest mentions a third-party franchise ($word): $($pack.Name)"}}
  }
 }
}
if($problems.Count -gt 0){$problems | ForEach-Object {Write-Error $_ -ErrorAction Continue};throw "Public content check failed ($($problems.Count) problem(s))."}
Write-Output "Public content check passed: $((Get-ChildItem -LiteralPath $img -Directory -ErrorAction SilentlyContinue).Count) pack(s), all allowlisted."
