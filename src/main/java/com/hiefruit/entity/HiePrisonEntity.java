package com.hiefruit.entity;

import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.network.HieNetwork;
import com.hiefruit.registry.HieEntities;
import com.hiefruit.skill.HieSkillManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/**
 * Lang Mo Bang 5 Lop Day Dac (Multi-Layer Glacial Tomb — Ice Time Capsule & ICE AGE):
 *  - Chong nhieu lop tinh the day (be chan + khoi bat giac + 7 gai bang nghieng chong cheo + vuong mien pha le).
 *  - Combo Vo Bang (+45% True Shatter Damage + AoE Frost Shrapnel 5.5 block + 3-Tick Impact Frame!).
 */
public class HiePrisonEntity extends Entity {
    private static final EntityDataAccessor<Float> WIDTH =
            SynchedEntityData.defineId(HiePrisonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT =
            SynchedEntityData.defineId(HiePrisonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(HiePrisonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_AGE =
            SynchedEntityData.defineId(HiePrisonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEED =
            SynchedEntityData.defineId(HiePrisonEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;
    private UUID victimUuid;
    private int ageTicks = 0;

    public HiePrisonEntity(EntityType<? extends HiePrisonEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static HiePrisonEntity encase(ServerLevel sl, ServerPlayer owner, LivingEntity victim, int durationTicks) {
        AABB checkBox = victim.getBoundingBox().inflate(1.8);
        for (HiePrisonEntity existing : sl.getEntitiesOfClass(HiePrisonEntity.class, checkBox)) {
            if (victim.getUUID().equals(existing.victimUuid)) {
                existing.ageTicks = 0;
                existing.setMaxLife(Math.max(existing.getMaxLife(), durationTicks));
                return existing;
            }
        }
        HiePrisonEntity e = new HiePrisonEntity(HieEntities.HIE_PRISON.get(), sl);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.victimUuid = victim.getUUID();
        e.setPos(victim.getX(), victim.getY(), victim.getZ());
        e.setPrisonWidth(Math.max(1.75F, victim.getBbWidth() * 1.95F));
        e.setPrisonHeight(Math.max(2.85F, victim.getBbHeight() * 1.48F));
        e.setMaxLife(durationTicks);
        e.setSyncAge(0);
        e.setPrisonSeed(sl.random.nextInt(100000));
        sl.addFreshEntity(e);

        sl.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.9F, 0.65F);
        sl.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.8F, 0.58F);
        sl.sendParticles(ParticleTypes.SNOWFLAKE, victim.getX(), victim.getY() + 1.0, victim.getZ(), 24, 0.9, 1.1, 0.9, 0.05);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(WIDTH, 1.9F);
        this.entityData.define(HEIGHT, 3.0F);
        this.entityData.define(MAX_LIFE, 90);
        this.entityData.define(SYNC_AGE, 0);
        this.entityData.define(SEED, 42);
    }

    public float getPrisonWidth() { return entityData.get(WIDTH); }
    public void setPrisonWidth(float w) { entityData.set(WIDTH, w); }
    public float getPrisonHeight() { return entityData.get(HEIGHT); }
    public void setPrisonHeight(float h) { entityData.set(HEIGHT, h); }
    public int getMaxLife() { return entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { entityData.set(MAX_LIFE, m); }
    public int getSyncAge() { return entityData.get(SYNC_AGE); }
    public void setSyncAge(int a) { entityData.set(SYNC_AGE, a); }
    public int getPrisonSeed() { return entityData.get(SEED); }
    public void setPrisonSeed(int s) { entityData.set(SEED, s); }
    public int getAgeTicks() { return this.level().isClientSide ? getSyncAge() : ageTicks; }
    public UUID getVictimUuid() { return victimUuid; }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        if (this.level() instanceof ServerLevel sl) {
            setSyncAge(ageTicks);
            Entity vEnt = victimUuid != null ? sl.getEntity(victimUuid) : null;
            if (!(vEnt instanceof LivingEntity victim) || !victim.isAlive()) {
                shatterNormally(sl);
                return;
            }
            this.setPos(victim.getX(), victim.getY(), victim.getZ());
            if (!(victim instanceof ServerPlayer)) {
                victim.setDeltaMovement(0, Math.min(0, victim.getDeltaMovement().y), 0);
                victim.hurtMarked = true;
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 10, false, false));
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 12, 4, false, false));
                victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 12, 4, false, false));
            } else {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 5, false, true));
            }
            victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 180));

            if (ageTicks % 10 == 0) {
                float p = ageTicks / (float) Math.max(1, getMaxLife());
                sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 0.95F, 0.65F + p * 0.65F);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + getPrisonHeight() * 0.5, getZ(), 8, 0.9, 1.0, 0.9, 0.03);
            }
            if (ageTicks >= getMaxLife()) {
                shatterNormally(sl);
            }
        }
    }

    public void shatterNormally(ServerLevel sl) {
        Vec3 c = position().add(0, getPrisonHeight() * 0.5, 0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, c.x, c.y, c.z, getPrisonWidth() * 1.6F, 18), sl, c, 80.0);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.6F, 0.78F);
        this.discard();
    }

    /**
     * COMBO VO BANG (+45% True Shatter Bonus + AoE Frost Shrapnel 5.5b + 3-Tick Impact Frame + 16 manh pha le 3D!)
     */
    public void triggerComboShatter(ServerLevel sl, ServerPlayer breaker, LivingEntity victim, float bonusDamage) {
        Vec3 c = position().add(0, getPrisonHeight() * 0.5, 0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_SHATTER_BURST, c.x, c.y, c.z, Math.max(4.6F, getPrisonWidth() * 2.5F), 24), sl, c, 112.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, c.x, c.y, c.z, 5.2F, 26), sl, c, 112.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, getX(), getY() + 0.08, getZ(), 5.8F, 18, 0.0F), sl, c, 96.0);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.6F, 0.52F);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.6F, 0.48F);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.6F, 0.72F);

        for (int i = 0; i < 16; i++) {
            double a = (Math.PI * 2.0 * i) / 16.0 + sl.random.nextDouble() * 0.3;
            Vec3 dv = new Vec3(Math.cos(a) * (0.45 + sl.random.nextDouble() * 0.52),
                    0.50 + sl.random.nextDouble() * 0.48,
                    Math.sin(a) * (0.45 + sl.random.nextDouble() * 0.52));
            HieIceDebrisEntity.spawn(sl, c, dv, 0.62F + sl.random.nextFloat() * 0.38F, 36);
        }

        this.discard();
        if (victim.isAlive() && bonusDamage > 0.1F) {
            HieSkillManager.applyHieDamage(sl, breaker, victim, bonusDamage, true, true);
        }
        // AoE Frost Shrapnel (5.5 block) gay sat thuong lan cho ke dich xung quanh!
        if (breaker != null) {
            HieSkillManager.addAbsoluteZero(breaker, 12.0F);
            for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(5.5),
                    en -> en != victim && HieSkillManager.isEnemyTarget(breaker, en))) {
                HieSkillManager.applyHieDamage(sl, breaker, near, Math.max(6.0F, bonusDamage * 0.65F), true, false);
                near.setTicksFrozen(Math.max(near.getTicksFrozen(), 140));
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(4.0, getPrisonWidth() * 1.8 + 2.0);
        return new AABB(getX() - r, getY() - 1.5, getZ() - r, getX() + r, getY() + getPrisonHeight() + 3.0, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) { return distSqr < 36100.0; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        if (tag.hasUUID("Victim")) victimUuid = tag.getUUID("Victim");
        ageTicks = tag.getInt("Age"); setSyncAge(ageTicks);
        setPrisonWidth(tag.getFloat("W")); setPrisonHeight(tag.getFloat("H"));
        setMaxLife(tag.getInt("ML")); setPrisonSeed(tag.getInt("Sd"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        if (victimUuid != null) tag.putUUID("Victim", victimUuid);
        tag.putInt("Age", ageTicks);
        tag.putFloat("W", getPrisonWidth()); tag.putFloat("H", getPrisonHeight());
        tag.putInt("ML", getMaxLife()); tag.putInt("Sd", getPrisonSeed());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
