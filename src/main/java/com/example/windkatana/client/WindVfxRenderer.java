package com.example.windkatana.client;

import com.example.windkatana.WindKatanaMod;
import com.example.windkatana.entity.WindVfxEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3f;

public class WindVfxRenderer extends EntityRenderer<WindVfxEntity> {
    private static final Identifier TEXTURE = WindKatanaMod.id("textures/entity/wind_vfx.png");

    public WindVfxRenderer(EntityRendererFactory.Context context) { super(context); }

    @Override
    public Identifier getTexture(WindVfxEntity entity) { return TEXTURE; }

    @Override
    public void render(WindVfxEntity entity, float yaw, float tickDelta,
                       MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        matrices.push();
        float age = entity.age + tickDelta;
        float alpha = Math.max(0.0f, 1.0f - age / Math.max(1.0f, entity.getMaxAge()));
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEXTURE));
        int mode = entity.getMode();

        if (mode == WindVfxEntity.MODE_TORNADO) {
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(age * 35.0f));
            drawCone(vc, matrices.peek().getPositionMatrix(), 16, 1.5f, 14.0f, 14.0f,
                alpha * 0.45f, 225, 240, 255);
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-age * 55.0f));
            drawCone(vc, matrices.peek().getPositionMatrix(), 12, 0.8f, 6.0f, 11.0f,
                alpha * 0.70f, 255, 255, 255);
        } else if (mode == WindVfxEntity.MODE_RING || mode == WindVfxEntity.MODE_SHOCKWAVE) {
            float radius = 1.0f + age * (mode == WindVfxEntity.MODE_SHOCKWAVE ? 0.9f : 1.3f);
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(age * 24.0f));
            drawCone(vc, matrices.peek().getPositionMatrix(), 20, radius, radius + 1.5f,
                0.8f, alpha * 0.75f, 240, 248, 255);
        } else if (mode == WindVfxEntity.MODE_GALE) {
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-entity.getYaw()));
            matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(entity.getPitch() + 90.0f));
            matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(age * 60.0f));
            drawCone(vc, matrices.peek().getPositionMatrix(), 14, 0.4f, 3.2f, 11.0f,
                alpha * 0.65f, 235, 245, 255);
        } else {
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-entity.getYaw()));
            matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(entity.getPitch()));
            drawArc(vc, matrices.peek().getPositionMatrix(), 12, 2.8f, 0.55f,
                alpha * 0.9f, 255, 255, 255);
        }
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, consumers, light);
    }

    private static void drawCone(VertexConsumer vc, Matrix4f matrix, int segments,
                                 float bottomRadius, float topRadius, float height,
                                 float alpha, int red, int green, int blue) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        for (int i = 0; i < segments; i++) {
            float u0 = (float) i / segments, u1 = (float) (i + 1) / segments;
            double a0 = u0 * Math.PI * 2, a1 = u1 * Math.PI * 2;
            float x0b = (float) Math.cos(a0) * bottomRadius;
            float z0b = (float) Math.sin(a0) * bottomRadius;
            float x1b = (float) Math.cos(a1) * bottomRadius;
            float z1b = (float) Math.sin(a1) * bottomRadius;
            float x0t = (float) Math.cos(a0) * topRadius;
            float z0t = (float) Math.sin(a0) * topRadius;
            float x1t = (float) Math.cos(a1) * topRadius;
            float z1t = (float) Math.sin(a1) * topRadius;
            vc.vertex(matrix, x0b, 0, z0b).color(red, green, blue, a).texture(u0, 1)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
            vc.vertex(matrix, x1b, 0, z1b).color(red, green, blue, a).texture(u1, 1)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
            vc.vertex(matrix, x1t, height, z1t).color(red, green, blue, a).texture(u1, 0)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
            vc.vertex(matrix, x0t, height, z0t).color(red, green, blue, a).texture(u0, 0)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
        }
    }

    private static void drawArc(VertexConsumer vc, Matrix4f matrix, int segments,
                                float radius, float width, float alpha,
                                int red, int green, int blue) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        for (int i = 0; i < segments; i++) {
            float u0 = (float) i / segments, u1 = (float) (i + 1) / segments;
            double angle0 = (u0 - 0.5) * Math.PI * 1.1;
            double angle1 = (u1 - 0.5) * Math.PI * 1.1;
            float x0 = (float) Math.sin(angle0) * radius;
            float z0 = (float) Math.cos(angle0) * radius;
            float x1 = (float) Math.sin(angle1) * radius;
            float z1 = (float) Math.cos(angle1) * radius;
            vc.vertex(matrix, x0, -width, z0).color(red, green, blue, a).texture(u0, 1)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
            vc.vertex(matrix, x1, -width, z1).color(red, green, blue, a).texture(u1, 1)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
            vc.vertex(matrix, x1, width, z1).color(red, green, blue, a).texture(u1, 0)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
            vc.vertex(matrix, x0, width, z0).color(red, green, blue, a).texture(u0, 0)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
        }
    }
}
