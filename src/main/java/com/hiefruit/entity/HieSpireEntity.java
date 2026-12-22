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
 * Cum Tru Bang Pha Le 3D (Glacier Spire Cluster — 1 tru chinh + 3 manh phu nghieng goc + be bang chan!)
 */
public class HieSpireEntity extends Entity {
    private static final EntityDataAccessor<Float> HEIGHT =
            SynchedEntityData.defineId(HieSpireEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BASE_RAD =
            SynchedEntityData.defineId(HieSpireEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT_YAW =
            SynchedEntityData.defineId(HieSpireEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT_PITCH =
            SynchedEntityData.defineId(HieSpireEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(HieSpireEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_AGE =
            SynchedEntityData.defineId(HieSpireEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEED =
            SynchedEntityData.defineId(HieSpireEntity.class, EntityDataSerializers.INT);

    private int ageTicks = 0;

    public HieSpireEntity(EntityType<? extends HieSpireEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static HieSpireEntity spawn(ServerLevel sl, Vec3 pos, float height, float baseRadius,
                                       float yawDeg, float pitchDeg, int maxLife) {
        HieSpireEntity e = new HieSpireEntity(HieEntities.HIE_SPIRE.get(), sl);
        e.setPos(pos.x, pos.y, pos.z);
        e.setSpireHeight(height);
        e.setBaseRadius(baseRadius);
        e.setTiltYaw(yawDeg);
        e.setTiltPitch(pitchDeg);
        e.setMaxLife(maxLife);
        e.setSyncAge(0);
        e.setClusterSeed(sl.random.nextInt(100000));
        sl.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(HEIGHT, 8.0F);
        this.entityData.define(BASE_RAD, 1.5F);
        this.entityData.define(TILT_YAW, 0.0F);
        this.entityData.define(TILT_PITCH, 20.0F);
        this.entityData.define(MAX_LIFE, 80);
        this.entityData.define(SYNC_AGE, 0);
        this.entityData.define(SEED, 7);
    }

    public float getSpireHeight() { return entityData.get(HEIGHT); }
    public void setSpireHeight(float h) { entityData.set(HEIGHT, h); }
    public float getBaseRadius() { return entityData.get(BASE_RAD); }
    public void setBaseRadius(float r) { entityData.set(BASE_RAD, r); }
    public float getTiltYaw() { return entityData.get(TILT_YAW); }
    public void setTiltYaw(float y) { entityData.set(TILT_YAW, y); }
    public float getTiltPitch() { return entityData.get(TILT_PITCH); }
    public void setTiltPitch(float p) { entityData.set(TILT_PITCH, p); }
    public int getMaxLife() { return entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { entityData.set(MAX_LIFE, m); }
    public int getSyncAge() { return entityData.get(SYNC_AGE); }
    public void setSyncAge(int a) { entityData.set(SYNC_AGE, a); }
    public int getClusterSeed() { return entityData.get(SEED); }
    public void setClusterSeed(int s) { entityData.set(SEED, s); }
    public int getAgeTicks() { return this.level().isClientSide ? getSyncAge() : ageTicks; }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        if (!this.level().isClientSide) {
            setSyncAge(ageTicks);
            if (ageTicks >= getMaxLife()) this.discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(5.0, getSpireHeight() * 0.85 + 3.0);
        return new AABB(getX() - r, getY() - 2.0, getZ() - r, getX() + r, getY() + getSpireHeight() + 3.0, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) { return distSqr < 48400.0; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ageTicks = tag.getInt("Age"); setSyncAge(ageTicks);
        setSpireHeight(tag.getFloat("H")); setBaseRadius(tag.getFloat("R"));
        setTiltYaw(tag.getFloat("Y")); setTiltPitch(tag.getFloat("P"));
        setMaxLife(tag.getInt("ML")); setClusterSeed(tag.getInt("Sd"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", ageTicks);
        tag.putFloat("H", getSpireHeight()); tag.putFloat("R", getBaseRadius());
        tag.putFloat("Y", getTiltYaw()); tag.putFloat("P", getTiltPitch());
        tag.putInt("ML", getMaxLife()); tag.putInt("Sd", getClusterSeed());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
