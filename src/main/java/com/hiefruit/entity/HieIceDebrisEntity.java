package com.hiefruit.entity;

import com.hiefruit.registry.HieEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Manh pha le bang 3D vang xoay lon nhao theo quy dao dan dao (co trong luc & luc can, khong dong deu!).
 */
public class HieIceDebrisEntity extends Entity {
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(HieIceDebrisEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(HieIceDebrisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_AGE =
            SynchedEntityData.defineId(HieIceDebrisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEED =
            SynchedEntityData.defineId(HieIceDebrisEntity.class, EntityDataSerializers.INT);

    private int ageTicks = 0;

    public HieIceDebrisEntity(EntityType<? extends HieIceDebrisEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static HieIceDebrisEntity spawn(ServerLevel sl, Vec3 pos, Vec3 vel, float scale, int maxLife) {
        HieIceDebrisEntity e = new HieIceDebrisEntity(HieEntities.HIE_DEBRIS.get(), sl);
        e.setPos(pos.x, pos.y, pos.z);
        e.setDeltaMovement(vel);
        e.setShardScale(scale);
        e.setMaxLife(maxLife);
        e.setSyncAge(0);
        e.setShardSeed(sl.random.nextInt(100000));
        sl.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SCALE, 0.7F);
        this.entityData.define(MAX_LIFE, 44);
        this.entityData.define(SYNC_AGE, 0);
        this.entityData.define(SEED, 1);
    }

    public float getShardScale() { return entityData.get(SCALE); }
    public void setShardScale(float s) { entityData.set(SCALE, s); }
    public int getMaxLife() { return entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { entityData.set(MAX_LIFE, m); }
    public int getSyncAge() { return entityData.get(SYNC_AGE); }
    public void setSyncAge(int a) { entityData.set(SYNC_AGE, a); }
    public int getShardSeed() { return entityData.get(SEED); }
    public void setShardSeed(int s) { entityData.set(SEED, s); }
    public int getAgeTicks() { return this.level().isClientSide ? getSyncAge() : ageTicks; }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        Vec3 v = this.getDeltaMovement();
        this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        this.setDeltaMovement(v.x * 0.94, v.y - 0.055, v.z * 0.94);

        if (!this.level().isClientSide) {
            setSyncAge(ageTicks);
            if (ageTicks >= getMaxLife()) this.discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(2.0, getShardScale() * 2.5);
        return new AABB(getX() - r, getY() - r, getZ() - r, getX() + r, getY() + r, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) { return distSqr < 16384.0; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ageTicks = tag.getInt("Age");
        setSyncAge(ageTicks);
        setShardScale(tag.getFloat("Sc"));
        setMaxLife(tag.getInt("ML"));
        setShardSeed(tag.getInt("Sd"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", ageTicks);
        tag.putFloat("Sc", getShardScale());
        tag.putInt("ML", getMaxLife());
        tag.putInt("Sd", getShardSeed());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
