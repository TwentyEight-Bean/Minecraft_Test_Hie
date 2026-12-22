---
name: minecraft-stylized-vfx
description: Design, build, and audit stylized anime-grade 3D VFX for Minecraft Java Edition 1.20.1 Forge mods (Devil Fruits, anime combat abilities, elemental powers, auras, slashes, impacts, and terrain reactions). Use when creating a new Devil Fruit or anime ability mod, upgrading flat or plastic Minecraft VFX, authoring procedural flipbook textures, designing 3D procedural meshes, or auditing Forge 1.20.1 client/server VFX architecture.
---

# Minecraft Stylized VFX

Deliver crisp, volumetric, anime-grade 3D effects in Minecraft Forge 1.20.1 without external shader packs or plastic flat-colored geometry. Adapt multi-layer separation, 4x4 flipbook erosion, asymmetric silhouettes, and ground reaction directly to Minecraft's `PoseStack`, `VertexConsumer`, and `RenderType` pipeline.

## Workflow

1. **Motion Brief and 3-Value Palette:** State the eye path, front vs inner silhouette overlap, preserved negative space, and breakup event. Separate 3 value groups (bright specular core, saturated translucent mid-body, opaque dark anchor) so additive glow never washes out dark detail.
2. **6 Independent VFX Jobs:** Split silhouette (closed 3D prisms/spires/waves), pigment vs light (`entityCutoutNoCull` for ink/dark anchor, `entityTranslucent` for ice/glass/water, `eyes` strictly for sparks/thin rims), stepped flipbook motion, short impact flashes (3-tick anime impact frame: 1 dark -> 2 bright), ground reaction (surface-aligned crescents + foliage clearing), and ballistic fragments.
3. **Flipbook UV Contract:** Use 4x4 non-looping erosion sheets with half-texel inset (`0.5 / sheetPx`) and an explicit zero-coverage frame 15.
4. **Forge 1.20.1 QA Gate:** Always set `noCulling = true` + `getBoundingBoxForCulling()`, sync `SYNC_AGE` and velocity before `addFreshEntity`, isolate `net.minecraft.client.*` via `DistExecutor`, avoid `setNoGravity(true)` on mobility skills, and run cross-file static symbol/arity/lambda checks before shipping.
