# PIKA PIKA NO MI — Asset Manifest

## Generated Procedural PNG Textures (All Verified Real RGBA Alpha)
- `assets/yonkofruits/textures/item/pika_pika_no_mi.png` (32×32 procedural golden swirl fruit icon)
- `assets/yonkofruits/textures/item/ama_no_murakumo.png` (64×64 seamless golden light sword texture)
- `assets/yonkofruits/textures/vfx/pika_beam_body.png` (128×128 4-stop amber/gold beam strip, clean alpha border)
- `assets/yonkofruits/textures/vfx/pika_portal_hex.png` (128×128 hexagonal mirror gate, clean alpha border)
- `assets/yonkofruits/textures/vfx/pika_light_ring.png` (128×128 amber-gold shockwave ring, clean alpha border)
- `assets/yonkofruits/textures/vfx/pika_core_star.png` (128×128 premultiplied-black additive starburst)
- `assets/yonkofruits/textures/vfx/pika_mark_reticle.png` (128×128 golden optical crosshair reticle)

## Generated 3D JSON Models & Datapacks
- `assets/yonkofruits/models/item/pika_pika_no_mi.json`
- `assets/yonkofruits/models/item/ama_no_murakumo.json` (18-element razor golden katana/saber)
- `data/yonkofruits/capabilities/weapons/ama_no_murakumo.json` (`epicfight:tachi`)

## Audio Assets Status (HONEST DISCLOSURE)
- Custom `.ogg` sound files (`pika_charge_1..5`, `pika_tenrai_*`, etc.) were **NOT synthesized** in this environment.
- All 14 sound cues are currently implemented in `com.pikafruit.skill.PikaAudio` using layered vanilla Minecraft 1.20.1 `SoundEvents` (`AMETHYST_BLOCK_CHIME`, `BEACON_ACTIVATE`, `BEACON_POWER_SELECT`, `ENDERMAN_TELEPORT`, `WARDEN_SONIC_BOOM`, `GENERIC_EXPLODE`, `LIGHTNING_BOLT_THUNDER`, `PLAYER_ATTACK_SWEEP`, `TRIDENT_RIPTIDE_3`, `FIRECHARGE_USE`, `WARDEN_HEARTBEAT`). Custom `.ogg` + `sounds.json` can be dropped in later without changing skill code.
