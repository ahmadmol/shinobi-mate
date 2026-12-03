# ShinobiMate Windows signing runbook

> **Update 3 Dec 2026:** the build now automates this runbook. See `tools/sign-release.ps1` and
> [docs/release/CODE-SIGNING.md](../../docs/release/CODE-SIGNING.md). It applies the same certificate
> checks as `sign-file.ps1` (no self-signed certificates, Code Signing EKU, validity period, online
> chain/revocation, genuine Microsoft signtool). It also replaces the "patch the DLL inside the JAR"
> step below: the x64 JNA DLL now ships signed in `app/native/`, and the launcher loads it from there.
> The steps below remain the manual audit and QA checklist (step 7 in particular).

This is a release-only workflow. It does not change application logic or Windows security settings. Do not use self-signed certificates, trust-store imports, policy exceptions or execution-policy overrides as a production trust solution. Never put signing passwords, tokens or private keys in Git or command arguments.

## Required inputs before signing

* Microsoft Windows SDK SignTool (verify its Microsoft Authenticode signature).
* An explicitly authorized publisher identity and publicly trusted Code Signing certificate/private-key provider. Select the exact certificate thumbprint; no automatic certificate selection. An external token/HSM/cloud service may require provider software and interactive authorization. A certificate present in a local trust store alone does not prove public CA trust or authority to sign.
* A CA-supported RFC3161 timestamp endpoint. Use SHA-256 for file and timestamp digests. `/sha1` below selects the certificate by thumbprint; it does **not** select the signature digest.
* A new, empty release staging directory outside the frozen unsigned image, with a publisher-approved signing plan for third-party native components. Keep vendor notices and licenses. Do not overwrite vendor signatures already marked Valid.

## Order of operations

1. Copy the validated portable image to a new staging directory. Record its pre-sign SHA-256 manifest. Keep the original image/ZIP/Setup unchanged.
2. Sign `ShinobiMate.exe` using the helper below. Audit every native component, including native libraries nested inside JARs. Current unsigned nested entries are exactly:

```
com/sun/jna/win32-x86-64/jnidispatch.dll
com/sun/jna/win32-x86/jnidispatch.dll
com/sun/jna/win32-aarch64/jnidispatch.dll
```

All three are packaged, although this candidate targets x64. Prefer an appropriate upstream-signed distribution or, after approval of licensing/provenance and publisher responsibility, sign the extracted DLLs with the authorized publisher identity and replace those exact ZIP entries in the **staged** `app/ShinobiMate.jar`. Preserve all other entries; do not alter Java classes. Verify each signed DLL after re-extraction. Check for existing Java JAR signatures before modifying the archive; do not silently invalidate them. JAR signing with `jarsigner` does not replace Authenticode signing of a DLL loaded by Windows. Do not merely sign an extracted audit copy and leave the packaged bytes unsigned.

3. Re-inventory the staged image and all embedded native libraries. Resolve any NotSigned/HashMismatch/NotTrusted status; runtime vendor signatures should remain Valid. Signing the launcher alone is insufficient. The current Windows runtime binaries and FlatLaf native entries already have valid vendor signatures.
4. Build the portable ZIP from that staged signed image. Verify ZIP CRC, re-extract to a new location and verify the exact EXE/DLL/JAR bytes. Hash the final ZIP only after signing.
5. Compile Inno with the opt-in `ReleaseSignTool` macro and an explicit named signing command. `SignedUninstaller=yes` signs the generated uninstaller and protects temporary self-copies. The unsigned historical build did not have this option enabled. Merely signing the final Setup after an unsigned compile does not fix the embedded uninstaller.
6. Verify the final Setup, generated signed-uninstaller cache (including its non-EXE cache extension), installed `unins*.exe` and installed native payload. Capture signed identity, valid timestamp and chain verification for the same final bytes. Do not alter the binaries after signing; regenerate all SHA-256 checksums afterward.
7. On this device with its existing protections enabled, test exact signed Setup install → app launch → running upgrade → uninstall, including uninstaller temporary copies. Use a separate QA identity/profile first; preserve the real installation. Then test final production identity on clean Windows10/11 devices and confirm Code Integrity has no relevant new block events. Passing Authenticode alone does not certify every App Control policy or installation behavior.

## Store-backed signing / verification

Run in an ordinary approved release PowerShell environment. No policy bypass is part of these commands. Replace the paths/thumbprint/URL with authorized values.

```powershell
$releaseTool = 'C:/Program Files (x86)/Windows Kits/10/bin/<SDK-version>/x64/signtool.exe'
$releaseThumbprint = '<40-hex authorized publisher certificate thumbprint>'
$releaseTimestamp = '<CA-supported RFC3161 URL>'
$releaseImage = 'C:/release-staging/ShinobiMate-Portable'

& tools/signing/sign-file.ps1 -Mode Sign -File "$releaseImage/ShinobiMate.exe" `
  -SignToolPath $releaseTool -Thumbprint $releaseThumbprint `
  -Store CurrentUser -TimestampUrl $releaseTimestamp

& tools/signing/sign-file.ps1 -Mode Verify -File "$releaseImage/ShinobiMate.exe" `
  -SignToolPath $releaseTool -Thumbprint $releaseThumbprint
```

The helper checks certificate validity, Code Signing EKU, accessible key provider and online chain/revocation, then rejects signing/verification warnings and missing timestamps. Public CA provenance and authorization must still be confirmed by the release owner. It never exports a private key. A cloud service whose certificate is not in My needs the provider's authorized SignTool integration; this helper does not invent cloud credentials.

Equivalent raw commands (certificate in CurrentUser/My; add `/sm` for LocalMachine/My):

```text
signtool.exe sign /v /s My /sha1 <THUMBPRINT> /fd SHA256 /tr <RFC3161-URL> /td SHA256 <FILE>
signtool.exe verify /pa /all /v /tw <FILE>
```

Inno compiler arguments, expressed as a PowerShell argument array to preserve literal `$q`/`$f` tokens:

```powershell
$releaseSignCommand = '$q' + $releaseTool + '$q sign /v /s My /sha1 ' + `
  $releaseThumbprint + ' /fd SHA256 /tr ' + $releaseTimestamp + ' /td SHA256 $f'
$releaseArguments = @(
  "/DPortableRoot=$releaseImage", '/DOutputRoot=C:/release-staging/artifacts',
  '/DAppRelease=0.9.5-rc.3+monitor.1', '/DNumericVersion=0.9.5',
  '/DPublisher=<verified publisher display name>',
  '/DReleaseSignTool=shinobi', "/Sshinobi=$releaseSignCommand",
  'tools/installer/ShinobiMate.iss'
)
& 'C:/Program Files (x86)/Inno Setup 6/ISCC.exe' @releaseArguments
if ($LASTEXITCODE -ne 0) { throw 'Signed installer build failed' }
```

For a QA build also provide the existing recipe's **separate** AppGuid/AppProfile definitions. Do not install a QA build under the real production identity. Explicitly verify Setup and the signed uninstaller cache after compilation using `sign-file.ps1 -Mode Verify`; require exit0 and a timestamp. Inno signing commands are not a substitute for this final verification.

## Current execution status

Only signature inventory, log/certificate inspection, PowerShell syntax parsing and a missing-SignTool refusal were executed in this pass. No SignTool signing or cryptographic verification command could run because SignTool and an authorized Code Signing certificate were not found. The signed Inno path has not been executed. No signed installation succeeded or was attempted. Source/installer changes here are local only; no Git push or public release.

Primary references: [Microsoft signing requirements](https://learn.microsoft.com/en-us/windows/apps/develop/smart-app-control/code-signing-for-smart-app-control), [SignTool options](https://learn.microsoft.com/en-us/windows/win32/seccrypto/signtool), [Inno SignTool](https://jrsoftware.org/ishelp/topic_setup_signtool.htm), [Inno SignedUninstaller](https://jrsoftware.org/ishelp/topic_setup_signeduninstaller.htm), [correlating Code Integrity events](https://learn.microsoft.com/en-us/windows/security/application-security/application-control/app-control-for-business/operations/appcontrol-debugging-and-troubleshooting).
