# ShinobiMate — Product & Launch Plan

| | |
|---|---|
| **Document** | Product strategy, roadmap and go-to-market plan |
| **Status** | Code phases implemented 3 December 2026 — see [IMPLEMENTATION-1.0.md](IMPLEMENTATION-1.0.md). Non-code items (art, legal, store, signing) remain open |
| **Baseline** | `0.9.5-rc.3+monitor.1`. Engine phases 0–20 are complete (see [REPORT.md](REPORT.md)) |
| **Goal** | Ship ShinobiMate as a commercial-quality desktop companion that anime fans worldwide download, keep running every day, and pay for |

---

## 1. Executive summary

For a desktop pet, ShinobiMate's engine is unusually deep. It already has:

- companion-vs-companion combat
- per-instance moods and mouse reactions
- focus sessions, XP and daily or weekly challenges
- social gestures between companions
- a safe pack format with an import flow
- an Arabic, English and Chinese UI with right-to-left support
- multi-monitor awareness

What it lacks is not features. **It lacks a product that can legally be sold:**

- characters we own
- motion quality that impresses in the first 30 seconds
- a business model
- a launch channel where anime fans already spend their time

**Three strategic bets:**

1. **Own the cast.** Launch with an original, anime-style shinobi cast. Never sell, bundle or market characters we do not own.
2. **Be the best-feeling 2D companion on the desktop.** Smooth, alive and expressive, and never in the way.
3. **Become a platform, not just an app.** A Creator Studio plus Steam Workshop lets the community grow the catalogue for us.

**Recommended path:**
- free base app on **Steam** (Microsoft Store as a second channel)
- paid original characters and cosmetics
- public demo at **Steam Next Fest, 14–21 June 2027**
- **1.0 launch in Q3 2027**

> **Two blockers must be cleared before anything is public:**
> 1. The eight bundled characters (Naruto, Sasuke, Gojo, Sukuna, Asta, Tom, Jerry, Eren) are third-party IP. See §5.
> 2. The private key that signs license keys is hard-coded in the source and ships inside every built JAR. See §6.

---

## 2. Where we are today

### Strengths we build on

| Area | What already exists |
|---|---|
| Engine | Stable 25 Hz logic. Multi-monitor and DPI aware. Performance profiles. About 26–34% lower CPU in rc.3 profiling |
| Personality | Six mood states. Hover, click and drag reactions. Idle activities. Friendly social gestures |
| Combat | Manual 1v1 battles with dedicated poses, charge, impact and recovery. **Rare in this category** |
| Retention hooks | Pomodoro focus sessions, cosmetic XP, daily and weekly challenges, custom cloud messages |
| Content pipeline | `manifest.json` pack format, legacy adapter, staged `.characterpack`/`.zip` import with preview and security validation |
| UX | Character Manager, onboarding, dark and light themes, settings with rollback, Arabic RTL |
| Distribution | jpackage app-image with bundled Java 21, portable ZIP, Inno Setup installer |
| Commerce models | FREE / PREMIUM / OWNED / LOCKED content states (models only, no store yet) |

### Gaps between today and a sellable product

| Gap | Impact |
|---|---|
| Third-party characters | Cannot be sold, shown in marketing or distributed publicly |
| Forgeable license keys | Any paid tier can be unlocked by anyone who decompiles the JAR |
| Motion quality | Integer-pixel movement looks jittery. 128 px art looks soft or pixelated on high-DPI screens. Some clips reuse frames |
| No "do not disturb" | Companions can cover games, videos and presentations. This is the #1 reason people uninstall desktop pets |
| Unsigned binaries | SmartScreen warnings scare users away |
| No storefront, community or marketing presence | Nobody can find the product |
| Languages | Japanese, Spanish and Portuguese are missing. These are core anime-fan markets |

---

## 3. Market & competition

The desktop-companion category is proven on Steam. Free base apps with paid or cosmetic content perform well.

| Product | Model | What it proves |
|---|---|---|
| **Desktop Mate** | Free base app. Each character is paid DLC (e.g. Yuzuki Yukari at $14.99), including licensed IP such as Hatsune Miku, Hello Kitty and Touhou | Fans pay for characters they love. Licensed characters sell |
| **VPet-Simulator** | Free, open source, with Steam Workshop for animations, items, food, text, themes and code plugins. About 51k reviews, 98% positive (snapshot) | User-generated content and Workshop scale a desktop pet to a mass audience |
| **Bongo Cat** (2025) | Free, tiny, always-on, with cosmetic collectibles | A minimal, charming desktop app can go viral on Steam |
| **Classic Shimeji / Shimeji-ee** | Free, community-made, unofficial character packs | Huge latent demand among anime fans, but fragmented, dated UX and no legal content |

### Our differentiation

| | ShinobiMate | Typical competitor |
|---|---|---|
| Companions battle each other | ✅ Signature feature | ❌ |
| Multiple companions that interact socially | ✅ | Rare |
| Native Arabic UI, RTL and prayer-time reminders | ✅ Unique | ❌ |
| Focus sessions, reminders and challenges built in | ✅ | Partial |
| Lightweight 2D (low CPU, runs all day) | ✅ | 3D apps are heavier |
| Open, validated pack format and Creator Studio | ✅ (planned) | Varies |

**Positioning statement:**

> *ShinobiMate is a living anime companion for your desktop. Ninja friends who train, explore, battle each other, keep you company while you work, and always know when to step aside.*

---

## 4. Audience & product pillars

| Segment | Who | What they want |
|---|---|---|
| **Primary** | Anime fans aged 16–30 on Windows PCs, mostly Steam users | Cute, expressive characters. Collecting. Showing off their setup |
| **Secondary** | Streamers and VTubers | An on-screen mascot that reacts to chat and viewers |
| **Secondary** | Students and remote workers | A friendly focus and break companion |
| **Regional** | Arabic-speaking and global Muslim users | A native Arabic product, prayer times and Ramadan features. Almost no competition here |

**Five product pillars.** Every feature must serve at least one:

1. **Alive.** Best-in-class 2D motion. The "wow" in the first 30 seconds.
2. **Respectful.** Never in the way. Hides automatically when the user needs focus.
3. **Useful.** Helps the user's day: focus, breaks, reminders, prayer times.
4. **Yours.** Create, customise, collect and share.
5. **A friend.** Talks back (AI, opt-in) and remembers (local, opt-in).

---

## 5. IP & legal strategy (non-negotiable)

> This section is a product plan, not legal advice. Budget a review by an IP lawyer before launch.

### 5.1 What we will not do

- Sell, bundle or pre-install characters we do not own or license.
- Use third-party characters in trailers, store screenshots, ads or the logo.
- Name characters, packs or features after protected franchises.

The current anime packs stay **private and local**, used only for internal testing. They are never included in any public build.

### 5.2 Three-tier character strategy

| Tier | What | Timing |
|---|---|---|
| **1. Original cast** | 3–4 original chibi shinobi with distinct personalities, e.g. a fiery leader, a calm shadow ninja, a kunoichi medic and a ninja cat. Fully owned. Sold and marketed freely | Launch |
| **2. Creator packs** | Fans create characters with the Creator Studio and share them via Workshop. Clear upload rules and a takedown process (see §5.5). We never sell or feature unlicensed fan packs | Post-launch |
| **3. Licensed collaborations** | Indie artists, VTubers, webcomic and indie-anime creators and game studios, on a revenue share. Major anime licensors are a long-term goal once traction is proven | 1.x and later |

### 5.3 Name & trademark

- Run a trademark search for **"ShinobiMate"** in software and games classes before spending on branding. *Shinobi* is an existing SEGA video-game franchise, so get a professional opinion.
- Keep 1–2 backup names ready, and secure the domain and social handles.

### 5.4 Licenses & notices

- Fix `LICENSE`/`NOTICE` so they reflect the true Shimeji-ee upstream lineage. This is blocker #2 in [FINAL_RELEASE_GATE_CHECKLIST.md](../FINAL_RELEASE_GATE_CHECKLIST.md).
- Confirm that the upstream license permits commercial distribution of the engine.
- Keep third-party dependency notices under `licenses/`.

### 5.5 User-generated content policy

- Uploaders confirm they own or have the rights to what they upload.
- Visible report button and a DMCA/takedown process with a response-time target.
- Copyrighted fan packs will appear on Workshop, as they do for every customisation platform. We never charge for them, never promote them, and remove them when asked.

### 5.6 Privacy

- Publish a short privacy policy.
- Local-first by default. Nothing leaves the device without explicit opt-in.
- Analytics and crash reports are opt-in and anonymous.
- Process-name detection (Phase 6) never reads window contents.

---

## 6. Security & commerce prerequisites

### 6.1 Critical: license keys can be forged

`KeyGenerator.java` and `InternalKeyGenerator.java` embed the **RSA private signing key**, and both classes ship inside `Shimeji-ee/app/Shimeji-ee.jar` and `target/ShinobiMate.jar`. Anyone who decompiles the JAR can mint ADVANCED or SPECIAL keys.

**Required fix:**
1. Remove both generator classes, plus `LicenseFeatureDemo` and `LicenseSystemTest`, from the product build. Keep the signer as a separate offline tool that is never committed with the key.
2. **Rotate the key pair.** The current private key is in git history and pushed to the remote, so treat it as compromised.
3. For anything sold, prefer **platform entitlements** (Steam DLC ownership, Microsoft Store add-ons) over home-grown keys. Keep offline keys only for direct sales, if any.
4. Keep paid content strictly cosmetic so a bypass never breaks gameplay or fairness.

### 6.2 Trust & updates

- Ship through Steam and the Microsoft Store. The store client or store signing removes most SmartScreen friction.
- For any direct-download build, use an Authenticode certificate and timestamping.
- Enable signed auto-update only after signing exists. Today the app opens the release page only.

---

## 7. Business model

| Layer | Offer | Price hypothesis* |
|---|---|---|
| **Base app** | Free. One original companion plus every core feature: motion, moods, focus, reminders, DND, combat between owned characters | Free |
| **Original characters** | Each additional cast member as DLC, with full motion set, combat moves and voice lines | $3.99–$5.99 each, bundle discount |
| **Cosmetics** | Outfits, accessories, seasonal sets, combat effects | $0.99–$2.99 |
| **Supporter Pack** | Soundtrack, art book, exclusive outfit, name in credits | $9.99 |
| **Licensed collab characters** | Revenue share with the licensor | $5.99–$14.99 |
| **AI chat** | Free with the user's own API key or a local model. Optional paid cloud tier later, only if costs are covered | Free → TBD |

\* Hypotheses to validate with wishlists, demo feedback and price tests. Desktop Mate's licensed 3D characters sell at about $15–20. Original 2D characters should start lower.

**Principles:**
- No ads.
- No loot boxes or randomised paid items.
- No pay-to-win in combat.
- Everything bought is permanent.

---

## 8. Product roadmap

### 8.1 Overview

| Phase | Theme | Pillar | Size | Needs artist | Release |
|---|---|---|---|---|---|
| 0 | Launch foundations | — | L | Yes | Pre-beta |
| **1** | **Characters, appearance & motion** | Alive | XL | Partly | **1.0** |
| 2 | Respectful presence (DND, taskbar) | Respectful | M | No | 1.0 |
| 3 | Daily rituals (reminders, prayer times) | Useful | M | No | 1.0 |
| 4 | AI conversation | A friend | L | No | 1.1 |
| 5 | Care & bond | A friend | M | Yes | 1.2 |
| 6 | Desktop awareness | Alive | M | Partly | 1.2 |
| 7 | Cosmetics & seasonal events | Yours | M | Yes | 1.3 |
| 8 | Creator Studio & Workshop | Yours | XL | No | 2.0 |
| 9 | Streamer mode | Yours | M | No | 2.0 |
| 10 | macOS & Linux | — | L | No | 2.x |

Sizes: S ≈ days · M ≈ 1–3 weeks · L ≈ 3–6 weeks · XL ≈ 6+ weeks, for one developer.

### Phase 0 — Launch foundations

| Deliverable | Detail | Size |
|---|---|---|
| License-key fix | Everything in §6.1 | S |
| Original cast, character #1 | The "face" of ShinobiMate, drawn to the spec in Appendix A. Becomes the quality reference for every later character | L (artist) |
| Remove third-party packs from public builds | Build profile that excludes `img/<third-party>`. CI check fails if they are present | S |
| `CompanionEventBus` | One shared "brain" that arbitrates what a companion does: message priorities, a speech-bubble queue, no interruptions during combat or drag. Reminders, DND, AI and care all go through it | M |
| Legal & brand | Trademark search, LICENSE/NOTICE fix, privacy policy | M |
| Steamworks setup | App registration (Steam Direct fee $100), store page draft, DLC structure | S |

**Exit criteria:** a public build contains only owned content and its license keys cannot be forged.

### Phase 1 — Characters, appearance & motion ⭐ top priority

This phase creates the "wow". It has three tracks: **1A** needs an artist, while **1B** and **1C** are code-only and can start now with the existing packs.

#### 1A — Art quality (artist)

- Write `docs/ART-SPEC.md` from Appendix A. Every original character follows it.
- Each character gets: idle breathing, random blinks, an independently drawn run cycle, real wall↔ceiling transfer frames, sit↔stand transitions, and anticipation and follow-through on jumps.
- Clean alpha edges and stable foot anchors on every frame.
- About 60–90 unique frames per character at 256 px source resolution, plus combat poses for combat-capable characters.

#### 1B — Appearance & rendering (code)

| Deliverable | Detail | Size |
|---|---|---|
| High-DPI assets | Automatically load `@2x` art at 150% scale or higher, instead of upscaling 128 px art | M |
| Smooth filtering | Bicubic for painted art. Nearest-neighbour kept for pixel-art packs | S |
| Ninja smoke entrance & exit | A "poof" when a companion appears or leaves, plus fades instead of popping in | S |
| Soft ground shadow | Optional shadow that shrinks during jumps for depth | S |
| Optional outline | Thin outline for readability on any wallpaper | S |
| Per-character size | Size slider on each character card instead of one global scale | S |

#### 1C — Motion engine (code)

| Deliverable | Detail | Size |
|---|---|---|
| Sub-pixel movement | Store position and velocity as `double` (today `Pose` uses integer `dx/dy`). Round only at draw time | M |
| Render interpolation | Logic stays at a fixed 40 ms. Rendering interpolates between ticks, so motion looks like 60 Hz without changing behaviour | M |
| Better jump & fall physics | Real acceleration curves. Subtle squash & stretch on landing as a render transform | M |
| Micro-life | Randomised blinks and breathing, gradual head turns towards the cursor, natural pauses while walking | S |
| Natural surface transfers | Integrate 1A transfer frames at real wall, ceiling and screen corners | M |
| In-app GIF/clip recorder | For visual QA and for marketing content on TikTok, Shorts and Steam | S |

**Exit criteria:**
- Side-by-side before/after video at 100% and 150% scaling.
- A visual sign-off sheet for each character.
- CPU no more than 10% above the rc.3 baseline in `output/performance` with three companions running.

### Phase 2 — Respectful presence

> Today, fullscreen and battery detection exist only in `x11/X11Environment.java`. Windows has neither.

| Deliverable | Detail |
|---|---|
| Fullscreen detection | Games, video and presentations, via `SHQueryUserNotificationState` plus checking the foreground window against monitor bounds. Companions hide or go quiet automatically |
| Meeting mode | Detect Teams, Zoom or Meet by process name, or detect microphone use |
| Battery saver | `GetSystemPowerStatus`: on battery, lower the frame rate and reduce activity |
| Quiet hours & "go away" hotkey | Scheduled quiet hours and a global hotkey that hides companions for 15 min or 1 h |
| Taskbar as a surface | Read the taskbar rect via `SHAppBarMessage` (auto-hide aware). Companions walk and sit on it |

**Exit criteria:** across a fullscreen film, a game and a PowerPoint presentation, no companion ever appears on top.

### Phase 3 — Daily rituals

| Deliverable | Detail |
|---|---|
| Reminder engine | Water, breaks (20-20-20 eye rule), posture. Configurable. Delivered by the companion as an animation, a speech bubble and an optional sound |
| Prayer times (offline) | Local astronomical calculation with standard methods (Umm al-Qura, Egyptian, MWL, ISNA…). Manual city selection with no geolocation. Per-prayer minute offsets |
| Pre-prayer alert | Alert X minutes before, a special companion animation at prayer time, an optional short adhan clip |
| Hijri date & Ramadan mode | Iftar and suhoor countdown, Ramadan messages in the Spiritual Cloud |
| Focus integration | Focus sessions defer non-urgent reminders until the session ends. Prayer reminders are never deferred |

### Phase 4 — AI conversation

| Deliverable | Detail |
|---|---|
| Provider interface | `ChatProvider` with Anthropic Claude (user's own key; e.g. `claude-haiku-5-5` for low cost), any OpenAI-compatible endpoint, and Ollama for fully local and private use |
| Persona per character | `persona.json` in the pack: name, speech style, language, catchphrases, boundaries. Validated like `manifest.json` |
| Actions from chat | Tool calls limited to a safe list (jump, sit, set reminder, start focus session), executed through `CompanionEventBus`. Never system commands |
| Local memory (opt-in) | A short summary of what the companion knows about the user. Stored locally and erasable with one click |
| UI | Compact chat window plus short replies in the companion's speech bubble. Full Arabic RTL |
| Safety | Rate limits, API key encrypted with DPAPI, clear indicator whenever data leaves the device, age-appropriate defaults |
| Later: voice | Text-to-speech companion voices and speech-to-text input |

**Exit criteria:** an in-character conversation in Arabic and English, with fully offline operation when Ollama is selected.

### Phase 5 — Care & bond

- Gentle needs: energy and happiness drift slowly. **No death, no punishment, no guilt notifications.**
- Welcome-back moments: idle detection via `GetLastInputInfo`, so the companion celebrates when the user returns.
- Feeding and play: drag food onto a companion, throw a physics ball for it to chase.
- Bond level unlocks new idle animations and voice lines. Integrated with the existing XP and challenges.

### Phase 6 — Desktop awareness

- Peek from the edges of the active window and sit on its title bar (builds on the existing `*WithIE` actions).
- Optional, local context comments based on **process name only**, never window contents. Example: "You've been coding for three hours. Stretch break?"

### Phase 7 — Cosmetics & seasonal events

- **Layered accessories:** hats, scarves and weapons attached at per-frame anchor points (`head`, `hand`) defined in `manifest.json`.
- **Anime-flavoured seasons:** spring hanami, summer matsuri and yukata, Halloween, winter and New Year. Ramadan and Eid via the Hijri calendar from Phase 3.
- Turn on the existing FREE/PREMIUM/OWNED store models for cosmetics.

### Phase 8 — Creator Studio & Workshop

- Build on the existing `animationeditor` package.
- Pipeline: import sprite sheet → grid slicing → set foot anchors → preview every state → map to required states (walk, climb, fall…) → validate → export `.characterpack`.
- Templates and a creator guide built on `ART-SPEC.md`.
- Steam Workshop upload and subscribe, with the UGC policy from §5.5. Validation stays the same as local import: no scripts, executables or Java classes.

### Phase 9 — Streamer mode

- A dedicated "stage" window that OBS captures with transparency or chroma.
- Twitch chat via read-only IRC. Commands such as `!jump` and `!battle`, with cooldowns.
- YouTube later, because API quotas are limited.
- A streamer kit: overlay presets and a setup guide.

### Phase 10 — macOS & Linux

- Groundwork exists in `mac/`, `x11/` and `wayland/`. Add a jpackage build per OS.
- **Known limit:** Wayland restricts global window positioning, so Linux support will be partial and must be stated honestly.

---

## 9. Release plan & timeline

| When | Milestone | Content |
|---|---|---|
| Dec 2026 – Jan 2027 | **M0 Foundations** | License-key fix, legal and brand checks, artist hired, Steamworks set up. Phases 1B, 1C and 2 started (code-only) |
| ~8 Feb 2027* | **Ramadan community beta** (closed, Arabic Discord) | Phase 2 + Phase 3, motion engine. Only with the original character if ready, never third-party packs |
| Mar – May 2027 | **Steam page live** | Trailer, GIFs, wishlist campaign. Original cast in production. AI chat prototype |
| 14–21 Jun 2027 | **Steam Next Fest demo** | Free base app with character #1. Collect retention data and feedback |
| Q3 2027 | **1.0 launch** (Steam + Microsoft Store) | Phases 0–3 complete. 3–4 original characters (1 free, rest DLC) |
| Q4 2027 | 1.1 – 1.3 | AI conversation, care & bond, desktop awareness, Halloween and winter cosmetics |
| 2028 | 2.0 | Creator Studio + Workshop, streamer mode, macOS |

\* Ramadan 1448 AH begins around 8 February 2027 (astronomical estimate; depends on moon sighting).
The February 2027 Next Fest (22 Feb – 1 Mar) is too close to be realistic. June 2027 is the target.

---

## 10. Go-to-market

| Channel | Plan |
|---|---|
| **Steam store page** | Strong capsule art featuring the original cast. A 30-second trailer opening with the "wow" (smoke entrance, combat, multi-companion chaos). GIFs over static screenshots |
| **Short-form video** | TikTok, YouTube Shorts and Reels: desktop pets are naturally viral. Weekly clips made with the in-app recorder |
| **Community** | Discord from day one: beta access, feedback, creator showcase. Desktop-customisation and anime-art communities, respecting each community's self-promotion rules |
| **Creators & streamers** | Free keys plus a streamer kit. Invite VTubers to co-design collab characters |
| **Artists** | Creator Studio launch campaign with featured packs and a revenue share for licensed creator characters later |
| **Regional** | Arabic anime community on X and YouTube. Ramadan beta. Native Arabic as a headline feature |
| **Localization at 1.0** | English, Arabic, Chinese (existing) plus **Japanese, Spanish, Brazilian Portuguese**. Korean later |
| **Press kit** | Logo, cast art, GIFs, fact sheet, founder story. Pitch to PC gaming and anime outlets around Next Fest and launch |

---

## 11. Success metrics

| Metric | Why | Target |
|---|---|---|
| Steam wishlists | The leading indicator of launch success | Set a baseline when the page goes live, then track weekly growth |
| Demo D1 / D7 retention | Do people keep it running? | D7 ≥ 25% (to validate) |
| Median hours running per day | The "always-on companion" thesis | ≥ 2 h |
| Review score | Steam visibility | ≥ 90% positive |
| Crash-free sessions | Quality | ≥ 99.5% |
| CPU with 3 companions | "Lightweight" promise | Within 10% of the rc.3 baseline |
| Paid conversion (DLC attach rate) | Business viability | Measure, then optimise |
| Workshop items (2.0) | Platform health | Growth month over month |

---

## 12. Team, budget & resources

| Role | Need |
|---|---|
| Developer (owner) | Engine, features, release engineering |
| **Character artist / animator** | The most important hire. Original cast, about 60–90 frames each plus combat sets. Get 2–3 quotes per character |
| Sound designer | UI sounds, combat effects, short voice lines (contract) |
| Community manager | Part-time from the Steam page launch |
| IP lawyer | One-time review: trademark, licenses, UGC terms, privacy policy |

**Known cost items:**
- Steam Direct fee: $100 per app.
- Code-signing certificate, if selling outside the stores.
- Artist commissions, which are the largest item.
- Trademark filing.
- Optional AI cloud costs, only if a paid AI tier is offered.

---

## 13. Risks & mitigations

| Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|
| IP claim over characters | High if anime packs ship | Severe | Original cast only. Private packs never distributed (§5) |
| Trademark conflict over the name | Medium | High | Search early, keep backup names (§5.3) |
| License bypass | Certain today | High | §6.1 fix and platform entitlements |
| Original cast fails to resonate | Medium | High | Test character concepts with the community before full production. Iterate on personality and design |
| Art cost or schedule overrun | Medium | Medium | One flagship character first, then the rest. Motion engine work (1B, 1C) does not wait for art |
| Companion is annoying, leading to uninstalls | Medium | High | Phase 2 ships in 1.0. DND on by default |
| AI chat misbehaves or leaks data | Low–Medium | High | Opt-in, limited tool list, local option, clear data indicators |
| Java runtime size and perception | Low | Low | Bundled runtime. Publish measured RAM and CPU usage |
| Solo-developer bandwidth | High | Medium | Strict scope for 1.0 (Phases 0–3). Everything else after launch |

---

## 14. Decisions needed from the owner

1. **Characters:** confirm original cast for all public builds, with anime packs kept private.
2. **Artist:** budget and hiring for character #1, then the rest of the cast.
3. **Name:** proceed with "ShinobiMate" pending the trademark search, or choose an alternative now.
4. **Channels:** Steam first, with Microsoft Store as a second channel.
5. **AI:** user's own key plus local models at launch, with a paid cloud tier only later.
6. **Security:** approve removing the key generators and rotating the signing key immediately.

---

## Appendix A — Character art specification (summary)

| Item | Spec |
|---|---|
| Source resolution | 256 px canvas. Export `@1x` (128 px) and `@2x` (256 px) |
| Idle | 4–6 frame breathing loop plus randomised blink |
| Walk / Run | 8-frame walk. 6–8-frame run, drawn independently from the walk |
| Transitions | Wall → ceiling: 4 real grip frames. Sit ↔ stand. Land → ready |
| Principles | Anticipation before jumps, follow-through after landing, consistent volumes |
| Anchors | Foot anchor fixed across frames, so the body never slides. Accessory anchors (`head`, `hand`) for Phase 7 |
| Edges | Clean alpha with no stray fragments or canvas clipping |
| Combat (optional) | Startup / active / recovery poses per move at the existing 288 px combat canvas |
| Style | One consistent line weight, palette and proportions across the whole cast |

## Appendix B — Known issues in the current private packs

These come from [VISUAL_ACCEPTANCE_FINDINGS.md](../output/release-gates/VISUAL_ACCEPTANCE_FINDINGS.md). The packs stay private, but the issues show what the spec must prevent in the original cast:

- Naruto and Sasuke: the run reuses walk frames.
- Gojo and Sukuna: the ceiling grip uses an inverted body with no hand contact.
- Gojo, Sukuna and Asta: stray alpha fragments and clipped silhouettes.
- Tom and Jerry: sit variants reuse standing poses.
- Eren: inconsistent drawing styles across sheets, and a short Titan reveal.
- All packs: no authored wall→ceiling transfer animation.

## Appendix C — Sources

- Desktop Mate on Steam: <https://store.steampowered.com/app/3301060/Desktop_Mate/>
- Desktop Mate DLC listing: <https://store.steampowered.com/app/4270570/Desktop_Mate__DLC/>
- VPet-Simulator on Steam: <https://store.steampowered.com/app/1920960/VPet_Simulator/>
- Steam Next Fest February 2027: <https://partner.steamgames.com/doc/marketing/upcoming_events/nextfest/feb_2027>
- Steam Next Fest June 2027: <https://partner.steamgames.com/doc/marketing/upcoming_events/nextfest/june_2027>

Store prices and review counts are snapshots from December 2026 and may change.
