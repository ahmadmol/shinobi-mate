# ShinobiMate roadmap — implementation record

**Date:** 3 December 2026 · **Plan:** [ROADMAP-1.0.md](ROADMAP-1.0.md)
**Status:** code implemented and compiled (`mvn -o package` succeeds). As requested by the owner,
**nothing was run or tested by the developer**; the owner tests manually using the checklist below.
The new build is installed at `Shimeji-ee/app/Shimeji-ee.jar`. The previous JAR is backed up in
`output/backups/`.

## What was implemented

| Phase | Done in code | Main files |
|---|---|---|
| 0 · License keys | Private signing key removed from the product (3 copies: `KeyGenerator`, `InternalKeyGenerator`, `LicenseActivationDialog`). Generator classes deleted. **New RSA-3072 key pair**; the public key is in `LicenseManager`, the private key is outside the repo at `%LOCALAPPDATA%\ShinobiMate-Signing\license-signing-private.pk8`. Offline signer: `tools/license-signer/LicenseSigner.java`. `.gitignore` blocks key files | `license/*`, `tools/license-signer/` |
| 0 · Public builds | `build-portable.ps1 -PublicRelease` ships only packs listed in `conf/public-packs.txt` (empty today) and runs `tools/check-public-content.ps1`, which fails on any third-party franchise pack | `tools/`, `conf/public-packs.txt` |
| 0 · Companion brain | `CompanionEventBus`: one queue for every speech/action, priorities, one bubble at a time, combat/drag protection, focus deferral, do-not-disturb, tray fallback. `CompanionServices` runs every service on the engine tick | `brain/` |
| 1B · Appearance | Automatic `@2x` frames on scaled screens (Windows), smoothing choice, ninja smoke "poof" + fade-in on appear and poof on leave, soft ground shadow (shrinks in the air), optional dark/light outline, per-character size slider (character Details) | `render/`, `image/ImagePairLoader`, `ui/CharacterManagerWindow` |
| 1C · Motion | Render interpolation: companions glide at ~60 Hz between the 40 ms logic ticks (off on LOW/battery). Squash & stretch on landing, gentle breathing while resting, cursor-facing hysteresis (no jitter flips), in-app GIF recorder (right-click → Record GIF) | `render/MotionFx`, `Manager`, `Mascot`, `render/ClipRecorder` |
| 2 · Do not disturb | Hides companions for fullscreen apps, presentations, meetings (microphone in use), snooze (Ctrl+Alt+H, tray, right-click), quiet hours (quiet or hide). Battery saver caps FPS and effects when unplugged. Companions freeze while hidden (no logic, battles stop) | `presence/`, `performance/PerformanceProfile` |
| 3 · Daily rituals | Water / break / eyes 20-20-20 / posture reminders (active minutes only), custom one-off reminders, **offline prayer times** (15 methods, 56 cities + custom coordinates, Asr Hanafi, high-latitude rules, per-prayer minute offsets), heads-up before prayer, Hijri date, Ramadan suhoor/iftar messages, optional WAV adhan chosen by the user. Prayer reminders are never deferred by focus sessions | `rituals/`, `ui/RitualsDialog` |
| 4 · AI chat | Claude via the official Anthropic Java SDK (user's own key, default model `claude-opus-5-5`, low effort, refusal fallback where supported), Ollama (local, private) and any HTTPS OpenAI-compatible server. Persona per pack (`persona.json`), safe tool list (action, reminder, focus, remember), opt-in local memory, key encrypted with DPAPI, rate limits, privacy indicator | `ai/`, `ui/ChatWindow` |
| 5 · Care & bond | Energy/happiness/bond per character (no death, no guilt), welcome-back greeting after being away, treats (drag onto a companion), throwable ball, bond level-ups, saved in `care.properties` | `care/`, `ui/CareDialog` |
| 6 · Desktop awareness | Optional context comments from the foreground **process name only** (coding, design, office, browsing, video). Off by default | `awareness/ActivityWatcher` |
| 7 · Cosmetics & seasons | Cosmetic packs (`cosmetic.json` + PNG) layered at an auto-detected head point, per-character or for all, seasonal auto-wear. Seasons: Ramadan, Eid al-Fitr, Eid al-Adha (Umm al-Qura calendar), hanami, summer matsuri, Halloween, winter. Procedural seasonal particles around resting companions | `seasons/`, `ui/CosmeticsDialog`, `cosmetics/README.md` |
| 8 · Creator Studio | Import a sprite sheet, slice by rows × columns, auto-trim and place feet, assign frames to the 50-slot ninja rig (automatic fallbacks for missing optional slots), animated preview, validation, rights confirmation, export `.characterpack` or install directly | `studio/`, `src/main/resources/studio/ninja-rig/` |
| 9 · Streamer mode | Anonymous read-only Twitch chat: `!jump !wave !sit !cheer !sleep` (+ `!battle` if allowed) with per-command and per-viewer cooldowns. OBS stage window (chroma green) mirroring all companions | `stream/`, `ui/StreamDialog` |
| 10 · macOS / Linux | `tools/build-unix.sh mac|linux|linux-image [--public]` (jpackage, run on the target OS). Windows-only probes degrade gracefully | `tools/build-unix.sh` |
| Docs | Art brief, privacy and community-content policy drafts, cosmetics format | `docs/ART-SPEC.md`, `docs/legal/`, `cosmetics/README.md` |

## Where to find the new features in the app

- **Right-click a companion:** Talk with me · Care & play (treats, ball, status) · Cosmetics · Record a GIF clip · Take a break.
- **Characters window footer:** Chat · Reminders & prayer · Care & treats · Cosmetics · Streamer mode · Creator Studio. **Details** now has a per-character size slider.
- **Tray menu:** Hide companions for a while · Reminders & prayer.
- **Settings:** new sections *Do not disturb*, *Reminders & prayer*, *Care & bond*, *AI chat*, *Streamer mode*; *Appearance* has outline, shadow, smooth motion, squash & stretch, breathing, smoke, seasonal effects, cosmetics, smoothing and @2x options.
- **Keyboard:** Ctrl+Alt+H hides or brings back companions anywhere in Windows.

## Manual test checklist (owner)

Run `Shimeji-ee\Shimeji-ee.exe`, launch 1–3 companions, then:

1. **Appearance & motion:** companions appear with a smoke poof and fade-in; walking looks smoother than before; landing after a drop squashes briefly; a resting companion breathes; a soft shadow sits under the feet and shrinks when thrown; dismissing one shows a poof. Toggle each in Settings → Appearance. Try outline dark/light.
2. **Per-character size:** Characters → Details → size slider; only that character changes size.
3. **High-DPI:** on a 150%+ screen, copy a frame as `Name@2x.png` (256 px) into a pack and confirm it looks sharper (needs real @2x art).
4. **Do not disturb:** play a fullscreen video/game → companions disappear and return afterwards. Join a call (mic in use) → hidden. Ctrl+Alt+H → hidden; again → back. Quiet hours in Settings. Unplug a laptop → lower FPS, no shadows.
5. **Reminders:** set Water to 5 minutes in Settings → a companion says it after 5 active minutes. Add a custom reminder for 1 minute in Reminders & prayer.
6. **Prayer times:** Reminders & prayer → choose your city and method, enable reminders; compare times with your local mosque; adjust offsets. Check the Hijri date line. Optionally choose a WAV and enable the sound.
7. **Focus:** start a focus session → ordinary reminders wait until it ends; prayer reminders still appear.
8. **Chat (Ollama):** install Ollama, `ollama pull llama3.1`, enable chat, provider Ollama, talk. Ask "jump!" → the companion jumps. Ask to "remind me in 2 minutes to stretch".
9. **Chat (Claude):** provider Claude, paste your Anthropic API key, Save, talk. The privacy label shows api.anthropic.com. Remove key works.
10. **Care:** right-click → Care & play → give a treat (drag it onto the companion), throw the ball near a companion, open status. Leave the PC idle 10+ minutes, come back → welcome-back message.
11. **Context comments:** enable in Settings → Care & bond; work 90 minutes in VS Code → a friendly comment.
12. **Cosmetics:** create a test folder per `cosmetics/README.md` in `%LOCALAPPDATA%\ShinobiMate\cosmetics`, Reload, tick it → it follows the head while walking/sitting. Set `ForceSeason=winter` in `settings.properties` to preview seasonal particles.
13. **Creator Studio:** import a sprite sheet PNG, set rows/columns, Slice, Auto-assign, preview Walk, fill name and author, tick rights, Install → the new character appears in the Characters window.
14. **Streamer mode:** connect to a live Twitch channel; type `!jump` in its chat; open the OBS stage window and capture it in OBS with a chroma key.
15. **Licence keys:** the old keys no longer validate (expected after rotation). Sign a test key with `java tools/license-signer/LicenseSigner.java sign --key "%LOCALAPPDATA%\ShinobiMate-Signing\license-signing-private.pk8" --level ADVANCED --days 30` and activate it.
16. **Public build:** `tools/build-portable.ps1 -PublicRelease` must contain no character packs until original packs are listed in `conf/public-packs.txt`.

## Not done (needs people, money or accounts — cannot be done in code)

- Original character art and cosmetic item art (brief: `docs/ART-SPEC.md`). Until then the public build has no characters.
- Fixing frame-level art issues in the private packs (separate run cycles, ceiling grips, wall→ceiling transfers).
- Trademark search for the name, IP lawyer review, final privacy/UGC texts, LICENSE/NOTICE upstream reconciliation.
- Code signing **certificate** (the signing pipeline is ready and dry-run tested: `tools/sign-release.ps1`, [docs/release/CODE-SIGNING.md](release/CODE-SIGNING.md). Unsigned builds are blocked by Smart App Control), Steamworks app, Microsoft Store listing, store page, trailer, Discord, press kit.
- Steam Workshop upload/subscribe (needs the Steamworks SDK and an app ID; the Creator Studio already exports `.characterpack`).
- Japanese, Spanish and Portuguese translations (the new UI uses Arabic/English pairs).
- Voice (text-to-speech / speech-to-text) for chat.

## Known limits and risks to check while testing

- The official Anthropic SDK adds about 50 MB to the application JAR (57 MB total). If download size matters more than SDK support, revisit.
- If the repository was ever public, the **old** private key is in git history: treat old keys as compromised (they no longer validate in this build). Consider rewriting history before publishing the repo.
- Meeting detection relies on Windows' microphone privacy records; apps that bypass them are not detected.
- Smooth motion moves windows ~60 times per second while companions move; on very slow PCs choose LOW performance (disables it).
- `@2x` art is used only on Windows; other platforms keep 1x frames.
- macOS/Linux scripts were written but not run (no Mac/Linux machine here).
- Settings keys added: `HiDpiArt, CharacterOutline, GroundShadow, SmoothMotion, SquashStretch, Breathing, SpawnEffects, SeasonalEffects, CosmeticsEnabled, SeasonalCosmetics, Cosmetics.<pack>, Cosmetics.all, CharacterScale.<pack>, DndFullscreen, DndMeetings, DndMeetingApps, BatterySaverMode, QuietHours*, SnoozeHotkey*, SnoozeMinutes, RemindersEnabled, Reminder*Enabled/Minutes, PrayerTimesEnabled, Prayer*, RamadanMessages, SuhoorAlertMinutes, HijriAdjustDays, AdhanSoundFile, CareEnabled, WelcomeBack*, ContextComments, AiEnabled, AiProvider, AiModel, AiBaseUrl, AiMemory, Stream*, StageColor, IslamicSeasons, WorldSeasons, ForceSeason`.
