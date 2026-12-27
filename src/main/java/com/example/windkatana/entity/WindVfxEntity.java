package com.example.windkatana.entity;

import com.example.windkatana.WindKatanaMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.World;

public class WindVfxEntity extends Entity {
    public static final int MODE_SLASH = 0;
    public static final int MODE_RING = 1;
    public static final int MODE_TORNADO = 2;
    public static final int MODE_GALE = 3;
    public static final int MODE_SHOCKWAVE = 4;

    private static final TrackedData<Integer> MODE =
        DataTracker.registerData(WindVfxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> MAX_AGE =
        DataTracker.registerData(WindVfxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> RADIUS =
        DataTracker.registerData(WindVfxEntity.class, TrackedDataHandlerRegistry.FLOAT);

    public WindVfxEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public WindVfxEntity(World world, double x, double y, double z, int mode,
                         int maxAge, float radius, float yaw, float pitch) {
        this(WindKatanaMod.WIND_VFX, world);
        updatePosition(x, y, z);
        setYaw(yaw);
        setPitch(pitch);
        setMode(mode);
        setMaxAge(maxAge);
        setRadius(radius);
    }

    @Override
    protected void initDataTracker() {
        dataTracker.startTracking(MODE, MODE_SLASH);
        dataTracker.startTracking(MAX_AGE, 12);
        dataTracker.startTracking(RADIUS, 3.0f);
    }

    public int getMode() { return dataTracker.get(MODE); }
    public void setMode(int value) { dataTracker.set(MODE, value); }
    public int getMaxAge() { return dataTracker.get(MAX_AGE); }
    public void setMaxAge(int value) { dataTracker.set(MAX_AGE, value); }
    public float getRadius() { return dataTracker.get(RADIUS); }
    public void setRadius(float value) { dataTracker.set(RADIUS, value); }

    @Override
    public void tick() {
        super.tick();
        if (world.isClient) spawnAmbientParticles();
        if (!world.isClient && age >= getMaxAge()) discard();
    }

    private void spawnAmbientParticles() {
        int mode = getMode();
        if (mode == MODE_TORNADO) {
            for (int i = 0; i < 14; i++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double r = 2.0 + random.nextDouble() * Math.min(getRadius(), 18.0);
                world.addParticle(ParticleTypes.CLOUD,
                    getX() + Math.cos(angle) * r, getY() + random.nextDouble() * 12.0,
                    getZ() + Math.sin(angle) * r, -Math.sin(angle) * 0.25, 0.2,
                    Math.cos(angle) * 0.25);
            }
        } else if (mode == MODE_RING || mode == MODE_SHOCKWAVE) {
            for (int i = 0; i < 18; i++) {
                double angle = Math.PI * 2.0 * i / 18.0;
                world.addParticle(ParticleTypes.POOF, getX(), getY() + 0.3, getZ(),
                    Math.cos(angle) * 0.45, 0.08, Math.sin(angle) * 0.45);
            }
        } else if (mode == MODE_SLASH) {
            world.addParticle(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.0, getZ(), 0, 0, 0);
        }
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        setMode(nbt.getInt("Mode"));
        setMaxAge(nbt.getInt("MaxAge"));
        setRadius(nbt.getFloat("Radius"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Mode", getMode());
        nbt.putInt("MaxAge", getMaxAge());
        nbt.putFloat("Radius", getRadius());
    }

    @Override
    public Packet<?> createSpawnPacket() {
        return new EntitySpawnS2CPacket(this);
    }
}
