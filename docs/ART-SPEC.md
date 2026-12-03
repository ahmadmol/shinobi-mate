# ShinobiMate character art specification

This is the brief for character artists. It applies to the original ShinobiMate cast and to any pack
that should look professional in the engine. The engine never draws characters; it only transforms
and layers what the pack provides.

## Canvas and resolution

| Item | Spec |
|---|---|
| Frame canvas | 128 × 128 px PNG with transparency (`@1x`) |
| High-DPI frames | Same name with `@2x` suffix, 256 × 256 px (e.g. `Stand@2x.png`). Optional but strongly recommended: the engine uses them automatically on screens scaled 125% or more |
| Source files | Draw at 256 px or larger; export `@1x` and `@2x` from the same source |
| Colour | sRGB, straight (non-premultiplied) alpha |
| Edges | Clean alpha. No stray pixels, halos or clipped limbs at the canvas border |

## Anchors (where the frame is pinned to the desktop)

| Slots | Anchor in a 128 px frame | Meaning |
|---|---|---|
| Standing, walking, sitting, jumping, landing | `64,128` | Feet at bottom-centre |
| Ceiling (`GrabCeiling`, `ClimbCeiling1/2`) | `64,0` | Hands at top-centre |
| Wall (`GrabWall`, `ClimbWall*`) | `16,128` | Body against the left wall edge |
| Pull-up (`PullUp*`) | `96,128` | Hands on the window edge |
| Dangling (`SitDangle*`, `SitLegs*`) | `64,112` | Sitting on an edge |

Keep the anchor point on the same body part in every frame of a cycle so the body never slides.

## Required animation quality

| Clip | Frames | Notes |
|---|---|---|
| Idle | 4–6 breathing + 1 blink (`Blink.png`) | The engine also adds a subtle breathing transform |
| Walk | 4 slots (`WalkLeft`, `WalkPass1`, `WalkRight`, `WalkPass2`); 8 frames if you extend the rig | Contact, passing, contact, passing |
| Run | Independent from walk (do not reuse walk frames) | Longer stride, forward lean |
| Jump / land | `JumpStart` (anticipation), `NinjaJump`, `Falling`, `BounceCompress`, `BounceExtend` | The engine adds squash & stretch on landing |
| Wall | `GrabWall`, `ClimbWallExtend`, `ClimbWallContract` with real hand contact | |
| Ceiling | `GrabCeiling`, `ClimbCeiling1/2` with real hand grips (not a rotated standing pose) | |
| Wall → ceiling transfer | 4 authored frames | Currently missing in every pack |
| Sit ↔ stand | At least one transition frame each way | |
| Moods | `Smile` (happy), `HandSign` (excited), `DragWince` (annoyed), `SitLegsDown` (sleepy) | Referenced from `manifest.json` |

The full 50-slot list with Arabic/English names is in `src/main/java/com/group_finity/mascot/studio/StudioRig.java`.
The Creator Studio fills missing optional slots with the closest available frame.

## Style

- One line weight, palette and proportion system across the whole cast.
- Readable silhouette at 64 px (small screens) and on both dark and light wallpapers.
- Anticipation before big moves, follow-through after them.
- Accessories (hats, scarves) are separate cosmetic layers, not baked into frames.

## Rights

Every frame must be original work or licensed in writing for commercial redistribution.
Record the author, date and licence of each pack in the pack folder (`CREDITS.md`).
