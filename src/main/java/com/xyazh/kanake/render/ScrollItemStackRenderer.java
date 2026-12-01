package com.xyazh.kanake.render;

import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.item.ModItems;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Low-poly 3D concept icons for the super-tier scrolls.
 *
 * <p>Each icon is a small 3D diorama with a simple circular casting array and a
 * low-poly 3D spell effect. The array uses the same height as the spell's real
 * array: the cloud/ceiling spells (Sky Strike, Wrath of God, Silent Rain,
 * Wide-Area Lightning) place it overhead with the effect descending, while the
 * ground spells (Heaven Strike, Nuclear Strike, Black Hole, Star) place it on
 * the ground with the effect rising above it. The item model is tilted by its
 * GUI display transform so the array reads as an ellipse. Geometry is rebuilt
 * from a monotonic clock for cheap animation. There is no texture and no
 * framebuffer pass.</p>
 *
 * <p>Models are registered per item through Forge's
 * {@link Item#setTileEntityItemStackRenderer}; the global vanilla
 * {@link TileEntityItemStackRenderer#instance} is never replaced. The matching
 * item model JSONs use {@code "parent": "builtin/entity"} and a tilted GUI
 * transform.</p>
 */
@SideOnly(Side.CLIENT)
public class ScrollItemStackRenderer extends TileEntityItemStackRenderer {
    private static final double TWO_PI = Math.PI * 2.0D;
    private static final double CX = 0.5D;
    private static final double CZ = 0.5D;
    private static final long ANIMATION_EPOCH = System.nanoTime();

    private static final int WHITE = 0xFFFFFF;

    /** Height of a ground casting array. */
    private static final double BASE_Y = 0.20D;
    /** Height of an overhead casting array (cloud-layer spells). */
    private static final double TOP_Y = 0.72D;
    private static final double BASE_RADIUS = 0.33D;

    /** Directional light used by the low-poly shading. */
    private static final double LIGHT_X = -0.38D;
    private static final double LIGHT_Y = 0.80D;
    private static final double LIGHT_Z = 0.46D;

    private final SuperTierScrollConcept concept;
    private BufferBuilder buffer;
    private double animationTime;
    private double spin;
    private float pulse;

    public ScrollItemStackRenderer(SuperTierScrollConcept concept) {
        this.concept = concept;
    }

    /**
     * Binds a renderer to every scroll that is explicitly documented as a
     * super-tier spell. The remaining scrolls use their own item textures.
     */
    public static void registerAll() {
        bind(ModItems.SCROLL_SKY_STRIKE, SuperTierScrollConcept.SKY_STRIKE);
        bind(ModItems.SCROLL_HEAVEN_STRIKE, SuperTierScrollConcept.HEAVEN_STRIKE);
        bind(ModItems.SCROLL_GOD_WRATH, SuperTierScrollConcept.GOD_WRATH);
        bind(ModItems.SCROLL_SILENT_RAIN, SuperTierScrollConcept.SILENT_RAIN);
        bind(ModItems.SCROLL_NUCLEAR_STRIKE, SuperTierScrollConcept.NUCLEAR_STRIKE);
        bind(ModItems.SCROLL_BLACK_HOLE, SuperTierScrollConcept.BLACK_HOLE);
        bind(ModItems.SCROLL_STAR, SuperTierScrollConcept.STAR);
        bind(ModItems.SCROLL_WIDE_LIGHTNING, SuperTierScrollConcept.WIDE_LIGHTNING);
    }

    private static void bind(Item item, SuperTierScrollConcept concept) {
        if (item != null) {
            item.setTileEntityItemStackRenderer(new ScrollItemStackRenderer(concept));
        }
    }

    @Override
    public void renderByItem(ItemStack itemStackIn) {
        this.renderScroll(itemStackIn == null ? ItemStack.EMPTY : itemStackIn);
    }

    @Override
    public void renderByItem(ItemStack itemStackIn, float partialTicks) {
        this.renderScroll(itemStackIn == null ? ItemStack.EMPTY : itemStackIn);
    }

    private void renderScroll(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        this.updateAnimation();

        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);

        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        Tessellator tessellator = Tessellator.getInstance();
        this.buffer = tessellator.getBuffer();

        try {
            this.buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            try {
                this.renderGeometry();
            } finally {
                tessellator.draw();
            }
        } finally {
            this.buffer = null;
            if (lighting) {
                GlStateManager.enableLighting();
            } else {
                GlStateManager.disableLighting();
            }
            if (texture) {
                GlStateManager.enableTexture2D();
            } else {
                GlStateManager.disableTexture2D();
            }
            if (cull) {
                GlStateManager.enableCull();
            } else {
                GlStateManager.disableCull();
            }
        }
    }

    private void updateAnimation() {
        float speed = ConfigLoader.scrollIconAnimationSpeed;
        if (speed < 0.0F) {
            speed = 0.0F;
        }
        if (ConfigLoader.scrollIconAnimated) {
            this.animationTime = (System.nanoTime() - ANIMATION_EPOCH) * 1.0E-9D * speed
                    + this.concept.ordinal() * 1.37D;
        } else {
            this.animationTime = 1.6D * speed + this.concept.ordinal() * 1.37D;
        }
        this.spin = this.animationTime * 0.55D;
        this.pulse = 1.0F + 0.022F * (float) Math.sin(this.animationTime * 2.1D);
    }

    private int accent() {
        return this.concept.accent;
    }

    private int deep() {
        return mix(this.concept.accent, this.concept.dark, 0.58F);
    }

    private int bright() {
        return mix(this.concept.accent, WHITE, 0.62F);
    }


    /**
     * Spells whose in-game array is created in the sky use an overhead array;
     * the others use a ground array. The spell effect is drawn on the opposite
     * side of the array.
     */
    private void renderGeometry() {
        boolean overhead = this.concept == SuperTierScrollConcept.SKY_STRIKE
                || this.concept == SuperTierScrollConcept.GOD_WRATH
                || this.concept == SuperTierScrollConcept.SILENT_RAIN
                || this.concept == SuperTierScrollConcept.WIDE_LIGHTNING;
        this.renderBaseArray(overhead ? TOP_Y : BASE_Y);
        this.renderSpell();
    }

    private void renderBaseArray(double y) {
        int accent = this.accent();
        int deep = this.deep();
        int bright = this.bright();
        double radius = BASE_RADIUS * (0.985D + 0.015D * Math.sin(this.animationTime * 1.7D));

        // Dark platform.
        this.discXZ(CX, y, CZ, radius, 24, this.concept.dark, 1.0F);

        // Two simple rings.
        this.ringXZ(CX, y + 0.003D, CZ, radius - 0.030D, radius, 24, deep, 1.0F);
        this.ringXZ(CX, y + 0.004D, CZ, radius - 0.012D, radius - 0.004D, 24,
                accent, 1.0F);
        this.ringXZ(CX, y + 0.005D, CZ, 0.155D, 0.168D, 16, bright, 0.95F);

        // A few rotating spokes and runes.
        for (int i = 0; i < 8; ++i) {
            double angle = this.spin + Math.PI * 0.25D * i;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            this.lineXZ(CX, CZ, y + 0.006D,
                    cos * 0.055D, sin * 0.055D,
                    cos * (radius - 0.040D), sin * (radius - 0.040D),
                    0.010D, i % 2 == 0 ? accent : deep, 0.95F);
        }
        for (int i = 0; i < 8; ++i) {
            double angle = -this.spin * 1.2D + Math.PI * 0.25D * i + Math.PI * 0.125D;
            this.runeXZ(CX + Math.cos(angle) * (radius - 0.070D), y + 0.007D,
                    CZ + Math.sin(angle) * (radius - 0.070D), angle,
                    0.014D, 0.007D, bright, 0.95F);
        }
    }

    private void renderSpell() {
        switch (this.concept) {
            case SKY_STRIKE:
                this.renderSkyStrike();
                break;
            case HEAVEN_STRIKE:
                this.renderHeavenStrike();
                break;
            case GOD_WRATH:
                this.renderGodWrath();
                break;
            case SILENT_RAIN:
                this.renderSilentRain();
                break;
            case NUCLEAR_STRIKE:
                this.renderNuclearStrike();
                break;
            case BLACK_HOLE:
                this.renderBlackHole();
                break;
            case STAR:
                this.renderStar();
                break;
            case WIDE_LIGHTNING:
                this.renderWideLightning();
                break;
            default:
                break;
        }
    }


    private void renderBlackHole() {
        int accent = this.accent();
        double bob = 0.012D * Math.sin(this.animationTime * 1.4D);
        double cy = 0.57D + bob;
        double pulse = 1.0D + 0.025D * Math.sin(this.animationTime * 2.0D);
        double inner = 0.205D * pulse;
        double outer = 0.245D * pulse;

        // Far half of the accretion ring.
        this.ringXZArc(CX, cy, CZ, inner, outer, 20, Math.PI, TWO_PI,
                0x5A2AA8, 0.70F);

        // Black sphere.
        this.sphere(CX, cy, CZ, 0.16D, 4, 8, 0x05030A, 0x24163A, 0.65F, 1.0F);

        // Near half of the ring.
        this.ringXZArc(CX, cy, CZ, inner, outer, 20, 0.0D, Math.PI, accent, 1.0F);

        // A bright arc travelling on the near half.
        double arcStart = Math.PI * (0.15D + 0.70D
                * (0.5D + 0.5D * Math.sin(this.animationTime * 0.7D)));
        double arcEnd = Math.min(Math.PI, arcStart + 0.65D);
        this.ringXZArc(CX, cy + 0.002D, CZ, inner + 0.004D, outer - 0.004D,
                8, arcStart, arcEnd, WHITE, 1.0F);
    }

    private void renderStar() {
        int accent = this.accent();
        double bob = 0.012D * Math.sin(this.animationTime * 1.1D);
        double cy = 0.57D + bob;
        double pulse = 1.0D + 0.035D * Math.sin(this.animationTime * 2.3D);
        double heat = 0.5D + 0.35D * Math.sin(this.animationTime * 0.8D);
        int base = mix(0xFF7A00, 0xFFB020, (float) heat);
        int hot = mix(0xFFFF80, WHITE, (float) heat);
        double radius = 0.16D * pulse;

        // Six short 3D corona spikes.
        double rayAngle = this.spin * 0.4D;
        for (int i = 0; i < 6; ++i) {
            double angle = rayAngle + TWO_PI * i / 6.0D;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            double dy = (i % 2 == 0) ? 0.10D : -0.08D;
            this.crossLine3D(CX + dx * radius * 0.85D, cy + dy * radius,
                    CZ + dz * radius * 0.85D,
                    CX + dx * radius * 1.35D, cy + dy * radius * 1.35D,
                    CZ + dz * radius * 1.35D,
                    0.020D, mix(accent, WHITE, 0.35F), 1.0F);
        }

        // Faceted bright star sphere.
        this.sphere(CX, cy, CZ, radius, 4, 8, base, hot, 0.75F, 1.05F);
    }

    private void renderNuclearStrike() {
        int deep = this.deep();
        double pulse = 1.0D + 0.03D * Math.sin(this.animationTime * 2.5D);
        double cy = 0.62D + 0.010D * Math.sin(this.animationTime * 1.7D);
        int base = 0xFF5A0A;
        int hot = 0xFFC040;

        // Stem from the array to the fireball.
        this.prismY(CX, CZ, BASE_Y + 0.005D, 0.52D, 0.075D, 0.045D, 8,
                mix(base, deep, 0.35F), hot, 0.55F, 0.85F, false);

        // Fireball.
        this.sphere(CX, cy, CZ, 0.14D * pulse, 4, 8, base, hot, 0.70F, 1.05F);

        // Expanding shock waves on the array.
        for (int i = 0; i < 2; ++i) {
            double progress = (this.animationTime * 0.5D + i * 0.5D) % 1.0D;
            double radius = 0.085D + 0.245D * progress;
            int color = mix(hot, deep, (float) progress);
            this.ringXZ(CX, BASE_Y + 0.010D + i * 0.001D, CZ,
                    radius, radius + 0.006D, 20, color, 0.90F);
        }
    }


    private void renderSkyStrike() {
        int accent = this.accent();
        double flicker = 1.0D + 0.08D * Math.sin(this.animationTime * 8.0D);
        double radius = 0.055D * flicker;

        // Vertical beam descending from the overhead array.
        this.prismY(CX, CZ, 0.18D, 0.50D, radius, radius * 0.90D, 8,
                accent, WHITE, 0.65F, 1.10F, true);

        // A small glow at the bottom of the beam.
        this.sphere(CX, 0.20D, CZ, 0.040D, 3, 6, accent, WHITE, 0.80F, 1.05F);
    }

    private void renderHeavenStrike() {
        int accent = this.accent();
        int deep = this.deep();
        int pale = this.bright();
        double bob = 0.010D * Math.sin(this.animationTime * 1.6D);

        // Thin lance shaft.
        this.prismY(CX, CZ, 0.78D + bob, 0.42D + bob, 0.012D, 0.012D, 4,
                deep, accent, 0.70F, 1.0F, false);

        // Downward blade.
        this.pyramidY(CX, CZ, 0.42D + bob, 0.22D + bob, 0.055D, 4,
                accent, pale, 0.75F, 1.05F);

        // Impact glow at the bottom.
        this.sphere(CX, 0.24D, CZ, 0.050D, 3, 6, accent, WHITE, 0.80F, 1.0F);
    }


    private void renderWideLightning() {
        int accent = this.accent();
        double[][] points = {
                {CX + 0.030D, 0.500D, CZ},
                {CX - 0.030D, 0.410D, CZ + 0.020D},
                {CX + 0.040D, 0.320D, CZ - 0.020D},
                {CX - 0.040D, 0.240D, CZ + 0.010D},
                {CX + 0.010D, 0.180D, CZ}
        };
        for (int i = 0; i < points.length; ++i) {
            points[i][0] += 0.020D * Math.sin(this.animationTime * 6.0D + i * 1.3D);
            points[i][2] += 0.012D * Math.sin(this.animationTime * 4.0D + i * 2.1D);
        }
        for (int i = 0; i < points.length - 1; ++i) {
            this.crossLine3D(points[i][0], points[i][1], points[i][2],
                    points[i + 1][0], points[i + 1][1], points[i + 1][2],
                    0.035D, accent, 1.0F);
        }

        // Impact sphere at the bottom of the bolt.
        double ex = points[points.length - 1][0];
        double ey = points[points.length - 1][1];
        double ez = points[points.length - 1][2];
        this.sphere(ex, ey, ez, 0.050D, 3, 6, accent, WHITE, 0.80F, 1.05F);
    }

    private void renderSilentRain() {
        int accent = this.accent();
        int deep = mix(accent, 0x0A2230, 0.50F);
        int pale = this.bright();

        // Eight falling 3D drops below the overhead array.
        for (int i = 0; i < 8; ++i) {
            double phase = (this.animationTime * 0.35D + i / 8.0D) % 1.0D;
            double angle = Math.PI * 2.0D * i / 8.0D;
            double radius = 0.050D + 0.040D * (i % 2);
            double x = CX + Math.cos(angle) * radius;
            double z = CZ + Math.sin(angle) * radius;
            double y = 0.480D - phase * 0.300D;
            this.octahedron(x, y, z, 0.030D, 0.030D, 0.070D, 0.036D,
                    deep, pale, 0.75F, 1.05F);
        }
    }

    private void renderGodWrath() {
        int accent = this.accent();
        int deep = this.deep();
        int pale = this.bright();
        double bob = 0.012D * Math.sin(this.animationTime * 1.3D);

        // Sword descending from the overhead array.
        this.prismY(CX, CZ, 0.48D + bob, 0.26D + bob, 0.035D, 0.055D, 4,
                accent, pale, 0.75F, 1.05F, false);
        this.pyramidY(CX, CZ, 0.26D + bob, 0.14D + bob, 0.055D, 4,
                accent, pale, 0.75F, 1.05F);

        // Crossguard.
        this.box(CX, 0.31D + bob, CZ, 0.140D, 0.016D, 0.025D,
                deep, accent, 0.70F, 1.0F);

        // Pommel.
        this.octahedron(CX, 0.50D + bob, CZ, 0.030D, 0.030D, 0.040D, 0.030D,
                accent, pale, 0.80F, 1.05F);
    }


    // ------------------------------------------------------------------
    // Geometry primitives. Everything is emitted as GL_QUADS; triangles use
    // a duplicated vertex so the whole icon stays in one draw call.
    // ------------------------------------------------------------------

    private void vertex(double x, double y, double z, int rgb, float shade) {
        this.buffer.pos(x, y, z)
                .color(channel(rgb >> 16, shade), channel(rgb >> 8, shade),
                        channel(rgb, shade), 255)
                .endVertex();
    }

    private static int channel(int value, float shade) {
        int result = (int) ((value & 0xFF) * shade + 0.5F);
        return Math.max(0, Math.min(255, result));
    }

    private static int mix(int from, int to, float amount) {
        int fr = (from >> 16) & 0xFF;
        int fg = (from >> 8) & 0xFF;
        int fb = from & 0xFF;
        int tr = (to >> 16) & 0xFF;
        int tg = (to >> 8) & 0xFF;
        int tb = to & 0xFF;
        int r = Math.round(fr + (tr - fr) * amount);
        int g = Math.round(fg + (tg - fg) * amount);
        int b = Math.round(fb + (tb - fb) * amount);
        return (r << 16) | (g << 8) | b;
    }

    private void quad3D(double x0, double y0, double z0,
                        double x1, double y1, double z1,
                        double x2, double y2, double z2,
                        double x3, double y3, double z3,
                        int rgb, float shade) {
        this.vertex(x0, y0, z0, rgb, shade);
        this.vertex(x1, y1, z1, rgb, shade);
        this.vertex(x2, y2, z2, rgb, shade);
        this.vertex(x3, y3, z3, rgb, shade);
    }

    private void triangle3D(double x0, double y0, double z0,
                            double x1, double y1, double z1,
                            double x2, double y2, double z2,
                            int rgb, float shade) {
        this.vertex(x0, y0, z0, rgb, shade);
        this.vertex(x0, y0, z0, rgb, shade);
        this.vertex(x1, y1, z1, rgb, shade);
        this.vertex(x2, y2, z2, rgb, shade);
    }

    // ------------------------------------------------------------------
    // Horizontal casting array (XZ plane).
    // ------------------------------------------------------------------

    private void discXZ(double cx, double y, double cz, double radius,
                        int segments, int rgb, float shade) {
        for (int i = 0; i < segments; ++i) {
            double a0 = TWO_PI * i / segments;
            double a1 = TWO_PI * (i + 1) / segments;
            this.triangle3D(cx, y, cz,
                    cx + Math.cos(a0) * radius, y, cz + Math.sin(a0) * radius,
                    cx + Math.cos(a1) * radius, y, cz + Math.sin(a1) * radius,
                    rgb, shade);
        }
    }

    private void ringXZ(double cx, double y, double cz,
                        double inner, double outer, int segments,
                        int rgb, float shade) {
        for (int i = 0; i < segments; ++i) {
            double a0 = TWO_PI * i / segments;
            double a1 = TWO_PI * (i + 1) / segments;
            double c0 = Math.cos(a0);
            double s0 = Math.sin(a0);
            double c1 = Math.cos(a1);
            double s1 = Math.sin(a1);
            this.quad3D(cx + c0 * outer, y, cz + s0 * outer,
                    cx + c1 * outer, y, cz + s1 * outer,
                    cx + c1 * inner, y, cz + s1 * inner,
                    cx + c0 * inner, y, cz + s0 * inner,
                    rgb, shade);
        }
    }

    private void ringXZArc(double cx, double y, double cz,
                           double inner, double outer, int segments,
                           double start, double end, int rgb, float shade) {
        for (int i = 0; i < segments; ++i) {
            double a0 = start + (end - start) * i / segments;
            double a1 = start + (end - start) * (i + 1) / segments;
            double c0 = Math.cos(a0);
            double s0 = Math.sin(a0);
            double c1 = Math.cos(a1);
            double s1 = Math.sin(a1);
            this.quad3D(cx + c0 * outer, y, cz + s0 * outer,
                    cx + c1 * outer, y, cz + s1 * outer,
                    cx + c1 * inner, y, cz + s1 * inner,
                    cx + c0 * inner, y, cz + s0 * inner,
                    rgb, shade);
        }
    }

    private void lineXZ(double cx, double cz, double y,
                        double x0, double z0, double x1, double z1,
                        double width, int rgb, float shade) {
        double ax = cx + x0;
        double az = cz + z0;
        double bx = cx + x1;
        double bz = cz + z1;
        double dx = bx - ax;
        double dz = bz - az;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-6D) {
            return;
        }
        double px = -dz / length * width * 0.5D;
        double pz = dx / length * width * 0.5D;
        this.quad3D(ax + px, y, az + pz, bx + px, y, bz + pz,
                bx - px, y, bz - pz, ax - px, y, az - pz, rgb, shade);
    }

    private void runeXZ(double cx, double y, double cz, double angle,
                        double length, double width, int rgb, float shade) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        this.quad3D(cx + cos * length, y, cz + sin * length,
                cx - sin * width, y, cz + cos * width,
                cx - cos * length, y, cz - sin * length,
                cx + sin * width, y, cz - cos * width, rgb, shade);
    }


    // ------------------------------------------------------------------
    // Low-poly 3D primitives.
    // ------------------------------------------------------------------

    private void sphere(double cx, double cy, double cz, double radius,
                        int stacks, int slices, int baseColor, int highlightColor,
                        float minShade, float maxShade) {
        for (int stack = 0; stack < stacks; ++stack) {
            double phi0 = Math.PI * stack / stacks;
            double phi1 = Math.PI * (stack + 1) / stacks;
            double y0 = cy + Math.cos(phi0) * radius;
            double y1 = cy + Math.cos(phi1) * radius;
            double r0 = Math.sin(phi0) * radius;
            double r1 = Math.sin(phi1) * radius;
            for (int slice = 0; slice < slices; ++slice) {
                double t0 = TWO_PI * slice / slices;
                double t1 = TWO_PI * (slice + 1) / slices;
                double p00x = cx + Math.cos(t0) * r0;
                double p00z = cz + Math.sin(t0) * r0;
                double p01x = cx + Math.cos(t1) * r0;
                double p01z = cz + Math.sin(t1) * r0;
                double p11x = cx + Math.cos(t1) * r1;
                double p11z = cz + Math.sin(t1) * r1;
                double p10x = cx + Math.cos(t0) * r1;
                double p10z = cz + Math.sin(t0) * r1;
                double nx = (p00x + p01x + p11x + p10x) * 0.25D - cx;
                double ny = (y0 + y0 + y1 + y1) * 0.25D - cy;
                double nz = (p00z + p01z + p11z + p10z) * 0.25D - cz;
                double light = lightAmount(nx, ny, nz);
                int color = mix(baseColor, highlightColor,
                        (float) (0.10D + 0.90D * light));
                float shade = (float) (minShade + (maxShade - minShade) * light);
                this.quad3D(p00x, y0, p00z, p01x, y0, p01z,
                        p11x, y1, p11z, p10x, y1, p10z, color, shade);
            }
        }
    }

    private void prismY(double cx, double cz, double y0, double y1,
                        double r0, double r1, int sides,
                        int baseColor, int highlightColor,
                        float minShade, float maxShade, boolean caps) {
        for (int i = 0; i < sides; ++i) {
            double a0 = TWO_PI * i / sides;
            double a1 = TWO_PI * (i + 1) / sides;
            double c0 = Math.cos(a0);
            double s0 = Math.sin(a0);
            double c1 = Math.cos(a1);
            double s1 = Math.sin(a1);
            double mid = (a0 + a1) * 0.5D;
            double light = lightAmount(Math.cos(mid), 0.0D, Math.sin(mid));
            int color = mix(baseColor, highlightColor,
                    (float) (0.10D + 0.90D * light));
            float shade = (float) (minShade + (maxShade - minShade) * light);
            this.quad3D(cx + c0 * r0, y0, cz + s0 * r0,
                    cx + c1 * r0, y0, cz + s1 * r0,
                    cx + c1 * r1, y1, cz + s1 * r1,
                    cx + c0 * r1, y1, cz + s0 * r1, color, shade);
        }
        if (caps) {
            double topLight = lightAmount(0.0D, 1.0D, 0.0D);
            int topColor = mix(baseColor, highlightColor,
                    (float) (0.10D + 0.90D * topLight));
            float topShade = (float) (minShade + (maxShade - minShade) * topLight);
            double bottomLight = lightAmount(0.0D, -1.0D, 0.0D);
            int bottomColor = mix(baseColor, highlightColor,
                    (float) (0.10D + 0.90D * bottomLight));
            float bottomShade = (float) (minShade + (maxShade - minShade) * bottomLight);
            this.discXZ(cx, y1, cz, r1, sides, topColor, topShade);
            this.discXZ(cx, y0, cz, r0, sides, bottomColor, bottomShade);
        }
    }

    private void pyramidY(double cx, double cz, double yBase, double yTip,
                          double radius, int sides,
                          int baseColor, int highlightColor,
                          float minShade, float maxShade) {
        for (int i = 0; i < sides; ++i) {
            double a0 = TWO_PI * i / sides;
            double a1 = TWO_PI * (i + 1) / sides;
            double x0 = cx + Math.cos(a0) * radius;
            double z0 = cz + Math.sin(a0) * radius;
            double x1 = cx + Math.cos(a1) * radius;
            double z1 = cz + Math.sin(a1) * radius;
            double nx = (x0 + x1 + cx) / 3.0D - cx;
            double ny = (yBase + yBase + yTip) / 3.0D - (yBase + yTip) * 0.5D;
            double nz = (z0 + z1 + cz) / 3.0D - cz;
            double light = lightAmount(nx, ny, nz);
            int color = mix(baseColor, highlightColor,
                    (float) (0.10D + 0.90D * light));
            float shade = (float) (minShade + (maxShade - minShade) * light);
            this.triangle3D(x0, yBase, z0, x1, yBase, z1,
                    cx, yTip, cz, color, shade);
        }
    }


    private void box(double cx, double cy, double cz,
                     double halfX, double halfY, double halfZ,
                     int baseColor, int highlightColor,
                     float minShade, float maxShade) {
        this.litQuad(cx - halfX, cy - halfY, cz + halfZ,
                cx + halfX, cy - halfY, cz + halfZ,
                cx + halfX, cy + halfY, cz + halfZ,
                cx - halfX, cy + halfY, cz + halfZ,
                0.0D, 0.0D, 1.0D, baseColor, highlightColor, minShade, maxShade);
        this.litQuad(cx + halfX, cy - halfY, cz - halfZ,
                cx - halfX, cy - halfY, cz - halfZ,
                cx - halfX, cy + halfY, cz - halfZ,
                cx + halfX, cy + halfY, cz - halfZ,
                0.0D, 0.0D, -1.0D, baseColor, highlightColor, minShade, maxShade);
        this.litQuad(cx + halfX, cy - halfY, cz + halfZ,
                cx + halfX, cy - halfY, cz - halfZ,
                cx + halfX, cy + halfY, cz - halfZ,
                cx + halfX, cy + halfY, cz + halfZ,
                1.0D, 0.0D, 0.0D, baseColor, highlightColor, minShade, maxShade);
        this.litQuad(cx - halfX, cy - halfY, cz - halfZ,
                cx - halfX, cy - halfY, cz + halfZ,
                cx - halfX, cy + halfY, cz + halfZ,
                cx - halfX, cy + halfY, cz - halfZ,
                -1.0D, 0.0D, 0.0D, baseColor, highlightColor, minShade, maxShade);
        this.litQuad(cx - halfX, cy + halfY, cz + halfZ,
                cx + halfX, cy + halfY, cz + halfZ,
                cx + halfX, cy + halfY, cz - halfZ,
                cx - halfX, cy + halfY, cz - halfZ,
                0.0D, 1.0D, 0.0D, baseColor, highlightColor, minShade, maxShade);
        this.litQuad(cx - halfX, cy - halfY, cz - halfZ,
                cx + halfX, cy - halfY, cz - halfZ,
                cx + halfX, cy - halfY, cz + halfZ,
                cx - halfX, cy - halfY, cz + halfZ,
                0.0D, -1.0D, 0.0D, baseColor, highlightColor, minShade, maxShade);
    }

    private void octahedron(double cx, double cy, double cz,
                            double rx, double rz, double top, double bottom,
                            int baseColor, int highlightColor,
                            float minShade, float maxShade) {
        double[] px = {cx + rx, cx, cx - rx, cx};
        double[] pz = {cz, cz + rz, cz, cz - rz};
        for (int i = 0; i < 4; ++i) {
            int j = (i + 1) & 3;
            this.litTriangleCentered(cx, cy + top, cz,
                    px[i], cy, pz[i], px[j], cy, pz[j], cx, cy, cz,
                    baseColor, highlightColor, minShade, maxShade);
            this.litTriangleCentered(cx, cy - bottom, cz,
                    px[j], cy, pz[j], px[i], cy, pz[i], cx, cy, cz,
                    baseColor, highlightColor, minShade, maxShade);
        }
    }

    private void crossLine3D(double x0, double y0, double z0,
                             double x1, double y1, double z1,
                             double width, int rgb, float shade) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-6D) {
            return;
        }
        double rx;
        double ry;
        double rz;
        if (Math.abs(dy) > length * 0.9D) {
            rx = 1.0D;
            ry = 0.0D;
            rz = 0.0D;
        } else {
            rx = 0.0D;
            ry = 1.0D;
            rz = 0.0D;
        }
        double p1x = dy * rz - dz * ry;
        double p1y = dz * rx - dx * rz;
        double p1z = dx * ry - dy * rx;
        double p1Length = Math.sqrt(p1x * p1x + p1y * p1y + p1z * p1z);
        if (p1Length < 1.0E-6D) {
            return;
        }
        p1x /= p1Length;
        p1y /= p1Length;
        p1z /= p1Length;
        double p2x = dy * p1z - dz * p1y;
        double p2y = dz * p1x - dx * p1z;
        double p2z = dx * p1y - dy * p1x;
        double p2Length = Math.sqrt(p2x * p2x + p2y * p2y + p2z * p2z);
        p2x /= p2Length;
        p2y /= p2Length;
        p2z /= p2Length;

        double half = width * 0.5D;
        this.quad3D(x0 + p1x * half, y0 + p1y * half, z0 + p1z * half,
                x1 + p1x * half, y1 + p1y * half, z1 + p1z * half,
                x1 - p1x * half, y1 - p1y * half, z1 - p1z * half,
                x0 - p1x * half, y0 - p1y * half, z0 - p1z * half,
                rgb, shade);
        this.quad3D(x0 + p2x * half, y0 + p2y * half, z0 + p2z * half,
                x1 + p2x * half, y1 + p2y * half, z1 + p2z * half,
                x1 - p2x * half, y1 - p2y * half, z1 - p2z * half,
                x0 - p2x * half, y0 - p2y * half, z0 - p2z * half,
                rgb, shade);
    }


    private void litQuad(double x0, double y0, double z0,
                         double x1, double y1, double z1,
                         double x2, double y2, double z2,
                         double x3, double y3, double z3,
                         double nx, double ny, double nz,
                         int baseColor, int highlightColor,
                         float minShade, float maxShade) {
        double light = lightAmount(nx, ny, nz);
        int color = mix(baseColor, highlightColor,
                (float) (0.10D + 0.90D * light));
        float shade = (float) (minShade + (maxShade - minShade) * light);
        this.quad3D(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3,
                color, shade);
    }

    private void litTriangleCentered(double x0, double y0, double z0,
                                     double x1, double y1, double z1,
                                     double x2, double y2, double z2,
                                     double rx, double ry, double rz,
                                     int baseColor, int highlightColor,
                                     float minShade, float maxShade) {
        double ux = x1 - x0;
        double uy = y1 - y0;
        double uz = z1 - z0;
        double vx = x2 - x0;
        double vy = y2 - y0;
        double vz = z2 - z0;
        double nx = uy * vz - uz * vy;
        double ny = uz * vx - ux * vz;
        double nz = ux * vy - uy * vx;
        double fx = (x0 + x1 + x2) / 3.0D - rx;
        double fy = (y0 + y1 + y2) / 3.0D - ry;
        double fz = (z0 + z1 + z2) / 3.0D - rz;
        if (nx * fx + ny * fy + nz * fz < 0.0D) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
        }
        double light = lightAmount(nx, ny, nz);
        int color = mix(baseColor, highlightColor,
                (float) (0.10D + 0.90D * light));
        float shade = (float) (minShade + (maxShade - minShade) * light);
        this.triangle3D(x0, y0, z0, x1, y1, z1, x2, y2, z2, color, shade);
    }

    private static double lightAmount(double nx, double ny, double nz) {
        double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1.0E-9D) {
            return 0.0D;
        }
        double dot = (nx * LIGHT_X + ny * LIGHT_Y + nz * LIGHT_Z) / length;
        return Math.max(0.0D, Math.min(1.0D, dot));
    }
}

