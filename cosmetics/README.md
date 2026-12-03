# Cosmetic packs

Bundled cosmetics live in this folder; users can add their own in `%LOCALAPPDATA%\ShinobiMate\cosmetics`.
Each cosmetic is one folder:

```
cosmetics/
  lantern-hat/
    cosmetic.json
    item.png
```

`cosmetic.json`:

```json
{
  "name": "Lantern hat",
  "nameAr": "قبعة الفانوس",
  "slot": "head",
  "image": "item.png",
  "anchor": [32, 58],
  "offset": [0, 6],
  "scale": 1.0,
  "season": "ramadan",
  "access": "FREE"
}
```

| Field | Meaning |
|---|---|
| `slot` | One item per slot is worn (`head`, `neck`, `back`…) |
| `anchor` | Pixel in `item.png` that sits on the companion's head |
| `offset` | Extra shift in 128 px-frame units (positive y = down) |
| `scale` | Size relative to a 128 px frame |
| `season` | Optional: `ramadan`, `eid_al_fitr`, `eid_al_adha`, `hanami`, `summer_matsuri`, `halloween`, `winter`. Worn automatically during that season |
| `access` | `FREE` or `OWNED` are wearable; `PREMIUM` / `LOCKED` are shown locked (store integration later) |

The head point is detected automatically from each frame's silhouette, so items follow the character
through walking, sitting and jumping. Draw items facing left (the Shimeji convention); they are
mirrored automatically when the companion faces right. Maximum image size: 1024 × 1024, 2 MB.

No items are bundled yet: they need original art.
