<div align="center">

<img src="docs/banner.svg" alt="ShinobiMate: anime companions that live on your Windows desktop" width="100%"/>

<br/>

**Little anime companions that walk, climb, sit, fight and keep you company on your Windows desktop.**<br/>
Smooth motion · 1v1 battles · prayer times & reminders · optional AI chat · Arabic & English

<br/>

[![Download](https://img.shields.io/badge/Download-Setup.exe-E2552B?style=for-the-badge&logo=windows11&logoColor=white)](https://github.com/ahmadmol/shinobi-mate/releases)
[![Release](https://img.shields.io/github/v/release/ahmadmol/shinobi-mate?include_prereleases&style=for-the-badge&color=30D158&label=latest)](https://github.com/ahmadmol/shinobi-mate/releases)
[![Downloads](https://img.shields.io/github/downloads/ahmadmol/shinobi-mate/total?style=for-the-badge&color=8957E5)](https://github.com/ahmadmol/shinobi-mate/releases)
[![Windows](https://img.shields.io/badge/Windows-10%20%7C%2011-00A4EF?style=for-the-badge&logo=windows&logoColor=white)](#-install)
[![Java 21](https://img.shields.io/badge/Java-21%20included-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](#-build-from-source)

[Features](#-features) · [Install](#-install) · [How to use](#-how-to-use) · [Build](#-build-from-source) · [العربية](#-بالعربية)

</div>

---

## ✨ Highlights

<table>
<tr>
<td width="33%" valign="top">

### 🥷 Eight companions
Naruto, Sasuke, Gojo, Sukuna, Asta, Eren (with his Titan form), Tom and Jerry. They walk along the taskbar, climb windows and screen edges, sit, and react when you grab and throw them.

</td>
<td width="33%" valign="top">

### ⚔️ 1v1 battles
Pick two companions and watch them fight with charge, impact and recovery poses and sound effects. Battles only start when you ask: right-click → **Combat**.

</td>
<td width="33%" valign="top">

### 🌙 A companion that cares
Water, break and eye-rest reminders, offline **prayer times** with the Hijri date, focus sessions, and short Arabic message clouds.

</td>
</tr>
</table>

---

## 🚀 Features

<details open>
<summary><b>🎬 Look & motion</b></summary>

<br/>

- Smooth 60 Hz gliding between animation frames, with squash-and-stretch on landing and gentle breathing at rest
- Smoke "poof" when a companion appears or leaves, and a soft shadow under its feet
- Optional outline, per-character size, and sharper `@2x` art on high-DPI screens
- Multi-monitor aware: companions land on the screen they fall onto
- Record a GIF clip of a companion from its right-click menu

</details>

<details>
<summary><b>🔕 Stays out of your way</b></summary>

<br/>

- Hides automatically during fullscreen games, videos and presentations, and while your microphone is in use (meetings)
- **Ctrl + Alt + H** hides or brings back every companion, anywhere in Windows
- Quiet hours, snooze from the tray, and a battery saver that lowers effects when unplugged

</details>

<details>
<summary><b>🕌 Daily rituals</b></summary>

<br/>

- Prayer times calculated offline: 15 calculation methods, 56 built-in cities or your own coordinates, Asr Hanafi, per-prayer offsets
- A heads-up before each prayer, the Hijri date, and Ramadan suhoor/iftar messages; optional adhan sound (your own WAV file)
- Water, break, 20-20-20 eye rest and posture reminders, counted in active minutes only
- Focus sessions hold ordinary reminders until you finish (prayer reminders still come through)

</details>

<details>
<summary><b>💬 Talk to your companion (optional)</b></summary>

<br/>

- Chat with Claude using your own Anthropic API key, or fully offline with Ollama, or any OpenAI-compatible server
- Your companion can jump, wave or set a reminder when you ask
- Keys are encrypted with Windows DPAPI, memory is opt-in, and the window shows where your messages go
- Off by default

</details>

<details>
<summary><b>💛 Care, cosmetics & seasons</b></summary>

<br/>

- Energy, happiness and bond levels (no guilt, nothing dies); treats you drag onto a companion and a ball to throw
- Welcome-back greeting after you've been away
- Cosmetic items that follow the head, worn automatically in Ramadan, Eid, hanami, summer festival, Halloween and winter
- Seasonal particles around resting companions

</details>

<details>
<summary><b>🛠️ Creator Studio & streaming</b></summary>

<br/>

- **Creator Studio:** turn a sprite sheet into a new character: slice, auto-trim, assign frames, preview, then install or export a `.characterpack`
- Import character packs (`.characterpack` / `.zip`) from the Characters window
- **Streamer mode:** Twitch chat can make companions `!jump !wave !sit !cheer !sleep`, plus an OBS-ready green-screen stage window

</details>

<details>
<summary><b>🌍 Languages</b></summary>

<br/>

Arabic (right-to-left), English and Chinese interface, with light and dark themes.

</details>

---

## 📥 Install

1. Open **[Releases](https://github.com/ahmadmol/shinobi-mate/releases)** and download **`ShinobiMate-Setup-<version>.exe`**.
2. Run it. It installs for your user only, so no administrator rights are needed. Java is included.
3. Open **ShinobiMate** from the Start menu, choose your language, then pick companions in the **Characters** window.

**Portable instead?** Download `ShinobiMate-Portable-<version>.zip`, extract the whole folder and run `ShinobiMate.exe`.

> [!IMPORTANT]
> The app is not code-signed yet.
> - **SmartScreen** ("Windows protected your PC"): click **More info → Run anyway**.
> - **Smart App Control**: if it is turned on, Windows blocks unsigned apps completely. Signed builds are planned; see [docs/release/CODE-SIGNING.md](docs/release/CODE-SIGNING.md).

Your settings, progress, imported packs and logs live in `%LOCALAPPDATA%\ShinobiMate`. Updating keeps them; uninstalling asks before deleting them.

### Requirements

- Windows 10 or 11, 64-bit
- About 300 MB of disk space

---

## 🎮 How to use

| Action | How |
|---|---|
| Add or remove companions | Tray icon → **Characters** |
| Companion menu | Right-click a companion |
| Start a battle | Right-click → **Combat → Choose opponent** |
| Throw a companion | Drag it and let go |
| Hide / show everyone | **Ctrl + Alt + H** |
| Reminders & prayer times | Tray icon → **Reminders & prayer** |
| Chat | Right-click → **Talk with me** (enable AI chat in Settings first) |

---

## 🔧 Build from source

Requires **JDK 21**.

```powershell
mvn clean package                      # -> target/ShinobiMate.jar
```

Release packaging (Windows, uses `jpackage` and Inno Setup 6):

```powershell
tools\build-portable.ps1               # app image + portable ZIP in dist\
tools\build-installer.ps1              # Setup.exe in dist\
```

Character artwork, audio and the bundled Java runtime are **not** stored in this repository. The packaging scripts expect them in local `img/`, `audio/` and `Shimeji-ee/runtime/` folders. `build-portable.ps1 -PublicRelease` builds a version without the anime packs. Code signing is opt-in: [docs/release/CODE-SIGNING.md](docs/release/CODE-SIGNING.md).

More documents: [Roadmap](docs/ROADMAP-1.0.md) · [What was implemented](docs/IMPLEMENTATION-1.0.md) · [Character art brief](docs/ART-SPEC.md) · [QA history](docs/qa/QA-HISTORY.md)

---

## 🇸🇦 بالعربية

<div dir="rtl">

**ShinobiMate** برنامج لويندوز يضع شخصيات أنمي صغيرة على سطح المكتب: تمشي فوق شريط المهام، وتتسلق النوافذ، وتجلس، وتتقاتل في نزالات فردية عندما تطلب ذلك. كما يذكّرك البرنامج بشرب الماء والراحة، ويعرض **أوقات الصلاة** دون إنترنت مع التاريخ الهجري.

**التثبيت:** افتح صفحة **[Releases](https://github.com/ahmadmol/shinobi-mate/releases)**، ثم نزّل ملف `ShinobiMate-Setup` وشغّله. لا تحتاج صلاحيات المدير، وJava مضمّنة.

- إذا ظهرت رسالة «Windows protected your PC»، فاضغط **More info** ثم **Run anyway**، لأن البرنامج غير موقّع رقميًا بعد.
- إذا كانت ميزة Smart App Control مفعّلة، فسيمنع ويندوز تشغيله إلى أن تصدر نسخة موقّعة.

**الاستخدام:** من أيقونة البرنامج بجانب الساعة اختر **Characters** لإضافة الشخصيات. اضغط بالزر الأيمن على أي شخصية لتظهر قائمتها، واستخدم **Ctrl + Alt + H** لإخفاء الجميع أو إظهارهم.

</div>

---

## ⚖️ Fan project & licence

ShinobiMate is a free, **non-commercial fan project**. The characters and their names belong to their creators and rights holders:

- *Naruto*: Masashi Kishimoto / Shueisha
- *Jujutsu Kaisen*: Gege Akutami / Shueisha
- *Black Clover*: Yūki Tabata / Shueisha
- *Attack on Titan*: Hajime Isayama / Kodansha
- *Tom and Jerry*: Warner Bros. Entertainment

This project is not affiliated with or endorsed by any of them. Rights holders who want something removed can [open an issue](https://github.com/ahmadmol/shinobi-mate/issues) and it will be taken down.

The engine is based on Shimeji-ee and released under the [BSD-2-Clause licence](LICENSE); see [NOTICE.md](NOTICE.md). That licence covers the code only, not the character artwork.
