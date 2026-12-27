package com.example.windkatana.network;

import com.example.windkatana.WindKatanaMod;
import com.example.windkatana.entity.WindVfxEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.*;

public final class WindPackets {
    private static final float DAMAGE_SCALE = 1.0f;
    private static final long CHARGE_MS_REQUIRED = 2000L;
    private static final UUID SLOW_UUID = UUID.fromString("6a5c6d6c-3b87-4c9a-9c5a-2b55c7f7c101");
    private static final Map<UUID, Long> chargeStartMs = new HashMap<>();
    private static final Map<UUID, DashState> activeDashes = new HashMap<>();
    private static final Map<UUID, GaleState> activeGales = new HashMap<>();
    private static final Map<UUID, BuriedState> buriedTargets = new HashMap<>();
    private static final List<TornadoTask> activeTornadoes = new ArrayList<>();

    private record DashState(int ticksLeft, Vec3d direction, boolean dashing) {}
    private record GaleState(int ticksLeft) {}
    private record BuriedState(int slowTicksLeft, int noJumpTicksLeft) {}
    private static final class TornadoTask {
        final ServerWorld world;
        final Vec3d center;
        int tick;
        TornadoTask(ServerWorld world, Vec3d center) {
            this.world = world;
            this.center = center;
        }
    }

    private WindPackets() {}

    public static boolean isJumpBlocked(LivingEntity entity) {
        BuriedState state = buriedTargets.get(entity.getUuid());
        return state != null && state.noJumpTicksLeft() > 0;
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(WindKatanaMod.CHARGE_START_PACKET,
            (server, player, handler, buf, responseSender) ->
                server.execute(() -> chargeStartMs.put(player.getUuid(), System.currentTimeMillis())));

        ServerPlayNetworking.registerGlobalReceiver(WindKatanaMod.CHARGED_SLASH_PACKET,
            (server, player, handler, buf, responseSender) -> server.execute(() -> {
                Long started = chargeStartMs.remove(player.getUuid());
                if (started == null || System.currentTimeMillis() - started < CHARGE_MS_REQUIRED) return;
                if (player.getMainHandStack().getItem() == WindKatanaMod.WIND_KATANA) executeChargedSlash(player);
            }));

        ServerPlayNetworking.registerGlobalReceiver(WindKatanaMod.SHIFT_SWING_PACKET,
            (server, player, handler, buf, responseSender) ->
                server.execute(() -> {
                    if (player.getMainHandStack().getItem() == WindKatanaMod.WIND_KATANA) executeShiftLaunch(player);
                }));

        ServerPlayNetworking.registerGlobalReceiver(WindKatanaMod.TORNADO_PACKET,
            (server, player, handler, buf, responseSender) -> server.execute(() -> {
                if (player.getMainHandStack().getItem() != WindKatanaMod.WIND_KATANA) return;
                ServerWorld world = player.getServerWorld();
                Vec3d pos = player.getPos();
                world.spawnEntity(new WindVfxEntity(world, pos.x, pos.y, pos.z,
                    WindVfxEntity.MODE_TORNADO, 70, 40.0f, player.getYaw(), 0f));
                activeTornadoes.add(new TornadoTask(world, pos));
            }));

        ServerPlayNetworking.registerGlobalReceiver(WindKatanaMod.WIND_BLAST_PACKET,
            (server, player, handler, buf, responseSender) -> server.execute(() -> {
                if (player.getMainHandStack().getItem() == WindKatanaMod.WIND_KATANA)
                    activeGales.put(player.getUuid(), new GaleState(60));
            }));

        ServerTickEvents.END_SERVER_TICK.register(WindPackets::onServerTick);
    }

    private static void executeChargedSlash(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d origin = player.getPos().add(look.multiply(2.0)).add(0, 1.0, 0);
        world.spawnEntity(new WindVfxEntity(world, origin.x, origin.y, origin.z,
            WindVfxEntity.MODE_SLASH, 10, 4.0f, player.getYaw(), player.getPitch()));
        player.addVelocity(-look.x, 0.12, -look.z);
        player.velocityModified = true;

        Box box = new Box(origin.x - 4, origin.y - 2.5, origin.z - 4,
            origin.x + 4, origin.y + 2.5, origin.z + 4);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, box,
            e -> e != player && e.isAlive())) {
            target.damage(DamageSource.player(player), 50.0f * DAMAGE_SCALE);
            Vec3d push = target.getPos().subtract(player.getPos()).normalize().multiply(3.0);
            target.addVelocity(push.x, 0.35, push.z);
            target.velocityModified = true;
        }
    }

    private static void executeShiftLaunch(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d pos = player.getPos();
        player.teleport(pos.x, pos.y + 20.0, pos.z);
        player.fallDistance = 0.0f;
        world.spawnEntity(new WindVfxEntity(world, pos.x, pos.y + 20.0, pos.z,
            WindVfxEntity.MODE_RING, 18, 10.0f, player.getYaw(), 0f));

        Box ring = new Box(pos.x - 10, pos.y - 3, pos.z - 10,
            pos.x + 10, pos.y + 23, pos.z + 10);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, ring,
            e -> e != player && e.isAlive())) {
            target.damage(DamageSource.player(player), 35.0f * DAMAGE_SCALE);
            Vec3d away = target.getPos().subtract(pos).normalize();
            target.addVelocity(away.x * 4, 0.4, away.z * 4);
            target.velocityModified = true;
        }
        activeDashes.put(player.getUuid(), new DashState(20, Vec3d.ZERO, false));
    }

    private static void onServerTick(MinecraftServer server) {
        tickDashes(server);
        tickGales(server);
        tickTornadoes();
        tickBuried(server);
    }

    private static void tickDashes(MinecraftServer server) {
        Iterator<Map.Entry<UUID, DashState>> it = activeDashes.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, DashState> entry = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player == null) { it.remove(); continue; }
            DashState state = entry.getValue();
            if (!state.dashing()) {
                player.setVelocity(0, 0.02, 0);
                player.velocityModified = true;
                player.fallDistance = 0;
                if (state.ticksLeft() <= 1) {
                    entry.setValue(new DashState(45, player.getRotationVec(1.0f).normalize(), true));
                } else {
                    entry.setValue(new DashState(state.ticksLeft() - 1, Vec3d.ZERO, false));
                }
                continue;
            }

            player.setVelocity(state.direction().multiply(2.1));
            player.velocityModified = true;
            player.fallDistance = 0;
            List<LivingEntity> hit = player.world.getEntitiesByClass(LivingEntity.class,
                player.getBoundingBox().expand(1.6), e -> e != player && e.isAlive());
            if (player.horizontalCollision || player.verticalCollision || !hit.isEmpty()
                || state.ticksLeft() <= 1) {
                ServerWorld world = player.getServerWorld();
                Vec3d p = player.getPos();
                world.spawnEntity(new WindVfxEntity(world, p.x, p.y, p.z,
                    WindVfxEntity.MODE_SHOCKWAVE, 16, 7.0f, player.getYaw(), 0f));
                for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class,
                    player.getBoundingBox().expand(6.0), e -> e != player && e.isAlive())) {
                    target.damage(DamageSource.player(player), 100.0f * DAMAGE_SCALE);
                }
                it.remove();
            } else {
                entry.setValue(new DashState(state.ticksLeft() - 1, state.direction(), true));
            }
        }
    }

    private static void tickGales(MinecraftServer server) {
        Iterator<Map.Entry<UUID, GaleState>> it = activeGales.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, GaleState> entry = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player == null) { it.remove(); continue; }
            GaleState state = entry.getValue();
            ServerWorld world = player.getServerWorld();
            Vec3d look = player.getRotationVec(1.0f).normalize();
            Vec3d start = player.getEyePos().add(look.multiply(2.0));
            if (state.ticksLeft() % 6 == 0) {
                world.spawnEntity(new WindVfxEntity(world, start.x, start.y, start.z,
                    WindVfxEntity.MODE_GALE, 8, 3.0f, player.getYaw(), player.getPitch()));
            }
            Box beam = new Box(start.x - 3, start.y - 2.5, start.z - 3,
                start.x + 3, start.y + 2.5, start.z + 3).stretch(look.multiply(12.0));
            for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, beam,
                e -> e != player && e.isAlive())) {
                target.addVelocity(look.x * 0.12, 0.03, look.z * 0.12);
                target.velocityModified = true;
                if (state.ticksLeft() % 20 == 0)
                    target.damage(DamageSource.player(player), 10.0f * DAMAGE_SCALE);
            }
            if (state.ticksLeft() <= 1) it.remove();
            else entry.setValue(new GaleState(state.ticksLeft() - 1));
        }
    }

    private static void tickTornadoes() {
        Iterator<TornadoTask> it = activeTornadoes.iterator();
        while (it.hasNext()) {
            TornadoTask task = it.next();
            Box area = new Box(task.center.x - 40, task.center.y - 10, task.center.z - 40,
                task.center.x + 40, task.center.y + 25, task.center.z + 40);
            if (task.tick < 25) {
                for (LivingEntity entity : task.world.getEntitiesByClass(LivingEntity.class,
                    area, LivingEntity::isAlive)) {
                    entity.setVelocity(entity.getVelocity().x * 0.4, 0.65,
                        entity.getVelocity().z * 0.4);
                    entity.velocityModified = true;
                }
            } else if (task.tick == 25) {
                for (LivingEntity entity : task.world.getEntitiesByClass(LivingEntity.class,
                    area, LivingEntity::isAlive)) {
                    entity.setVelocity(0, -2.4, 0);
                    entity.velocityModified = true;
                    buriedTargets.put(entity.getUuid(), new BuriedState(100, 40));
                }
            }
            task.tick++;
            if (task.tick >= 70) it.remove();
        }
    }

    private static void tickBuried(MinecraftServer server) {
        Iterator<Map.Entry<UUID, BuriedState>> it = buriedTargets.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, BuriedState> entry = it.next();
            LivingEntity entity = findLiving(server, entry.getKey());
            BuriedState state = entry.getValue();
            if (entity == null || !entity.isAlive()) {
                if (entity != null) applyMoveSlow(entity, false);
                it.remove();
                continue;
            }
            applyMoveSlow(entity, state.slowTicksLeft() > 0);
            int slow = Math.max(0, state.slowTicksLeft() - 1);
            int jump = Math.max(0, state.noJumpTicksLeft() - 1);
            if (slow == 0 && jump == 0) {
                applyMoveSlow(entity, false);
                it.remove();
            } else {
                entry.setValue(new BuriedState(slow, jump));
            }
        }
    }

    private static void applyMoveSlow(LivingEntity entity, boolean enable) {
        EntityAttributeInstance attribute = entity.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (attribute == null) return;
        attribute.removeModifier(SLOW_UUID);
        if (enable) {
            attribute.addTemporaryModifier(new EntityAttributeModifier(SLOW_UUID,
                "windkatana_slow", -0.30, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    private static LivingEntity findLiving(MinecraftServer server, UUID uuid) {
        for (ServerWorld world : server.getWorlds()) {
            net.minecraft.entity.Entity entity = world.getEntity(uuid);
            if (entity instanceof LivingEntity living) return living;
        }
        return null;
    }
}
