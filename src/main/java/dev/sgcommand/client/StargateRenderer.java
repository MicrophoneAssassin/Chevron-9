package dev.sgcommand.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.sgcommand.SGCommand;
import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.gate.GateShape;
import dev.sgcommand.gate.GateState;
import dev.sgcommand.gate.Glyphs;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Draws the Stargate in the gate's local space: origin at the ring centre, +X to the gate's right,
 * +Y up, +Z out of the front face. Everything is procedural geometry on two small textures.
 */
public class StargateRenderer implements BlockEntityRenderer<StargateBlockEntity> {
    private static final ResourceLocation RING_TEX = SGCommand.id("textures/block/stargate_ring.png");
    private static final ResourceLocation HORIZON_TEX = SGCommand.id("textures/block/event_horizon.png");

    private static final float R_IN = (float) GateShape.RING_INNER;
    private static final float R_OUT = (float) GateShape.RING_OUTER - 0.05f;
    private static final float HALF_DEPTH = 0.4f;
    private static final int RING_SEGMENTS = 48;

    /** Angle (degrees, 0 = right, 90 = top) of chevrons 1..9. Chevron 7 is the top (master) chevron. */
    private static final float[] CHEVRON_ANGLES = {50, 10, -30, 130, 170, 210, 90, -70, -110};

    public StargateRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(StargateBlockEntity gate, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        Level level = gate.getLevel();
        if (level == null) {
            return;
        }
        Direction facing = gate.getFacing();
        GateState state = gate.getState();
        float time = level.getGameTime() + partialTick;
        float elapsed = (level.getGameTime() - gate.getStateStart()) + partialTick;
        BlockPos centerPos = BlockPos.containing(GateShape.center(gate.getBlockPos()));
        int light = LevelRenderer.getLightColor(level, centerPos);

        pose.pushPose();
        pose.translate(0.5, GateShape.CENTER_Y, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        PoseStack.Pose p = pose.last();

        VertexConsumer ring = buffers.getBuffer(RenderType.entityCutoutNoCull(RING_TEX));
        drawRingBody(ring, p, light);

        float spin = state == GateState.DIALING ? elapsed * 3.0f : 0.0f;
        drawGlyphTrack(ring, p, light, spin);
        drawChevrons(ring, p, light, gate.getChevrons(), state, elapsed);

        float iris = irisProgress(gate, time);
        if (iris > 0.01f) {
            drawIris(ring, p, light, iris);
        }

        if (state.hasHorizon()) {
            VertexConsumer horizon = buffers.getBuffer(RenderType.entityTranslucent(HORIZON_TEX));
            drawHorizon(horizon, p, state, elapsed, time, iris < 0.5f);
        }
        pose.popPose();
    }

    // ---------------------------------------------------------------- ring

    private static void drawRingBody(VertexConsumer vc, PoseStack.Pose p, int light) {
        float c = 0.62f;
        for (int i = 0; i < RING_SEGMENTS; i++) {
            float a0 = (float) (2 * Math.PI * i / RING_SEGMENTS);
            float a1 = (float) (2 * Math.PI * (i + 1) / RING_SEGMENTS);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            // front and back faces
            for (float z : new float[] {HALF_DEPTH, -HALF_DEPTH}) {
                float nz = Math.signum(z);
                quad(vc, p, light, c, c, c, 1,
                        R_IN * c0, R_IN * s0, z, 0, 0,
                        R_OUT * c0, R_OUT * s0, z, 0, 1,
                        R_OUT * c1, R_OUT * s1, z, 1, 1,
                        R_IN * c1, R_IN * s1, z, 1, 0,
                        0, 0, nz);
            }
            // outer rim
            quad(vc, p, light, c * 0.85f, c * 0.85f, c * 0.85f, 1,
                    R_OUT * c0, R_OUT * s0, HALF_DEPTH, 0, 0,
                    R_OUT * c0, R_OUT * s0, -HALF_DEPTH, 0, 1,
                    R_OUT * c1, R_OUT * s1, -HALF_DEPTH, 1, 1,
                    R_OUT * c1, R_OUT * s1, HALF_DEPTH, 1, 0,
                    c0, s0, 0);
            // inner rim
            quad(vc, p, light, c * 0.7f, c * 0.7f, c * 0.7f, 1,
                    R_IN * c0, R_IN * s0, HALF_DEPTH, 0, 0,
                    R_IN * c1, R_IN * s1, HALF_DEPTH, 1, 0,
                    R_IN * c1, R_IN * s1, -HALF_DEPTH, 1, 1,
                    R_IN * c0, R_IN * s0, -HALF_DEPTH, 0, 1,
                    -c0, -s0, 0);
        }
    }

    /** The inner track that carries the glyphs. It spins while the gate dials. */
    private static void drawGlyphTrack(VertexConsumer vc, PoseStack.Pose p, int light, float spinDegrees) {
        float rIn = R_IN + 0.02f;
        float rOut = R_IN + 0.42f;
        float z = HALF_DEPTH + 0.01f;
        for (int i = 0; i < RING_SEGMENTS; i++) {
            float a0 = (float) (2 * Math.PI * i / RING_SEGMENTS);
            float a1 = (float) (2 * Math.PI * (i + 1) / RING_SEGMENTS);
            for (float zz : new float[] {z, -z}) {
                quad(vc, p, light, 0.42f, 0.42f, 0.45f, 1,
                        rIn * cos(a0), rIn * sin(a0), zz, 0, 0,
                        rOut * cos(a0), rOut * sin(a0), zz, 0, 1,
                        rOut * cos(a1), rOut * sin(a1), zz, 1, 1,
                        rIn * cos(a1), rIn * sin(a1), zz, 1, 0,
                        0, 0, Math.signum(zz));
            }
        }
        // glyph marks
        float spin = (float) Math.toRadians(spinDegrees);
        float half = (float) (Math.PI / Glyphs.COUNT) * 0.45f;
        float gz = z + 0.01f;
        for (int k = 0; k < Glyphs.COUNT; k++) {
            float a = spin + (float) (2 * Math.PI * k / Glyphs.COUNT);
            float r0 = rIn + 0.08f, r1 = rOut - 0.08f;
            for (float zz : new float[] {gz, -gz}) {
                quad(vc, p, light, 0.82f, 0.8f, 0.72f, 1,
                        r0 * cos(a - half), r0 * sin(a - half), zz, 0, 0,
                        r1 * cos(a - half), r1 * sin(a - half), zz, 0, 1,
                        r1 * cos(a + half), r1 * sin(a + half), zz, 1, 1,
                        r0 * cos(a + half), r0 * sin(a + half), zz, 1, 0,
                        0, 0, Math.signum(zz));
            }
        }
    }

    private static void drawChevrons(VertexConsumer vc, PoseStack.Pose p, int light, int locked, GateState state, float elapsed) {
        boolean failing = state == GateState.FAILED;
        float z = HALF_DEPTH + 0.03f;
        for (int i = 0; i < CHEVRON_ANGLES.length; i++) {
            int number = i + 1;
            boolean lit = number <= locked && number <= 7;
            if (failing && number == 7) {
                lit = ((int) elapsed / 4) % 2 == 0; // the seventh chevron flickers and won't lock
            }
            float r, g, b;
            int l;
            if (lit) {
                r = 1.0f; g = 0.55f; b = 0.12f;
                l = LightTexture.FULL_BRIGHT;
            } else {
                r = 0.38f; g = 0.18f; b = 0.12f;
                l = light;
            }
            float a = (float) Math.toRadians(CHEVRON_ANGLES[i]);
            float tx = -sin(a), ty = cos(a); // tangent
            float ix = cos(a) * (R_OUT - 0.55f), iy = sin(a) * (R_OUT - 0.55f);
            float ox = cos(a) * (R_OUT + 0.12f), oy = sin(a) * (R_OUT + 0.12f);
            float wi = 0.14f, wo = 0.30f;
            for (float zz : new float[] {z, -z}) {
                quad(vc, p, l, r, g, b, 1,
                        ix - tx * wi, iy - ty * wi, zz, 0, 0,
                        ox - tx * wo, oy - ty * wo, zz, 0, 1,
                        ox + tx * wo, oy + ty * wo, zz, 1, 1,
                        ix + tx * wi, iy + ty * wi, zz, 1, 0,
                        0, 0, Math.signum(zz));
            }
        }
    }

    // ---------------------------------------------------------------- iris

    /** 0 = fully open, 1 = fully closed, animated over {@link StargateBlockEntity#IRIS_TICKS}. */
    private static float irisProgress(StargateBlockEntity gate, float time) {
        if (!gate.hasIris()) {
            return 0.0f;
        }
        float t = Math.max(0.0f, Math.min(1.0f, (time - gate.getIrisChangedAt()) / StargateBlockEntity.IRIS_TICKS));
        return gate.isIrisClosed() ? t : 1.0f - t;
    }

    /** Twelve overlapping blades that sweep in from the ring to the centre, drawn on both faces. */
    private static void drawIris(VertexConsumer vc, PoseStack.Pose p, int light, float progress) {
        final int blades = 12;
        float outer = R_IN + 0.2f; // tucked inside the ring body
        float inner = outer * (1.0f - progress);
        float twist = (1.0f - progress) * 0.9f;
        float step = (float) (2 * Math.PI / blades);
        for (int i = 0; i < blades; i++) {
            float a0 = i * step;
            float a1 = a0 + step * 1.15f;
            float shade = i % 2 == 0 ? 0.6f : 0.52f;
            float depth = 0.12f + i * 0.002f;
            for (float z : new float[] {depth, -depth}) {
                quad(vc, p, light, shade, shade, shade * 1.05f, 1,
                        outer * cos(a0), outer * sin(a0), z, 0, 0,
                        outer * cos(a1), outer * sin(a1), z, 1, 0,
                        inner * cos(a1 + twist), inner * sin(a1 + twist), z, 1, 1,
                        inner * cos(a0 + twist), inner * sin(a0 + twist), z, 0, 1,
                        0, 0, Math.signum(z));
            }
        }
    }

    // ---------------------------------------------------------------- event horizon

    private static void drawHorizon(VertexConsumer vc, PoseStack.Pose p, GateState state, float elapsed, float time, boolean allowKawoosh) {
        final int rings = 12;
        final int segs = 40;
        final float radius = (float) GateShape.HORIZON_RADIUS + 0.02f;

        float alpha = 0.88f;
        float kawoosh = 0.0f;
        if (state == GateState.OPENING) {
            // Bulges out to ~4.5 blocks and snaps back.
            if (elapsed < 20 && allowKawoosh) {
                kawoosh = 4.5f * (float) Math.sin(Math.PI * elapsed / 20.0);
            }
            alpha = Math.min(0.92f, 0.3f + elapsed / 10.0f);
        } else if (state == GateState.CLOSING) {
            alpha = 0.88f * Math.max(0, 1.0f - elapsed / StargateBlockEntity.CLOSING_TICKS);
        }
        if (alpha <= 0.01f) {
            return;
        }

        for (int ri = 0; ri < rings; ri++) {
            float r0 = radius * ri / rings;
            float r1 = radius * (ri + 1) / rings;
            for (int si = 0; si < segs; si++) {
                float a0 = (float) (2 * Math.PI * si / segs);
                float a1 = (float) (2 * Math.PI * (si + 1) / segs);
                horizonVertex(vc, p, r0, a0, radius, kawoosh, time, alpha);
                horizonVertex(vc, p, r1, a0, radius, kawoosh, time, alpha);
                horizonVertex(vc, p, r1, a1, radius, kawoosh, time, alpha);
                horizonVertex(vc, p, r0, a1, radius, kawoosh, time, alpha);
            }
        }
    }

    private static void horizonVertex(VertexConsumer vc, PoseStack.Pose p, float r, float a, float radius, float kawoosh, float time, float alpha) {
        float x = r * cos(a);
        float y = r * sin(a);
        float ripple = 0.05f * (float) Math.sin(r * 4.0f - time * 0.25f) + 0.03f * (float) Math.sin(a * 3.0f + time * 0.1f);
        float bulge = kawoosh * (float) Math.cos((r / radius) * Math.PI / 2);
        float z = ripple + bulge;
        float shimmer = 0.82f + 0.18f * (float) Math.sin(r * 3.0f - time * 0.2f);
        float u = 0.5f + x / (2 * radius) + 0.04f * (float) Math.sin(time * 0.03f + y);
        float v = 0.5f + y / (2 * radius) + 0.04f * (float) Math.cos(time * 0.025f + x);
        vc.addVertex(p, x, y, z)
                .setColor(0.55f * shimmer, 0.8f * shimmer, 1.0f * shimmer, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(p, 0, 0, 1);
    }

    // ---------------------------------------------------------------- helpers

    private static void quad(VertexConsumer vc, PoseStack.Pose p, int light, float r, float g, float b, float a,
                             float x0, float y0, float z0, float u0, float v0,
                             float x1, float y1, float z1, float u1, float v1,
                             float x2, float y2, float z2, float u2, float v2,
                             float x3, float y3, float z3, float u3, float v3,
                             float nx, float ny, float nz) {
        vertex(vc, p, x0, y0, z0, u0, v0, r, g, b, a, light, nx, ny, nz);
        vertex(vc, p, x1, y1, z1, u1, v1, r, g, b, a, light, nx, ny, nz);
        vertex(vc, p, x2, y2, z2, u2, v2, r, g, b, a, light, nx, ny, nz);
        vertex(vc, p, x3, y3, z3, u3, v3, r, g, b, a, light, nx, ny, nz);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, float u, float v,
                               float r, float g, float b, float a, int light, float nx, float ny, float nz) {
        vc.addVertex(p, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(p, nx, ny, nz);
    }

    private static float cos(float a) {
        return (float) Math.cos(a);
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }

    @Override
    public boolean shouldRenderOffScreen(StargateBlockEntity gate) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    /** NeoForge culling box: the ring is far bigger than the one controller block. */
    @Override
    public AABB getRenderBoundingBox(StargateBlockEntity gate) {
        return gate.getRenderBoundingBox();
    }
}
