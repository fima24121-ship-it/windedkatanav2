package com.example.windkatana;

import com.example.windkatana.entity.WindVfxEntity;
import com.example.windkatana.item.WindKatanaItem;
import com.example.windkatana.network.WindPackets;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ToolMaterials;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

public class WindKatanaMod implements ModInitializer {

    public static final String MOD_ID = "windkatana";

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    public static final Identifier CHARGE_START_PACKET = id("charge_start");
    public static final Identifier CHARGED_SLASH_PACKET = id("charged_slash");
    public static final Identifier SHIFT_SWING_PACKET = id("shift_swing");
    public static final Identifier TORNADO_PACKET = id("tornado");
    public static final Identifier WIND_BLAST_PACKET = id("wind_blast");

    public static final Item WIND_KATANA;
    public static final EntityType<WindVfxEntity> WIND_VFX;

    static {
        WIND_KATANA = Registry.register(
            Registry.ITEM,
            id("wind_katana"),
            new WindKatanaItem(
                ToolMaterials.NETHERITE,
                3,
                -2.2f,
                new Item.Settings()
                    .group(ItemGroup.COMBAT)
                    .fireproof()
            )
        );

        WIND_VFX = Registry.register(
            Registry.ENTITY_TYPE,
            id("wind_vfx"),
            FabricEntityTypeBuilder.create(
                SpawnGroup.MISC,
                WindVfxEntity::new
            )
                .dimensions(EntityDimensions.fixed(1.0f, 1.0f))
                .trackRangeBlocks(96)
                .trackedUpdateRate(2)
                .build()
        );
    }

    @Override
    public void onInitialize() {
        WindPackets.registerServerReceivers();
    }
}
