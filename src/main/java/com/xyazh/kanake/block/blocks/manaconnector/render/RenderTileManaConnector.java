package com.xyazh.kanake.block.blocks.manaconnector.render;

import com.xyazh.kanake.block.blocks.manaconnector.TileManaConnector;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Draws the faint translucent mana links leaving a transmitter. The moving
 * motes are separate {@code ManaFlowMoteParticle}s, so they go through the
 * existing offscreen magic layer and receive bloom.
 */
@SideOnly(Side.CLIENT)
public class RenderTileManaConnector extends TileEntitySpecialRenderer<TileManaConnector> {

    @Override
    public boolean isGlobalRenderer(@Nonnull TileManaConnector te) {
        return true;
    }

    @Override
    public void render(@Nonnull TileManaConnector te, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null || !te.isTransmitter()) {
            return;
        }
        List<BlockPos> connections = te.getConnections();
        if (connections.isEmpty()) {
            return;
        }

        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean fog = GL11.glIsEnabled(GL11.GL_FOG);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int alphaFunc = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        float alphaRef = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);

        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthMask(false);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        double time = te.getWorld().getTotalWorldTime() + partialTicks;
        float[] color = rgb(te.getConnectorTier().getColor());

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        try {

            for (BlockPos targetPos : connections) {
                TileEntity targetTile = te.getWorld().getTileEntity(targetPos);
                TileManaConnector other = targetTile instanceof TileManaConnector
                        ? (TileManaConnector) targetTile : null;
                boolean targetLoaded = te.getWorld().isBlockLoaded(targetPos);

                if (targetLoaded && other == null) {
                    continue;
                }
                if (other != null) {
                    if (!other.isReceiver()
                            || other.getConnectorTier() != te.getConnectorTier()
                            || !other.hasConnection(te.getPos())) {
                        continue;
                    }
                }

                double distance = te.getDistanceTo(targetPos);
                double efficiency = te.getTransferEfficiency(distance);
                if (efficiency <= 0.0D) {
                    continue;
                }

                double sx = te.getLinkX() - te.getPos().getX() + x;
                double sy = te.getLinkY() - te.getPos().getY() + y;
                double sz = te.getLinkZ() - te.getPos().getZ() + z;
                double ex;
                double ey;
                double ez;
                if (other != null) {
                    ex = other.getLinkX() - te.getPos().getX() + x;
                    ey = other.getLinkY() - te.getPos().getY() + y;
                    ez = other.getLinkZ() - te.getPos().getZ() + z;
                } else {
                    // The target chunk is not loaded. The connection still
                    // exists on the server, so draw towards its known block
                    // centre instead of making the line disappear.
                    ex = targetPos.getX() + 0.5D - te.getPos().getX() + x;
                    ey = targetPos.getY() + 0.5D - te.getPos().getY() + y;
                    ez = targetPos.getZ() + 0.5D - te.getPos().getZ() + z;
                }

                float lineAlpha = (float) (0.10D + 0.20D * efficiency);
                drawLine(buffer, sx, sy, sz, ex, ey, ez, 0.022D,
                        color[0], color[1], color[2], lineAlpha);

                // A short brighter packet travelling from transmitter to receiver.
                double progress = (time * 0.012D
                        + (targetPos.hashCode() & 0xFFFF) * 0.0001D) % 1.0D;
                double half = 0.035D;
                double t0 = Math.max(0.0D, progress - half);
                double t1 = Math.min(1.0D, progress + half);
                if (t1 > t0) {
                    double p0x = sx + (ex - sx) * t0;
                    double p0y = sy + (ey - sy) * t0;
                    double p0z = sz + (ez - sz) * t0;
                    double p1x = sx + (ex - sx) * t1;
                    double p1y = sy + (ey - sy) * t1;
                    double p1z = sz + (ez - sz) * t1;
                    drawLine(buffer, p0x, p0y, p0z, p1x, p1y, p1z, 0.045D,
                            Math.min(1.0F, color[0] + 0.30F),
                            Math.min(1.0F, color[1] + 0.30F),
                            Math.min(1.0F, color[2] + 0.30F),
                            (float) (0.22D + 0.20D * efficiency));
                }
            }
        } finally {
            tessellator.draw();
        }


        GlStateManager.depthMask(depthMask);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.alphaFunc(alphaFunc, alphaRef);
        if (alphaTest) {
            GlStateManager.enableAlpha();
        } else {
            GlStateManager.disableAlpha();
        }
        if (fog) {
            GlStateManager.enableFog();
        } else {
            GlStateManager.disableFog();
        }
        if (blend) {
            GlStateManager.enableBlend();
        } else {
            GlStateManager.disableBlend();
        }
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
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawLine(BufferBuilder buffer,
                                 double x0, double y0, double z0,
                                 double x1, double y1, double z1,
                                 double width, float r, float g, float b, float a) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-5D) {
            return;
        }
        dx /= length;
        dy /= length;
        dz /= length;

        double ux = 0.0D;
        double uy = 1.0D;
        double uz = 0.0D;
        if (Math.abs(dy) > 0.9D) {
            ux = 1.0D;
            uy = 0.0D;
            uz = 0.0D;
        }
        double px = dy * uz - dz * uy;
        double py = dz * ux - dx * uz;
        double pz = dx * uy - dy * ux;
        double pl = Math.sqrt(px * px + py * py + pz * pz);
        if (pl < 1.0E-5D) {
            return;
        }
        px = px / pl * width;
        py = py / pl * width;
        pz = pz / pl * width;

        double qx = dy * pz - dz * py;
        double qy = dz * px - dx * pz;
        double qz = dx * py - dy * px;
        double ql = Math.sqrt(qx * qx + qy * qy + qz * qz);
        if (ql < 1.0E-5D) {
            return;
        }
        qx = qx / ql * width;
        qy = qy / ql * width;
        qz = qz / ql * width;

        quad(buffer,
                x0 + px, y0 + py, z0 + pz,
                x1 + px, y1 + py, z1 + pz,
                x1 - px, y1 - py, z1 - pz,
                x0 - px, y0 - py, z0 - pz, r, g, b, a);
        quad(buffer,
                x0 + qx, y0 + qy, z0 + qz,
                x1 + qx, y1 + qy, z1 + qz,
                x1 - qx, y1 - qy, z1 - qz,
                x0 - qx, y0 - qy, z0 - qz, r, g, b, a);
    }

    private static void quad(BufferBuilder buffer,
                             double x0, double y0, double z0,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             double x3, double y3, double z3,
                             float r, float g, float b, float a) {
        vertex(buffer, x0, y0, z0, r, g, b, a);
        vertex(buffer, x1, y1, z1, r, g, b, a);
        vertex(buffer, x2, y2, z2, r, g, b, a);
        vertex(buffer, x3, y3, z3, r, g, b, a);
    }

    private static void vertex(BufferBuilder buffer, double x, double y, double z,
                               float r, float g, float b, float a) {
        buffer.pos(x, y, z).color(r, g, b, a).endVertex();
    }

    private static float[] rgb(int color) {
        return new float[]{
                ((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F
        };
    }
}

