# PIKA PIKA NO MI — VFX Rendering Specification

- **Official Palette:** Primary Amber `#FFB703`, Golden Yellow `#FFD60A`, Bright Yellow `#FFE45E`, Warm Gold `#E6A817`, Dark Amber Outline `#9C6200`, Narrow Core `#FFF8DB`.
- **4-Layer Beam Rendering (`PikaProceduralMeshes.renderLayeredBeam`):** Outer Amber + Dark Contrast Edge → Saturated Golden Inner → Narrow White-Gold Core (<15% width) → Premultiplied-Black origin starburst. Prevents whiteout in daylight.
- **Deterministic Large-Scale VFX:** Tenrai 30 hexagonal gates & 3 wave strikes and Yasakani streaks reconstruct trajectories client-side from compact server seeds (`PikaEffectS2C`), avoiding 30+ server entities.
- **LOD & Budget (`PikaConfig.VFX_QUALITY`):** `LOW (120)` / `MEDIUM (280)` / `HIGH (480)`; distance LOD tiers at `0–24b` (full), `24–48b` (reduced), `48–72b` (gate stride 2), `>72b` (simplified single-layer beam & stride 3).
