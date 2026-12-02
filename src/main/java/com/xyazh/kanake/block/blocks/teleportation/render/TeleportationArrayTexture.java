package com.xyazh.kanake.block.blocks.teleportation.render;

import com.xyazh.kanake.Kanake;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

/**
 * Runtime-generated replacement for the old {@code textures/misc/tp.png}
 * teleportation circle. The old image is only used as a visual reference for
 * the ring/star/rune layout; no static texture is bound at runtime.
 */
@SideOnly(Side.CLIENT)
public final class TeleportationArrayTexture {
    private static final int SIZE = 1024;
    private static final double CENTER = SIZE * 0.5D;
    private static final double TWO_PI = Math.PI * 2.0D;
    /** All widths were authored at 512px; keep the same visual thickness at 1024px. */
    private static final float WIDTH_SCALE = SIZE / 512.0F;
    private static final ResourceLocation LOCATION =
            new ResourceLocation(Kanake.MODID, "textures/misc/tp_procedural");

    private static final Color LINE = new Color(92, 245, 245);
    private static final Color DIM = new Color(55, 225, 235);
    private static final Color RUNE = new Color(175, 255, 255);
    private static final Color BRIGHT = new Color(225, 255, 255);

    private static BufferedImage sharpImage;

    private TeleportationArrayTexture() {
    }

    public static ResourceLocation getLocation() {
        if (sharpImage == null) {
            sharpImage = createImage();
        }
        TextureManager manager = Minecraft.getMinecraft().getTextureManager();
        ITextureObject existing = manager.getTexture(LOCATION);
        if (existing == null) {
            DynamicTexture texture = new DynamicTexture(sharpImage);
            texture.updateDynamicTexture();
            manager.loadTexture(LOCATION, texture);
        }
        return LOCATION;
    }

    private static BufferedImage createImage() {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            drawArray(graphics);
        } finally {
            graphics.dispose();
        }
        makeAlphaBinary(image);
        fillTransparentRgb(image);
        return image;
    }

    /**
     * Remove the intermediate alpha values produced by rasterization. The
     * resulting cutout has no soft pixels for the FBO/bloom pass to composite
     * into a dark fringe; the glow is provided by MAGIC_FBO.
     */
    private static void makeAlphaBinary(BufferedImage image) {
        int[] pixels = image.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
        for (int i = 0; i < pixels.length; ++i) {
            int alpha = pixels[i] >>> 24;
            if (alpha == 0) {
                pixels[i] = 0;
            } else {
                pixels[i] = pixels[i] | 0xFF000000;
            }
        }
        image.setRGB(0, 0, SIZE, SIZE, pixels, 0, SIZE);
    }

    /**
     * Java2D leaves fully transparent pixels black. Texture filtering could
     * then mix that black into the edge, producing a dark fringe in game. Keep
     * those pixels transparent but give them the same cyan RGB as the strokes.
     */
    private static void fillTransparentRgb(BufferedImage image) {
        int fill = (LINE.getRed() << 16) | (LINE.getGreen() << 8) | LINE.getBlue();
        int[] pixels = image.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
        for (int i = 0; i < pixels.length; ++i) {
            if ((pixels[i] & 0xFF000000) == 0) {
                pixels[i] = fill;
            }
        }
        image.setRGB(0, 0, SIZE, SIZE, pixels, 0, SIZE);
    }

    private static void drawArray(Graphics2D g) {
        // Opaque outer rim and tick marks.
        drawRing(g, 0.462D, 3.2F, LINE);
        drawRing(g, 0.442D, 2.0F, DIM);
        drawTicks(g, 0.442D, 0.462D, 48, 1.6F, LINE);
        drawRuneBand(g, 0.407D, 40, 11.0D, RUNE);
        drawRing(g, 0.374D, 2.4F, LINE);
        drawRing(g, 0.358D, 1.6F, DIM);

        // The six-pointed core sigil.
        drawHexagram(g, 0.316D, 2.5F, LINE);
        drawHexagram(g, 0.258D, 1.8F, DIM);
        drawSpokes(g, 0.135D, 0.355D, 12, 1.5F, DIM);

        // Inner rune band and concentric rings.
        drawRing(g, 0.238D, 2.0F, DIM);
        drawRuneBand(g, 0.214D, 28, 8.0D, RUNE);
        drawRing(g, 0.188D, 2.2F, LINE);
        drawRing(g, 0.166D, 1.6F, DIM);

        // Cardinal sigils and the bright center.
        drawSigils(g, 0.286D, 0.023D);
        drawRing(g, 0.086D, 2.4F, LINE);
        drawRing(g, 0.064D, 1.6F, DIM);
        fillCircle(g, 0.021D, BRIGHT);
        drawCenterCross(g, 0.035D, 1.8F, LINE);

        // Segmented arcs add the layered, inscribed look of the old texture.
        drawArc(g, 0.428D, 8, 5.0F, 2.0F, DIM);
        drawArc(g, 0.226D, 6, 14.0F, 2.0F, LINE);
    }

    private static BasicStroke stroke(float width) {
        return new BasicStroke(width * WIDTH_SCALE, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND);
    }

    private static void drawRing(Graphics2D g, double radiusFraction, float width,
                                 Color color) {
        double r = radiusFraction * SIZE;
        g.setColor(color);
        g.setStroke(stroke(width));
        g.draw(new Ellipse2D.Double(CENTER - r, CENTER - r,
                r * 2.0D, r * 2.0D));
    }

    private static void drawTicks(Graphics2D g, double innerFraction,
                                  double outerFraction, int count, float width,
                                  Color color) {
        double inner = innerFraction * SIZE;
        double outer = outerFraction * SIZE;
        g.setColor(color);
        g.setStroke(stroke(width));
        for (int i = 0; i < count; ++i) {
            double angle = TWO_PI * i / count;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            g.draw(new Line2D.Double(CENTER + cos * inner,
                    CENTER + sin * inner,
                    CENTER + cos * outer,
                    CENTER + sin * outer));
        }
    }

    private static void drawSpokes(Graphics2D g, double innerFraction,
                                   double outerFraction, int count, float width,
                                   Color color) {
        double inner = innerFraction * SIZE;
        double outer = outerFraction * SIZE;
        g.setColor(color);
        g.setStroke(stroke(width));
        for (int i = 0; i < count; ++i) {
            double angle = TWO_PI * i / count;
            double next = angle + TWO_PI / (count * 2.0D);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            g.draw(new Line2D.Double(CENTER + cos * inner,
                    CENTER + sin * inner,
                    CENTER + cos * outer,
                    CENTER + sin * outer));
            // A shorter offset tooth between the main spokes.
            g.draw(new Line2D.Double(CENTER + Math.cos(next) * outer * 0.86D,
                    CENTER + Math.sin(next) * outer * 0.86D,
                    CENTER + Math.cos(next) * outer * 0.97D,
                    CENTER + Math.sin(next) * outer * 0.97D));
        }
    }

    private static void drawHexagram(Graphics2D g, double radiusFraction,
                                    float width, Color color) {
        double r = radiusFraction * SIZE;
        drawTriangle(g, r, -Math.PI * 0.5D, width, color);
        drawTriangle(g, r, -Math.PI * 0.5D + Math.PI / 3.0D, width, color);
    }

    private static void drawTriangle(Graphics2D g, double radius, double rotation,
                                     float width, Color color) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < 3; ++i) {
            double angle = rotation + TWO_PI * i / 3.0D;
            double x = CENTER + Math.cos(angle) * radius;
            double y = CENTER + Math.sin(angle) * radius;
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        g.setColor(color);
        g.setStroke(stroke(width));
        g.draw(path);
    }

    private static void drawArc(Graphics2D g, double radiusFraction, int segments,
                                double startDegrees, float width, Color color) {
        double r = radiusFraction * SIZE;
        g.setColor(color);
        g.setStroke(stroke(width));
        double step = 360.0D / segments;
        for (int i = 0; i < segments; ++i) {
            double start = startDegrees + i * step + step * 0.24D;
            double extent = step * 0.52D;
            g.draw(new Arc2D.Double(CENTER - r, CENTER - r,
                    r * 2.0D, r * 2.0D, start, extent, Arc2D.OPEN));
        }
    }

    private static void drawRuneBand(Graphics2D g, double radiusFraction, int count,
                                     double glyphSize, Color color) {
        double radius = radiusFraction * SIZE;
        for (int i = 0; i < count; ++i) {
            double angle = TWO_PI * i / count;
            Graphics2D sub = (Graphics2D) g.create();
            try {
                sub.translate(CENTER, CENTER);
                sub.rotate(angle + Math.PI * 0.5D);
                sub.translate(0.0D, -radius);
                drawRune(sub, i, glyphSize * WIDTH_SCALE, color);
            } finally {
                sub.dispose();
            }
        }
    }

    private static void drawRune(Graphics2D g, int variant, double size, Color color) {
        double h = size * 0.5D;
        double q = h * 0.5D;
        Path2D.Double path = new Path2D.Double();
        switch (Math.floorMod(variant, 8)) {
            case 0:
                path.moveTo(-q, -h);
                path.lineTo(q, -h);
                path.lineTo(q, h * 0.2D);
                path.lineTo(0.0D, h);
                path.lineTo(-q, h * 0.2D);
                path.closePath();
                path.moveTo(0.0D, -h);
                path.lineTo(0.0D, h * 0.15D);
                break;
            case 1:
                path.moveTo(0.0D, -h);
                path.lineTo(q, h * 0.55D);
                path.lineTo(-q, h * 0.55D);
                path.closePath();
                path.moveTo(-q * 0.55D, 0.0D);
                path.lineTo(q * 0.55D, 0.0D);
                break;
            case 2:
                path.moveTo(-q, -h);
                path.lineTo(q * 0.55D, -h);
                path.lineTo(-q * 0.55D, 0.0D);
                path.lineTo(q, 0.0D);
                path.lineTo(-q, h);
                break;
            case 3:
                path.moveTo(-q, -h);
                path.lineTo(q, -h);
                path.lineTo(q, h);
                path.lineTo(-q, h);
                path.closePath();
                path.moveTo(-q, -h * 0.1D);
                path.lineTo(q, h * 0.6D);
                break;
            case 4:
                path.moveTo(-q, -h);
                path.lineTo(0.0D, 0.0D);
                path.lineTo(q, -h);
                path.moveTo(0.0D, 0.0D);
                path.lineTo(0.0D, h);
                path.moveTo(-q, h * 0.25D);
                path.lineTo(q, h * 0.25D);
                break;
            case 5:
                path.moveTo(0.0D, -h);
                path.lineTo(0.0D, h);
                path.moveTo(-q, -h * 0.55D);
                path.lineTo(0.0D, -h * 0.1D);
                path.lineTo(q, -h * 0.55D);
                path.moveTo(-q, h * 0.55D);
                path.lineTo(0.0D, h * 0.1D);
                path.lineTo(q, h * 0.55D);
                break;
            case 6:
                path.moveTo(-q, -h);
                path.lineTo(q, 0.0D);
                path.lineTo(-q, h);
                path.moveTo(q, -h);
                path.lineTo(-q, 0.0D);
                path.lineTo(q, h);
                break;
            default:
                path.moveTo(-q, -h);
                path.lineTo(q, -h);
                path.lineTo(q, h);
                path.lineTo(-q, h);
                path.closePath();
                path.moveTo(0.0D, -h);
                path.lineTo(0.0D, h);
                break;
        }

        g.setColor(color);
        g.setStroke(stroke(2.0F));
        g.draw(path);
        if (variant % 8 == 7) {
            g.draw(new Ellipse2D.Double(-q * 0.45D, -h * 0.75D,
                    q * 0.9D, q * 0.9D));
        }
    }

    private static void drawSigils(Graphics2D g, double radiusFraction,
                                   double sizeFraction) {
        double radius = radiusFraction * SIZE;
        double size = sizeFraction * SIZE;
        for (int i = 0; i < 4; ++i) {
            double angle = Math.PI * 0.25D + Math.PI * 0.5D * i;
            drawSigil(g, CENTER + Math.cos(angle) * radius,
                    CENTER + Math.sin(angle) * radius, size,
                    i % 2 == 0 ? LINE : BRIGHT);
        }
    }

    private static void drawSigil(Graphics2D g, double x, double y, double size,
                                  Color color) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x, y - size);
        path.lineTo(x + size, y);
        path.lineTo(x, y + size);
        path.lineTo(x - size, y);
        path.closePath();

        g.setColor(color);
        g.setStroke(stroke(2.0F));
        g.draw(path);
        g.draw(new Line2D.Double(x - size * 0.55D, y,
                x + size * 0.55D, y));
        g.draw(new Line2D.Double(x, y - size * 0.55D,
                x, y + size * 0.55D));
    }

    private static void fillCircle(Graphics2D g, double radiusFraction, Color color) {
        double r = radiusFraction * SIZE;
        g.setColor(color);
        g.fill(new Ellipse2D.Double(CENTER - r, CENTER - r,
                r * 2.0D, r * 2.0D));
    }

    private static void drawCenterCross(Graphics2D g, double radiusFraction,
                                       float width, Color color) {
        double r = radiusFraction * SIZE;
        g.setColor(color);
        g.setStroke(stroke(width));
        g.draw(new Line2D.Double(CENTER - r, CENTER, CENTER + r, CENTER));
        g.draw(new Line2D.Double(CENTER, CENTER - r, CENTER, CENTER + r));
    }
}
