# PIKA PIKA NO MI — Implementation Plan (v7.0.0)

1. **Package Layout (`com.pikafruit.*`):**
   - `config/PikaConfig.java` — full server config (`yonkofruits-pika-common.toml`)
   - `registry/{PikaItems,PikaEntities}.java`
   - `capability/{IPikaData,PikaData,PikaDataProvider,PikaCapabilityEvents}.java`
   - `energy/PhotonEnergyManager.java`
   - `combat/{LightMarkManager,PhotonDamageResolver,PhotonBeamHitResolver}.java`
   - `movement/SafeTeleportService.java`
   - `item/{PikaFruitItem,AmaNoMurakumoItem}.java`
   - `entity/PikaProjectileEntity.java`
   - `network/{PikaInputC2S,SyncPikaDataS2C,PikaEffectS2C}.java`
   - `skill/{PikaAudio,PikaCombatEvents,PikaSkillManager}.java`
   - `command/PikaCommand.java`
   - `client/{PikaClientPacketHandler,PikaClientVfxState}.java`
   - `client/render/{PikaProceduralMeshes,PikaProjectileRenderer}.java`
2. **Shared Integrations (Zero Regression on Magu/Gura/Hie):**
   - `MaguFruitMod`, `MaguNetwork` (protocol `"6"`), `QuickFruitActionC2S`, `MaguConfigScreen` (4-fruit row), `YonkoCombatCore`, `LivingEntityMixin`, `HumanoidModelMixin`, `MaguClientRegistry`, `MaguClientEvents`, `YonkoModernHudOverlay` (8-slot Pika mode), `YonkoCastBarOverlay`, `EpicFightCompat`.
