package com.xyazh.kanake.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import com.xyazh.kanake.render.Framebuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class FramebufferExample {
    public static final Minecraft MC = Minecraft.getMinecraft();
    private final boolean useDepth;
    public int width;
    public int height;
    public int realWidth;
    public int realHeight;
    public float scale = 1;
    protected int lastBindFBO = 0;
    private Framebuffer framebuffer;

    public FramebufferExample(boolean useDepthIn) {
        width = MC.displayWidth;
        height = MC.displayHeight;
        realWidth = MC.displayWidth;
        realHeight = MC.displayHeight;
        useDepth = useDepthIn;
        framebuffer = new Framebuffer(realWidth, realHeight, useDepthIn);
    }

    public FramebufferExample(boolean useDepthIn, float scale) {
        width = MC.displayWidth;
        height = MC.displayHeight;
        realWidth = (int) (MC.displayWidth * scale);
        realHeight = (int) (MC.displayHeight * scale);
        useDepth = useDepthIn;
        this.scale = scale;
        framebuffer = new Framebuffer(realWidth, realHeight, useDepthIn);
    }

    public FramebufferExample(boolean useDepthIn, float scale,int param) {
        width = MC.displayWidth;
        height = MC.displayHeight;
        realWidth = (int) (MC.displayWidth * scale);
        realHeight = (int) (MC.displayHeight * scale);
        useDepth = useDepthIn;
        this.scale = scale;
        framebuffer = new Framebuffer(realWidth, realHeight, useDepthIn,param);
    }

    public boolean shouldRecreate() {
        return MC.displayWidth != this.width || MC.displayHeight != this.height;
    }

    @Override
    protected void finalize() throws Throwable {
        try {
            framebuffer.deleteFramebuffer();
        } finally {
            super.finalize();
        }
    }

    public boolean tryReCreate() {
        if (!shouldRecreate()) {
            return false;
        }
        width = MC.displayWidth;
        height = MC.displayHeight;
        realWidth = (int) (MC.displayWidth * scale);
        realHeight = (int) (MC.displayHeight * scale);
        framebuffer.deleteFramebuffer();
        framebuffer = new Framebuffer(realWidth, realHeight, useDepth, framebuffer.param);
        return true;
    }

    public void bindFramebufferTexture() {
        tryReCreate();
        framebuffer.bindFramebufferTexture();
    }

    /**
     * 返回颜色附件纹理的 GL id。用于在 OptiFine 等会绕过 GlStateManager
     * 修改纹理绑定的环境中强制恢复正确的纹理。
     */
    public int getFramebufferTexture() {
        return framebuffer.framebufferTexture;
    }

    public void unbindFramebufferTexture() {
        framebuffer.unbindFramebufferTexture();
    }

    public void bindFramebuffer(boolean resetViewport) {
        this.lastBindFBO = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        framebuffer.bindFramebuffer(resetViewport || tryReCreate());
    }

    public void bindFramebuffer() {
        this.bindFramebuffer(false);
    }


    public void unbindFramebuffer() {
        this.framebuffer.unbindFramebuffer();
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, this.lastBindFBO);
    }

    public void renderToFramebufferStart(boolean resetViewport) {
        this.bindFramebuffer(resetViewport || tryReCreate());
        this.setFramebufferColor(0.0F, 0.0F, 0.0F, 0.0F);
        this.framebufferClear();
        if (this.useDepth) {
            GlStateManager.enableDepth();
        }
    }

    public void renderToFramebufferStart() {
        // 总是把视口设置为该缓冲区的尺寸。OptiFine 在渲染世界结束时
        // 可能留下不同的视口，继续沿用会把内容画到错误的区域。
        this.renderToFramebufferStart(true);
    }

    public void renderToFramebufferEnd() {
        this.unbindFramebuffer();
    }

    public void setFramebufferColor(float red, float green, float blue, float alpha) {
        framebuffer.setFramebufferColor(red, green, blue, alpha);
    }

    public void framebufferClear() {
        // glClear 受 colorMask / depthMask / scissor 限制。OptiFine 的其它
        // 渲染阶段可能关闭这些掩码或留下裁剪矩形，如果直接清除就会失败，
        // 泛光缓冲区保留上一帧的内容并逐帧累积，最终整个屏幕变成白色。
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.depthMask(true);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        float[] this$frame = this.framebuffer.framebufferColor;
        GlStateManager.clearColor(this$frame[0], this$frame[1], this$frame[2], this$frame[3]);
        int i = 16384;
        if (this.useDepth) {
            GlStateManager.clearDepth(1.0D);
            i |= 256;
        }
        GlStateManager.clear(i);
    }


    public void pushMatrix() {
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0, width, -height, 0, -1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
    }

    public void popMatrix() {
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();
    }

    public void drawWindowRect(double width, double height) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder bufferbuilder = tessellator.getBuffer();
        bufferbuilder.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        bufferbuilder.pos(0, 0, 0).tex(0, 1).color(255, 255, 255, 255).endVertex();
        bufferbuilder.pos(width, 0, 0).tex(1, 1).color(255, 255, 255, 255).endVertex();
        bufferbuilder.pos(width, -height, 0).tex(1, 0).color(255, 255, 255, 255).endVertex();
        bufferbuilder.pos(0, -height, 0).tex(0, 0).color(255, 255, 255, 255).endVertex();
        tessellator.draw();
    }

    public void drawWindowRect() {
        this.drawWindowRect(width, height);
    }

    public void renderFboQuad(double width, double height) {
        this.pushMatrix();
        GlStateManager.enableTexture2D();
        this.bindFramebufferTexture();
        GlStateManager.disableLighting();
        GlStateManager.enableAlpha();
        GlStateManager.enableDepth();
        GlStateManager.disableCull();
        GlStateManager.depthMask(true);
        GlStateManager.enableBlend();
        this.drawWindowRect(width,height);
        this.unbindFramebufferTexture();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        this.popMatrix();
    }

    public void renderFboQuad() {
        this.renderFboQuad(width, height);
    }


    public void copyFrameBuffer(int frameBuffer) {
        this.lastBindFBO = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        tryReCreate();
        OpenGlHelper.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, frameBuffer);
        OpenGlHelper.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, this.framebuffer.framebufferObject);
        GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        this.unbindFramebuffer();
    }

    public void copyFrameBuffer(Framebuffer frameBuffer) {
        this.copyFrameBuffer(frameBuffer.framebufferObject);
    }

    /**
     * 与 {@link #copyFrameBuffer(int)} 相同，但会检测 blit 是否真正成功。
     * OptiFine 光影模式下当前绑定的帧缓冲可能是它自己的多重采样目标，
     * blit 可能抛出 GL_INVALID_OPERATION 而目标纹理保持未初始化状态
     * （部分驱动上就是白色）。调用方可以据此跳过“屏幕缓冲比较”，
     * 避免把未初始化内容当作光源提取出来。
     */
    public boolean copyFrameBufferChecked(int frameBuffer) {
        // 先丢弃之前遗留的 GL 错误，避免误判本次 blit 的结果
        while (GL11.glGetError() != GL11.GL_NO_ERROR) {
            // drain previous errors
        }
        this.lastBindFBO = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        tryReCreate();
        OpenGlHelper.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, frameBuffer);
        OpenGlHelper.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, this.framebuffer.framebufferObject);
        GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        int error = GL11.glGetError();
        this.unbindFramebuffer();
        return error == GL11.GL_NO_ERROR;
    }

    public boolean copyBindBufferChecked() {
        int bindFBO = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        return this.copyFrameBufferChecked(bindFBO);
    }

    /**
     * 把另一个帧缓冲的深度附件复制到本帧缓冲的深度附件。
     * 用于离屏魔法层：先得到当前世界的深度，再渲染粒子，让粒子被世界几何
     * 正常遮挡。若源帧缓冲是多采样的（MSAA），深度 blit 会失败，此时返回
     * false，调用方应退化为“无深度遮挡”。
     */
    public boolean copyDepthFrom(int sourceFramebuffer) {
        while (GL11.glGetError() != GL11.GL_NO_ERROR) {
            // drain previous errors
        }
        tryReCreate();
        if (sourceFramebuffer == this.framebuffer.framebufferObject) {
            return true;
        }
        int previousRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        OpenGlHelper.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, sourceFramebuffer);
        OpenGlHelper.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, this.framebuffer.framebufferObject);
        GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height,
                GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        int error = GL11.glGetError();
        OpenGlHelper.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
        OpenGlHelper.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDraw);
        return error == GL11.GL_NO_ERROR;
    }

    public void copyWindowBuffer() {
        this.copyFrameBuffer(0);
    }

    public void copyBindBuffer() {
        int bindFBO = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        this.copyFrameBuffer(bindFBO);
    }

    protected void delTexture() {
        if (this.framebuffer.framebufferTexture > -1) {
            TextureUtil.deleteTexture(this.framebuffer.framebufferTexture);
            this.framebuffer.framebufferTexture = -1;
        }
    }
}
