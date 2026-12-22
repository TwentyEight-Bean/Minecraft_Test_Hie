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
 * Long Bang Luc Giac 3D (Ice Time Capsule & Ice Age):
 *  - Dong bang muc tieu ben trong (trong suot co chu dich de van nhin ro mob bi dong bang + canh vat navy!).
 *  - Cho phep COMBO VO BANG (+40% True Shatter Damage + 3-tick Impact Frame + 16 manh bang 3D!).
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

    private UUID ownerUuid;
    private UUID victimUuid;
    private int ageTicks = 0;

    public HiePrisonEntity(EntityType<? extends HiePrisonEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static HiePrisonEntity encase(ServerLevel sl, ServerPlayer owner, LivingEntity victim, int durationTicks) {
        // Neu victim da co long bang -> lam moi thoi gian
        AABB checkBox = victim.getBoundingBox().inflate(1.5);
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
        e.setPrisonWidth(Math.max(1.35F, victim.getBbWidth() * 1.45F));
        e.setPrisonHeight(Math.max(2.35F, victim.getBbHeight() * 1.28F));
        e.setMaxLife(durationTicks);
        e.setSyncAge(0);
        sl.addFreshEntity(e);

        sl.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.6F, 0.72F);
        sl.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.5F, 0.65F);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(WIDTH, 1.6F);
        this.entityData.define(HEIGHT, 2.6F);
        this.entityData.define(MAX_LIFE, 70);
        this.entityData.define(SYNC_AGE, 0);
    }

    public float getPrisonWidth() { return entityData.get(WIDTH); }
    public void setPrisonWidth(float w) { entityData.set(WIDTH, w); }
    public float getPrisonHeight() { return entityData.get(HEIGHT); }
    public void setPrisonHeight(float h) { entityData.set(HEIGHT, h); }
    public int getMaxLife() { return entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { entityData.set(MAX_LIFE, m); }
    public int getSyncAge() { return entityData.get(SYNC_AGE); }
    public void setSyncAge(int a) { entityData.set(SYNC_AGE, a); }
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
            // Giu chan muc tieu trong khoi bang + lanh cong!
            this.setPos(victim.getX(), victim.getY(), victim.getZ());
            if (!(victim instanceof ServerPlayer)) {
                victim.setDeltaMovement(0, Math.min(0, victim.getDeltaMovement().y), 0);
                victim.hurtMarked = true;
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 10, false, false));
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10, 4, false, false));
            } else {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 4, false, true));
            }
            victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 160));

            if (ageTicks % 12 == 0) {
                float p = ageTicks / (float) Math.max(1, getMaxLife());
                sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 0.85F, 0.72F + p * 0.55F);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + getPrisonHeight() * 0.5, getZ(), 5, 0.7, 0.8, 0.7, 0.02);
            }
            if (ageTicks >= getMaxLife()) {
                shatterNormally(sl);
            }
        }
    }

    public void shatterNormally(ServerLevel sl) {
        Vec3 c = position().add(0, getPrisonHeight() * 0.5, 0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, c.x, c.y, c.z, getPrisonWidth() * 1.4F, 18), sl, c, 72.0);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 0.85F);
        this.discard();
    }

    /**
     * COMBO VO BANG (+40% True Shatter Bonus + 3-Tick Impact Frame + 14 manh pha le 3D vang ra!)
     */
    public void triggerComboShatter(ServerLevel sl, ServerPlayer breaker, LivingEntity victim, float bonusDamage) {
        Vec3 c = position().add(0, getPrisonHeight() * 0.5, 0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_SHATTER_BURST, c.x, c.y, c.z, Math.max(3.8F, getPrisonWidth() * 2.2F), 22), sl, c, 96.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, c.x, c.y, c.z, 4.4F, 24), sl, c, 96.0);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.4F, 0.58F);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.4F, 0.52F);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 0.80F);

        for (int i = 0; i < 14; i++) {
            double a = (Math.PI * 2.0 * i) / 14.0 + sl.random.nextDouble() * 0.3;
            Vec3 dv = new Vec3(Math.cos(a) * (0.42 + sl.random.nextDouble() * 0.45),
                    0.48 + sl.random.nextDouble() * 0.45,
                    Math.sin(a) * (0.42 + sl.random.nextDouble() * 0.45));
            HieIceDebrisEntity.spawn(sl, c, dv, 0.55F + sl.random.nextFloat() * 0.35F, 34);
        }

        this.discard();
        if (victim.isAlive() && bonusDamage > 0.1F) {
            HieSkillManager.applyHieDamage(sl, breaker, victim, bonusDamage, true, true);
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(3.0, getPrisonWidth() + 1.5);
        return new AABB(getX() - r, getY() - 1.0, getZ() - r, getX() + r, getY() + getPrisonHeight() + 2.0, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) { return distSqr < 32400.0; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        if (tag.hasUUID("Victim")) victimUuid = tag.getUUID("Victim");
        ageTicks = tag.getInt("Age"); setSyncAge(ageTicks);
        setPrisonWidth(tag.getFloat("W")); setPrisonHeight(tag.getFloat("H"));
        setMaxLife(tag.getInt("ML"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        if (victimUuid != null) tag.putUUID("Victim", victimUuid);
        tag.putInt("Age", ageTicks);
        tag.putFloat("W", getPrisonWidth()); tag.putFloat("H", getPrisonHeight());
        tag.putInt("ML", getMaxLife());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
