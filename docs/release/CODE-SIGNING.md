# Code signing (Windows)

Unsigned builds are **blocked by Smart App Control** and get a SmartScreen warning ("Windows protected
your PC"). Signing is wired into the build but stays **off until you supply a certificate**. Without one,
the build prints an `UNSIGNED build` warning and behaves exactly as before.

## What gets signed

| File | Signed by |
|---|---|
| `ShinobiMate.exe` (jpackage launcher) | your certificate |
| `app/native/jnidispatch.dll` (JNA) | your certificate |
| `app/native/flatlaf-windows-x86_64.dll` | already signed by FormDev (left as is) |
| `runtime/**` (Java runtime, MS CRT) | already signed by Eclipse/Microsoft (left as is) |
| `ShinobiMate-Setup-*.exe` + its uninstaller | your certificate, via Inno Setup's `SignTool` hook |

Smart App Control checks DLLs as well as programs. The JNA and FlatLaf natives used to be unpacked
from the JAR into `%TEMP%` as unsigned files. The build now ships them in `app/native/`, and the
launcher points the libraries there (`-Djna.boot.library.path`, `-Dflatlaf.nativeLibraryPath`).
If a file is missing, both libraries fall back to unpacking from the JAR, as they did before.

## 1 · Get a certificate (pick one)

- **Azure Artifact Signing** (formerly *Trusted Signing*): a Microsoft-managed signing service with a
  monthly fee and identity validation. Check Microsoft's current eligibility rules for individuals
  in your country.
- **OV/EV code-signing certificate** from a public CA (DigiCert, Sectigo, SSL.com, Certum…). Since
  2023 the key must live on a hardware token or cloud HSM. Once the token/virtual-card software is
  installed, the certificate appears in the Windows certificate store and you sign with its
  **thumbprint**.
- **Certum Open Source Code Signing**: cheaper, for open-source projects (the GitHub repo is public).

A signature makes Smart App Control allow the app. SmartScreen may still warn for a while on a new
certificate, until the app builds download reputation.

## 2 · Install signtool (recommended; required for Azure)

Install the Windows SDK feature **"Signing Tools for Desktop Apps"**, or the NuGet package
`Microsoft.Windows.SDK.BuildTools`. `tools/sign-release.ps1` finds it automatically. You can also pass
`-SignTool <path>` or set `$env:SHINOBIMATE_SIGNTOOL`. Without signtool, `-CertThumbprint` and
`-PfxPath` fall back to PowerShell's built-in `Set-AuthenticodeSignature`.

## 3 · Build signed

Run each build with **the same** certificate option:

```powershell
$env:JAVA_HOME = '<JDK 21 directory>'

# A) certificate in the Windows store (USB token / cloud-HSM virtual card / imported PFX)
powershell -ExecutionPolicy Bypass -File tools\build-portable.ps1  -CertThumbprint <THUMBPRINT>
powershell -ExecutionPolicy Bypass -File tools\build-installer.ps1 -CertThumbprint <THUMBPRINT>

# B) PFX file: the password is read ONLY from this variable, never from a parameter
$env:SHINOBIMATE_PFX_PASSWORD = Read-Host 'PFX password'
powershell -ExecutionPolicy Bypass -File tools\build-portable.ps1  -PfxPath C:\secure\shinobimate.pfx
powershell -ExecutionPolicy Bypass -File tools\build-installer.ps1 -PfxPath C:\secure\shinobimate.pfx
Remove-Item Env:\SHINOBIMATE_PFX_PASSWORD

# C) Azure Artifact Signing (sign in first with `az login`)
powershell -ExecutionPolicy Bypass -File tools\build-portable.ps1  -TrustedSigningMetadata C:\secure\metadata.json -TrustedSigningDlib <path>\Azure.CodeSigning.Dlib.dll
powershell -ExecutionPolicy Bypass -File tools\build-installer.ps1 -TrustedSigningMetadata C:\secure\metadata.json -TrustedSigningDlib <path>\Azure.CodeSigning.Dlib.dll
```

`metadata.json` for Azure:

```json
{ "Endpoint": "https://<region>.codesigning.azure.net", "CodeSigningAccountName": "<account>", "CertificateProfileName": "<profile>" }
```

Signatures are timestamped (DigiCert, or Microsoft's ACS server for Azure; override with
`-TimestampUrl`), so they stay valid after the certificate expires.

## Safety checks built in

- Before signing, the certificate must not be self-signed. It must be in date, carry the Code Signing
  usage and pass an online chain/revocation check. `signtool.exe` must itself be validly signed by
  Microsoft. (These checks come from the earlier manual runbook, `tools/signing/README.md`, which
  remains the release QA checklist.)
- Only files **without** a valid signature are signed. Vendor-signed runtime files are never re-signed.
- Every file is verified afterwards: a trusted chain, the expected signer (thumbprint/PFX), and a timestamp.
- `build-installer.ps1` **refuses** to build a signed Setup around an unsigned payload. Build the
  portable image with signing first.
- The PFX password never appears on a command line, in the Inno Setup log or in a process list.
  The Inno hook calls `sign-release.ps1`, which reads it from the inherited environment variable.
- Never commit `.pfx`/`.pk8` files. `.gitignore` already blocks them.

## Check a build by hand

```powershell
Get-AuthenticodeSignature .\output\release-image\ShinobiMate-Portable\ShinobiMate.exe | Format-List Status,SignerCertificate,TimeStamperCertificate
powershell -ExecutionPolicy Bypass -File tools\sign-release.ps1 -Target dist\ShinobiMate-Setup-<version>.exe -VerifyOnly -CertThumbprint <THUMBPRINT>
```

## Dry-run evidence (3 Dec 2026, throwaway self-signed certificate, no network, copies only)

- `sign-release.ps1` signed exactly the launcher and the JNA DLL. It left 91 vendor-signed files
  untouched, restored the launcher's read-only flag, and was idempotent on a second run.
- `build-installer.ps1` verified the 93-binary payload, then Inno signed the uninstaller
  (`uninst.e32.tmp`) and `Setup.exe` through the hook (76 s compile).
- Negative checks: strict verification rejects the untrusted test signature, an unsigned payload is
  refused, and strict mode refuses the self-signed certificate before touching any file.
- The JNA/FlatLaf `app/native` loading was confirmed from the libraries' bytecode
  (`jna.boot.library.path`, `flatlaf.nativeLibraryPath`, fallback to the JAR). It was **not run**,
  so check that the app starts on the first signed build.
- Not exercised: a real CA certificate, the signtool path, Azure, and timestamp servers.
