# PIKA PIKA NO MI — Balance Report (Normalized to v6.2.3 Magu / Gura / Hie)

## Measured v6.2.3 Baselines
- `D_SINGLE = 18.0F` (median ordinary offensive ability: Magu Z/C 14.5–18, Gura X 19.5, Hie X/C 12.5–18)
- `D_HEAVY = 26.0F` (median heavy/finisher: Magu G 28, Gura G/V 25–28, Hie G/V 24–30)
- `D_ULTIMATE = 44.0F` (median total single-target Ultimate: Magu R 40–46, Gura R 44, Hie R 42–58)

## Pika Multipliers & Cast Hit Ledger Caps
| Ability | Energy | Cooldown | Base / Per-Target Cap |
| :--- | :---: | :---: | :--- |
| Z Laser Finger (St 1–5) | 30 / 60 / 100 / 155 / 230 | 3.5s + 0.7s/stage | `0.45 / 0.65 / 0.90 / 1.25 / 1.65 × D_SINGLE` (`8.1–29.7`) |
| X Light Speed Kick | 90 | 8.0s | `0.90 × D_SINGLE` (`16.2`) + Light Mark |
| C Yata / Photon Execution | 50 / 240 | 6.0s / 18.0s | Cap `2.4 × D_HEAVY` (`62.4`) per target across 1–3 targets |
| G Solar Flash | 110 | 14.0s | `0.25 × D_SINGLE` (`4.5`) + Blindness + up to 3 Marks |
| V Yasakani no Magatama | 160 | 15.0s | Cap `1.2 × D_SINGLE` (`21.6`), max 3 hits/entity |
| R Light Clones (Ult A) | 720 | 70.0s (+35s lock) | Cap `0.85 × D_ULTIMATE` (`37.4`) per target |
| F Photon Glide | 25 + 15/blink + 3/s | 9.0s | Pure mobility (max 6s / 12 blinks) |
| B Tenrai (Ult B) | 1000 | 120.0s (+35s lock) | Cap `1.10 × D_ULTIMATE` (`48.4`) normal / `1.75 × D_ULTIMATE` (`77.0`) central/marked, max 4 hits |
| H Ama no Murakumo RMB | 35 | 10.0s | `0.85 × D_SINGLE` (`15.3`), up to 4 pierces |

- **PvP / PvE Multipliers:** Configurable in `yonkofruits-pika-common.toml` (`PvP = 0.65`, `PvE = 1.00`).
