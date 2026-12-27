package com.example.windkatana.client;

import com.example.windkatana.WindKatanaMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class WindKatanaClient implements ClientModInitializer {
    private static final int CHARGE_TICKS_REQUIRED = 40;
    private static int chargeTicks;
    private static boolean charging;
    private static boolean prevShiftAttack;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(WindKatanaMod.WIND_VFX, WindVfxRenderer::new);

        KeyBinding tornado = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.windkatana.tornado", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.windkatana"));
        KeyBinding blast = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.windkatana.wind_blast", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.windkatana"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) { reset(); return; }
            boolean holding = client.player.getMainHandStack().getItem() == WindKatanaMod.WIND_KATANA;
            if (!holding) { reset(); return; }

            boolean attackDown = client.options.attackKey.isPressed();
            boolean sneaking = client.player.isSneaking();
            boolean shiftAttackEdge = sneaking && attackDown && !prevShiftAttack;
            prevShiftAttack = sneaking && attackDown;

            if (shiftAttackEdge) {
                ClientPlayNetworking.send(WindKatanaMod.SHIFT_SWING_PACKET, PacketByteBufs.empty());
                reset();
                return;
            }

            if (attackDown && !sneaking) {
                if (!charging) {
                    charging = true;
                    chargeTicks = 0;
                    ClientPlayNetworking.send(WindKatanaMod.CHARGE_START_PACKET, PacketByteBufs.empty());
                }
                chargeTicks++;
            } else if (charging) {
                if (chargeTicks >= CHARGE_TICKS_REQUIRED)
                    ClientPlayNetworking.send(WindKatanaMod.CHARGED_SLASH_PACKET, PacketByteBufs.empty());
                reset();
            }

            while (tornado.wasPressed())
                ClientPlayNetworking.send(WindKatanaMod.TORNADO_PACKET, PacketByteBufs.empty());
            while (blast.wasPressed())
                ClientPlayNetworking.send(WindKatanaMod.WIND_BLAST_PACKET, PacketByteBufs.empty());
        });
    }

    private static void reset() {
        charging = false;
        chargeTicks = 0;
        prevShiftAttack = false;
    }
}
