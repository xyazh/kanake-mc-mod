package com.xyazh.kanake.events;


import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.entity.EntityLifeDrain;
import com.xyazh.kanake.entity.EntityShoot;
import com.xyazh.kanake.libs.weaponlib.shader.jim.Shader;
import com.xyazh.kanake.libs.weaponlib.shader.jim.ShaderManager;
import com.xyazh.kanake.particle.simple.SimpleParticle;
import com.xyazh.kanake.particle.simple.particles.LifeDrainParticleSystem;
import com.xyazh.kanake.render.FramebufferExample;
import com.xyazh.kanake.render.WideLightningWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;

@Mod.EventBusSubscriber(modid = Kanake.MODID, value = Side.CLIENT)
@SideOnly(Side.CLIENT)
public class RenderEvent {
    public static final ArrayList<Runnable> POST_RENDER_TASKS = new ArrayList<>();
    public static final ArrayDeque<SimpleParticle> PARTICLES = new ArrayDeque<>();
    public static FramebufferExample SCREEN_FBO = null;
    public static FramebufferExample EFFECT_FBO = null;
    public static FramebufferExample LIGHT_FBO = null;
    public static FramebufferExample PONG_FBO = null;
    public static FramebufferExample MAGIC_FBO = null;
    public static Shader EFFECT_SHADER = null;
    public static Shader WINDOW_SHADER = null;
    public static Shader PONG_SHADER = null;
    public static Shader MAGIC_SHADER = null;
    public static Minecraft MC = null;
    private static float lastParticlePartialTicks = 0.0f;
    private static boolean hasLastParticlePartialTicks = false;

    // OptiFine 光影下，世界的最终画像是通过 composite 阶段生成的，会覆盖
    // RenderWorldLastEvent 中绘制的任何内容。因此泛光纹理先缓存在这里，
    // 等到 HUD 阶段（世界最终合成之后）再以加法混合叠加到屏幕上。
    private static FramebufferExample pendingBloom = null;
    // 离屏魔法层（模式 offscreen/auto）：世界渲染阶段只画到这里，HUD 阶段
    // 再以正常 alpha 混合合成到最终画面，完全绕过 OptiFine 的光影管线。
    private static FramebufferExample pendingMagicLayer = null;
    private static long pendingBloomSetTime = 0L;
    private static final long PENDING_BLOOM_TTL_MS = 500L;
    private static boolean loggedDepthCopyFailure = false;
    private static boolean loggedModeSelection = false;

    @SubscribeEvent
    public static void onRenderInit(TextureStitchEvent.Post event) {
        SCREEN_FBO = new FramebufferExample(true);
        EFFECT_FBO = new FramebufferExample(true);
        LIGHT_FBO = new FramebufferExample(false, 0.5f, GL11.GL_LINEAR);
        PONG_FBO = new FramebufferExample(false, 0.25f, GL11.GL_LINEAR);
        MAGIC_FBO = new FramebufferExample(true);
        EFFECT_SHADER = ShaderManager.loadVMWShader("effect");
        WINDOW_SHADER = ShaderManager.loadVMWShader("window");
        PONG_SHADER = ShaderManager.loadVMWShader("pong");
        MAGIC_SHADER = ShaderManager.loadVMWShader("magic");
        MC = Minecraft.getMinecraft();
    }

    @SubscribeEvent
    public static void onTickWorld(TickEvent.ClientTickEvent event){
        if (event.phase != TickEvent.Phase.END)
        {
            return;
        }
        if (MC.isGamePaused())
        {
            return;
        }
        if (PARTICLES.isEmpty())
        {
            return;
        }
        Iterator<SimpleParticle> iterator = PARTICLES.iterator();
        while (iterator.hasNext())
        {
            SimpleParticle particle = iterator.next();
            try {
                particle.onUpdate();
            }catch (Exception e){
                iterator.remove();
            }
            if (!particle.isAlive())
            {
                iterator.remove();
            }
        }
    }

    private static void spawnEntityParticles(float partialTicks) {
        if (MC == null || MC.world == null || MC.isGamePaused()) {
            return;
        }
        float deltaTicks;
        if (!hasLastParticlePartialTicks) {
            deltaTicks = 0.05f;
            hasLastParticlePartialTicks = true;
        } else {
            deltaTicks = partialTicks - lastParticlePartialTicks;
            if (deltaTicks < 0.0f) {
                deltaTicks += 1.0f;
            }
        }
        lastParticlePartialTicks = partialTicks;
        if (deltaTicks > 2.0f) {
            deltaTicks = 2.0f;
        }
        if (deltaTicks <= 0.0f) {
            return;
        }
        for (Entity entity : MC.world.loadedEntityList) {
            if (entity instanceof EntityShoot) {
                ((EntityShoot) entity).spawnParticleFrame(partialTicks, deltaTicks);
            }
            if (entity instanceof EntityLifeDrain) {
                LifeDrainParticleSystem.update((EntityLifeDrain) entity);
            }
        }
    }

    public static void renderParticles(float partialTicks) {
        float f = ActiveRenderInfo.getRotationX();
        float f1 = ActiveRenderInfo.getRotationZ();
        float f2 = ActiveRenderInfo.getRotationYZ();
        float f3 = ActiveRenderInfo.getRotationXY();
        float f4 = ActiveRenderInfo.getRotationXZ();
        EntityPlayerSP entityIn = Minecraft.getMinecraft().player;
        SimpleParticle.interpPosX = entityIn.lastTickPosX + (entityIn.posX - entityIn.lastTickPosX) * (double)partialTicks;
        SimpleParticle.interpPosY = entityIn.lastTickPosY + (entityIn.posY - entityIn.lastTickPosY) * (double)partialTicks;
        SimpleParticle.interpPosZ = entityIn.lastTickPosZ + (entityIn.posZ - entityIn.lastTickPosZ) * (double)partialTicks;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        boolean cullEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GlStateManager.disableCull();
        buffer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
        for (SimpleParticle particle : PARTICLES){
            // This is the same argument order used by vanilla ParticleManager:
            // X, XZ, Z, YZ, XY. Do not reorder these values; doing so makes
            // every billboard face the wrong direction.
            particle.renderParticle(buffer, entityIn, partialTicks, f, f4, f1, f2, f3);
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.alphaFunc(516, 0.003921569F);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        tessellator.draw();

        // Keep the lightning opaque (alpha 1.0). The bloom extraction shader
        // compares the scene buffer with the particle-only buffer, so additive
        // blending would make those colors differ and silently remove the
        // glow. Normal alpha blending with opacity 1 extracts correctly.
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        buffer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
        WideLightningWorldRenderer.render(buffer, partialTicks);
        // Always finish the buffer, even when no lightning vertices were added.
        // Otherwise BufferBuilder stays in the "Already building" state and the
        // next particle pass throws IllegalStateException.
        tessellator.draw();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

        if (cullEnabled) {
            GlStateManager.enableCull();
        }
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
    }

    public static void addPostRenderTask(Runnable task) {
        POST_RENDER_TASKS.add(task);
    }

    public static void foreachPostRenderTask(boolean clear) {
        for (Runnable task : POST_RENDER_TASKS) {
            try {
                task.run();
            } catch (Exception e) {
                Kanake.logger.error("Error in post render task: " + task.toString());
                e.printStackTrace();
            }
        }
        if (clear) {
            POST_RENDER_TASKS.clear();
        }
    }

    public static void drawWindowRect() {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder bufferbuilder = tessellator.getBuffer();
        bufferbuilder.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        bufferbuilder.pos(-1, +1, 0).tex(0, 1).color(255, 255, 255, 255).endVertex();
        bufferbuilder.pos(+1, +1, 0).tex(1, 1).color(255, 255, 255, 255).endVertex();
        bufferbuilder.pos(+1, -1, 0).tex(1, 0).color(255, 255, 255, 255).endVertex();
        bufferbuilder.pos(-1, -1, 0).tex(0, 0).color(255, 255, 255, 255).endVertex();
        tessellator.draw();
    }

    private static Method optifineIsShadersMethod = null;
    private static boolean optifineShaderCheckFailed = false;

    /**
     * OptiFine 在光影模式下会接管世界的帧缓冲、shader program 以及 composite
     * 合成阶段。这里通过反射读取 OptiFine 的状态，避免在编译期依赖 OptiFine。
     * 注意：不能依赖 Loader.isModLoaded("optifine")，因为 OptiFine 可能是以
     * tweaker/独立版本方式加载的，不会注册成 Forge mod（正式实例中菜单的
     * mod 列表里就没有 optifine）。因此这里直接尝试加载 OptiFine 的 Config 类。
     */
    public static boolean isOptiFineShadersActive() {
        if (optifineShaderCheckFailed) {
            return false;
        }
        try {
            if (optifineIsShadersMethod == null) {
                Class<?> configClass;
                try {
                    // OptiFine 1.12.2 的 Config 位于默认包
                    configClass = Class.forName("Config");
                } catch (ClassNotFoundException ignored) {
                    configClass = Class.forName("net.optifine.Config");
                }
                optifineIsShadersMethod = configClass.getMethod("isShaders");
            }
            Object result = optifineIsShadersMethod.invoke(null);
            return result instanceof Boolean && (Boolean) result;
        } catch (Throwable t) {
            // 找不到 OptiFine 的类时安静地退化为不检测，避免影响渲染
            optifineShaderCheckFailed = true;
            return false;
        }
    }

    private static boolean optifineBypassFailed = false;
    private static Class<?> optifineShadersClass = null;
    private static Field optifineIsRenderingWorldField = null;
    private static Field optifineActiveProgramField = null;
    private static Method optifineUseProgramMethod = null;
    private static Object optifineProgramNone = null;

    private static final class OptiFineBypassState {
        boolean isRenderingWorld;
        Object activeProgram;
    }

    /**
     * 在离屏魔法层渲染期间临时关闭 OptiFine 的“世界渲染”状态并切换到空程序。
     * 否则 Tessellator 绘制仍会被 gbuffers program 处理（gamma/光照/纹理采样），
     * 导致离屏层里的魔法颜色偏暗或被染色。返回的状态用于结束后恢复。
     */
    private static OptiFineBypassState beginOptiFineBypass() {
        if (optifineBypassFailed) {
            return null;
        }
        try {
            if (optifineShadersClass == null) {
                optifineShadersClass = Class.forName("net.optifine.shaders.Shaders");
                optifineIsRenderingWorldField = optifineShadersClass.getField("isRenderingWorld");
                optifineActiveProgramField = optifineShadersClass.getField("activeProgram");
                Class<?> programClass = Class.forName("net.optifine.shaders.Program");
                optifineUseProgramMethod = optifineShadersClass.getMethod("useProgram", programClass);
                optifineProgramNone = optifineShadersClass.getField("ProgramNone").get(null);
            }
            OptiFineBypassState state = new OptiFineBypassState();
            state.isRenderingWorld = optifineIsRenderingWorldField.getBoolean(null);
            state.activeProgram = optifineActiveProgramField.get(null);
            optifineIsRenderingWorldField.setBoolean(null, false);
            optifineUseProgramMethod.invoke(null, optifineProgramNone);
            return state;
        } catch (Throwable t) {
            optifineBypassFailed = true;
            return null;
        }
    }

    private static void endOptiFineBypass(OptiFineBypassState state) {
        if (state == null) {
            return;
        }
        try {
            if (state.activeProgram != null) {
                optifineUseProgramMethod.invoke(null, state.activeProgram);
            } else {
                GL20.glUseProgram(0);
            }
            optifineIsRenderingWorldField.setBoolean(null, state.isRenderingWorld);
        } catch (Throwable ignored) {
        }
    }

    /**
     * 是否使用离屏魔法层：
     * legacy    永远不用（保持原来的世界内绘制）；
     * offscreen 永远使用；
     * auto      只在 OptiFine 光影开启时使用，非光影下保留原有渲染方式。
     */
    private static boolean useOffscreenMagicLayer() {
        String mode = ConfigLoader.magicRenderMode;
        if (mode == null) {
            return false;
        }
        if ("legacy".equalsIgnoreCase(mode)) {
            return false;
        }
        if ("offscreen".equalsIgnoreCase(mode)) {
            return true;
        }
        return isOptiFineShadersActive();
    }

    @SubscribeEvent
    public static void onWorldRendered(RenderWorldLastEvent event) {
        if (MC == null || MC.world == null) {
            return;
        }
        if (SCREEN_FBO == null || EFFECT_FBO == null || LIGHT_FBO == null || PONG_FBO == null
                || EFFECT_SHADER == null || WINDOW_SHADER == null || PONG_SHADER == null) {
            return;
        }

        // 记录进入泛光管线前的 GL 状态。OptiFine 光影模式会把当前的 shader
        // program 和帧缓冲换成自己的，渲染结束后必须恢复，否则云、手部和
        // HUD 等后续渲染阶段会得到错误的 GL 状态。
        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int activeTextureUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        IntBuffer previousViewport = BufferUtils.createIntBuffer(16);
        GL11.glGetInteger(GL11.GL_VIEWPORT, previousViewport);
        ByteBuffer previousColorMask = BufferUtils.createByteBuffer(16);
        GL11.glGetBoolean(GL11.GL_COLOR_WRITEMASK, previousColorMask);
        boolean blendWasEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depthWasEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean depthMaskWasEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        boolean cullWasEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean lightingWasEnabled = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean textureWasEnabled = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean alphaTestWasEnabled = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean scissorWasEnabled = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int alphaTestFunc = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        float alphaTestRef = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);

        // glClear 受 colorMask / depthMask / scissor 限制。OptiFine 的其它
        // 渲染阶段可能关闭这些掩码或留下裁剪矩形，导致我们的 FBO 清不干净，
        // 泛光逐帧累积后同样会变成全白。
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.depthMask(true);

        try {
            //按渲染帧生成持续粒子，避免 20Hz 实体 tick 造成粒子断断续续
            RenderEvent.spawnEntityParticles(event.getPartialTicks());

            boolean optifineShaders = isOptiFineShadersActive();
            boolean offscreenMagic = useOffscreenMagicLayer();
            if (!loggedModeSelection) {
                loggedModeSelection = true;
                Kanake.logger.info("Magic render mode: " + ConfigLoader.magicRenderMode
                        + ", OptiFine shaders=" + optifineShaders
                        + ", offscreen=" + offscreenMagic);
            }

            if (offscreenMagic) {
                // 离屏魔法层：粒子不画进世界，避免进入 OptiFine 的
                // gbuffers/composite 管线（那会造成色调改变/反色/纯黑/透明/丢泛光）。
                MAGIC_FBO.renderToFramebufferStart();
                // 复制当前世界的深度，让粒子被地形/建筑正常遮挡。
                // 源缓冲如果是 MSAA，深度 blit 会失败，此时退化为无遮挡。
                boolean depthCopied = MAGIC_FBO.copyDepthFrom(previousFramebuffer);
                if (!depthCopied && !loggedDepthCopyFailure) {
                    loggedDepthCopyFailure = true;
                    Kanake.logger.warn("Magic layer depth copy failed (MSAA source or incompatible framebuffer); "
                            + "magic effects will not be occluded by world geometry.");
                }
                // 离屏渲染期间临时关闭 OptiFine 的世界渲染状态与 gbuffers program，
                // 避免 Tessellator 绘制被光影 program 处理（会把颜色压暗/染色）。
                OptiFineBypassState bypass = beginOptiFineBypass();
                try {
                    RenderEvent.foreachPostRenderTask(true);
                    RenderEvent.renderParticles(event.getPartialTicks());
                } finally {
                    endOptiFineBypass(bypass);
                    MAGIC_FBO.renderToFramebufferEnd();
                }

                pendingMagicLayer = MAGIC_FBO;
                pendingBloom = renderBloomFrame(MAGIC_FBO, false);
                pendingBloomSetTime = System.currentTimeMillis();
                return;
            }

            // legacy：保持原来的世界内绘制方式
            RenderEvent.foreachPostRenderTask(false);
            RenderEvent.renderParticles(event.getPartialTicks());

            // 屏幕缓冲只在“能正确读取当前绑定帧缓冲”时才有意义。blit 失败
            // 时（例如某些驱动组合）目标纹理保持未初始化状态，因此退化为
            // 只从粒子缓冲提取，绝不把错误的屏幕内容当作光源。
            // 光影下屏幕内容会被 composite 覆盖，也不需要比较。
            boolean compareWithScreen = !optifineShaders && SCREEN_FBO.copyBindBufferChecked();

            //再渲染到单独帧缓冲，用于求取单独能看见的光源
            EFFECT_FBO.renderToFramebufferStart();
            RenderEvent.foreachPostRenderTask(true);
            RenderEvent.renderParticles(event.getPartialTicks());
            EFFECT_FBO.renderToFramebufferEnd();

            FramebufferExample bloom = renderBloomFrame(EFFECT_FBO, compareWithScreen);

            if (optifineShaders) {
                // 缓存到 HUD 阶段叠加，避免被 OptiFine 的 composite 覆盖
                pendingBloom = bloom;
                pendingBloomSetTime = System.currentTimeMillis();
                return;
            }

            // 非光影模式直接以加法混合叠加到当前画面
            drawBloomToScreen(bloom, 1.0F,
                    previousViewport.get(0), previousViewport.get(1),
                    previousViewport.get(2), previousViewport.get(3));
        } finally {
            // 恢复为渲染世界结束时 vanilla / OptiFine 期望的 GL 状态。
            // 这里直接使用原生 GL 调用，保证即使 GlStateManager 的缓存在
            // OptiFine 下不同步，真实状态也能被正确还原。
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, previousFramebuffer);
            GL20.glUseProgram(previousProgram);
            GL11.glViewport(previousViewport.get(0), previousViewport.get(1),
                    previousViewport.get(2), previousViewport.get(3));
            GL11.glColorMask(previousColorMask.get(0) != 0, previousColorMask.get(1) != 0,
                    previousColorMask.get(2) != 0, previousColorMask.get(3) != 0);
            GL11.glDepthMask(depthMaskWasEnabled);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            if (blendWasEnabled) {
                GL11.glEnable(GL11.GL_BLEND);
            } else {
                GL11.glDisable(GL11.GL_BLEND);
            }
            if (depthWasEnabled) {
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            } else {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            if (cullWasEnabled) {
                GL11.glEnable(GL11.GL_CULL_FACE);
            } else {
                GL11.glDisable(GL11.GL_CULL_FACE);
            }
            if (lightingWasEnabled) {
                GL11.glEnable(GL11.GL_LIGHTING);
            } else {
                GL11.glDisable(GL11.GL_LIGHTING);
            }
            if (textureWasEnabled) {
                GL11.glEnable(GL11.GL_TEXTURE_2D);
            } else {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
            }
            GL11.glAlphaFunc(alphaTestFunc, alphaTestRef);
            if (alphaTestWasEnabled) {
                GL11.glEnable(GL11.GL_ALPHA_TEST);
            } else {
                GL11.glDisable(GL11.GL_ALPHA_TEST);
            }
            if (scissorWasEnabled) {
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
            } else {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }
            resetActiveTextures();
            GlStateManager.setActiveTexture(activeTextureUnit);
        }
    }

    /**
     * 从粒子源帧缓冲（EFFECT_FBO 或 MAGIC_FBO）提取并模糊出泛光纹理。
     * compareWithScreen 为 false 时只按粒子自身颜色提取。
     */
    private static FramebufferExample renderBloomFrame(FramebufferExample particleSource,
                                                       boolean compareWithScreen) {
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
        GlStateManager.enableTexture2D();
        particleSource.bindFramebufferTexture();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, particleSource.getFramebufferTexture());
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE1);
        GlStateManager.enableTexture2D();
        SCREEN_FBO.bindFramebufferTexture();

        GlStateManager.disableCull();
        EFFECT_SHADER.use();
        EFFECT_SHADER.uniform1i("tex0", 0);
        EFFECT_SHADER.uniform1i("tex1", 1);
        EFFECT_SHADER.boolean1b("useScreen", compareWithScreen);

        LIGHT_FBO.renderToFramebufferStart();
        GlStateManager.viewport(0, 0, LIGHT_FBO.realWidth, LIGHT_FBO.realHeight);
        drawWindowRect();
        LIGHT_FBO.renderToFramebufferEnd();
        EFFECT_SHADER.release();

        return fboPingPong(LIGHT_FBO);
    }

    /**
     * 把泛光纹理以纯加法混合叠回当前帧缓冲。只绘制泛光本身，
     * 绝不重新输出屏幕内容。
     */
    private static void drawBloomToScreen(FramebufferExample bloom, float intensity,
                                          int viewportX, int viewportY,
                                          int viewportWidth, int viewportHeight) {
        // 保存所有固定管线状态。第一人称手部/物品渲染可能留下 alpha test、
        // blend equation、fog、color material、texture gen 等状态，单独逐个
        // 恢复容易遗漏；pushAttrib/popAttrib 可以一次性完整还原。
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
            GlStateManager.enableTexture2D();
            bloom.bindFramebufferTexture();
            // 强制真实绑定颜色附件纹理，防止 GlStateManager 的纹理缓存在
            // OptiFine/第一人称手部渲染之后与真实 GL 状态不同步而采样到
            // 错误的纹理（表现为泛光消失）。
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, bloom.getFramebufferTexture());

            // 第一人称手部/物品渲染会改变大量固定管线状态。window.frag 输出
            // alpha=0，只要 alpha test 或 sample-alpha-to-coverage 仍然启用，
            // 整个四边形就会被丢弃；blend equation 被改成减法时加法泛光同样
            // 会消失。这里用原生 GL 强制重置为已知状态。
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL13.GL_SAMPLE_ALPHA_TO_COVERAGE);
            GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_COLOR_MATERIAL);
            GL11.glDisable(GL11.GL_TEXTURE_GEN_S);
            GL11.glDisable(GL11.GL_TEXTURE_GEN_T);
            GL11.glDisable(GL11.GL_NORMALIZE);
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL14.glBlendEquation(GL14.GL_FUNC_ADD);
            GL14.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

            WINDOW_SHADER.use();
            WINDOW_SHADER.uniform1i("tex0", 0);
            WINDOW_SHADER.uniform1f("intensity", intensity);

            GlStateManager.viewport(viewportX, viewportY, viewportWidth, viewportHeight);
            // 使用立即模式而不是 Tessellator：OptiFine 会替换/接管 Tessellator
            // 的绘制路径，手部渲染后残留的 VBO/客户端状态可能让全屏四边形
            // 画不出来或画到错误的位置。
            drawFullscreenQuadImmediate();
            WINDOW_SHADER.release();
        } finally {
            GL11.glPopAttrib();
        }
    }

    /**
     * 用立即模式绘制覆盖整个裁剪空间的四边形。
     */
    private static void drawFullscreenQuadImmediate() {
        boolean vertexArray = GL11.glIsEnabled(GL11.GL_VERTEX_ARRAY);
        boolean texCoordArray = GL11.glIsEnabled(GL11.GL_TEXTURE_COORD_ARRAY);
        boolean colorArray = GL11.glIsEnabled(GL11.GL_COLOR_ARRAY);
        GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
        GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
        GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0.0F, 1.0F);
        GL11.glVertex2f(-1.0F, 1.0F);
        GL11.glTexCoord2f(1.0F, 1.0F);
        GL11.glVertex2f(1.0F, 1.0F);
        GL11.glTexCoord2f(1.0F, 0.0F);
        GL11.glVertex2f(1.0F, -1.0F);
        GL11.glTexCoord2f(0.0F, 0.0F);
        GL11.glVertex2f(-1.0F, -1.0F);
        GL11.glEnd();
        if (vertexArray) {
            GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
        }
        if (texCoordArray) {
            GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
        }
        if (colorArray) {
            GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
        }
    }

    /**
     * 把离屏魔法层以正常 alpha 混合叠加到当前帧缓冲。
     * 该层已经包含世界深度遮挡后的结果，背景为透明。
     */
    private static void drawMagicLayerToScreen(FramebufferExample layer, int viewportX, int viewportY,
                                               int viewportWidth, int viewportHeight) {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
            GlStateManager.enableTexture2D();
            layer.bindFramebufferTexture();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, layer.getFramebufferTexture());

            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL13.GL_SAMPLE_ALPHA_TO_COVERAGE);
            GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_COLOR_MATERIAL);
            GL11.glDisable(GL11.GL_TEXTURE_GEN_S);
            GL11.glDisable(GL11.GL_TEXTURE_GEN_T);
            GL11.glDisable(GL11.GL_NORMALIZE);
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL14.glBlendEquation(GL14.GL_FUNC_ADD);
            GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

            MAGIC_SHADER.use();
            MAGIC_SHADER.uniform1i("tex0", 0);
            GlStateManager.viewport(viewportX, viewportY, viewportWidth, viewportHeight);
            drawFullscreenQuadImmediate();
            MAGIC_SHADER.release();
        } finally {
            GL11.glPopAttrib();
        }
    }

    public static FramebufferExample fboPingPong(FramebufferExample fboPing){
        FramebufferExample fboPong = PONG_FBO;
        FramebufferExample[] fbo = {fboPing, fboPong};
        PONG_SHADER.use();
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
        PONG_SHADER.uniform1i("tex0", 0);
        FramebufferExample result = fboPing;
        for(int i = 0;i < 10;i++){
            int owner = i % 2;
            int target = 1 - owner;
            fbo[owner].bindFramebufferTexture();
            fbo[target].renderToFramebufferStart();
            PONG_SHADER.uniform2f("wh", fbo[target].realWidth,fbo[target].realHeight);
            GlStateManager.viewport(0, 0, fbo[target].realWidth,fbo[target].realHeight);
            drawWindowRect();
            fbo[target].renderToFramebufferEnd();
            result = fbo[target];
        }
        PONG_SHADER.release();
        GlStateManager.viewport(0, 0, result.width,result.height);
        return result;
    }

    /**
     * 在世界渲染完成、HUD 元素绘制之前（Pre(ALL)）合成：
     *   - 离屏魔法层以正常 alpha 混合合成（完全绕过光影）；
     *   - 泛光以加法混合叠加。
     * 这样魔法层位于物品栏/血条等 HUD 元素之下，不会遮挡 HUD；同时
     * 第一人称手部已经在世界渲染阶段完成，不会被手部渲染覆盖。
     */
    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        FramebufferExample magic = pendingMagicLayer;
        FramebufferExample bloom = pendingBloom;
        long bloomTime = pendingBloomSetTime;
        pendingMagicLayer = null;
        pendingBloom = null;
        pendingBloomSetTime = 0L;
        if ((magic == null && bloom == null) || MC == null || MC.world == null
                || System.currentTimeMillis() - bloomTime > PENDING_BLOOM_TTL_MS) {
            return;
        }
        // 窗口尺寸变化后缓存的纹理已失效，直接跳过失效的部分
        if (bloom != null && (bloom.width != MC.displayWidth || bloom.height != MC.displayHeight)) {
            bloom = null;
        }
        if (magic != null && (magic.width != MC.displayWidth || magic.height != MC.displayHeight)) {
            magic = null;
        }
        if (magic == null && bloom == null) {
            return;
        }

        // 保存 HUD 渲染前的 GL 状态
        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int activeTextureUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        IntBuffer previousViewport = BufferUtils.createIntBuffer(16);
        GL11.glGetInteger(GL11.GL_VIEWPORT, previousViewport);
        ByteBuffer previousColorMask = BufferUtils.createByteBuffer(16);
        GL11.glGetBoolean(GL11.GL_COLOR_WRITEMASK, previousColorMask);
        boolean blendWasEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depthWasEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean depthMaskWasEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        boolean cullWasEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean lightingWasEnabled = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean textureWasEnabled = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean alphaTestWasEnabled = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean scissorWasEnabled = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int alphaTestFunc = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        float alphaTestRef = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
        int blendSrcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        int blendDstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int blendSrcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int blendDstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);

        GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.depthMask(true);

        try {
            // 显式绑定主帧缓冲。第一人称手部（以及 OptiFine 的手部 pass）
            // 可能留下它自己的渲染目标，如果继续画到“当前绑定”，合成
            // 就会落到错误的缓冲里，表现为手持物品时泛光消失。
            int targetWidth = MC.displayWidth;
            int targetHeight = MC.displayHeight;
            net.minecraft.client.shader.Framebuffer targetFramebuffer = MC.getFramebuffer();
            if (targetFramebuffer != null && targetFramebuffer.framebufferObject >= 0) {
                targetFramebuffer.bindFramebuffer(true);
                targetWidth = targetFramebuffer.framebufferWidth;
                targetHeight = targetFramebuffer.framebufferHeight;
            }
            if (magic != null) {
                drawMagicLayerToScreen(magic, 0, 0, targetWidth, targetHeight);
            }
            if (bloom != null) {
                // 离屏魔法层已经绕过光影，泛光使用完整强度；
                // legacy 光影模式降低强度，避免与光影 bloom 叠加过曝。
                drawBloomToScreen(bloom, magic != null ? 1.0F : 0.8F,
                        0, 0, targetWidth, targetHeight);
            }
        } finally {
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, previousFramebuffer);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
            GlStateManager.bindTexture(previousTexture);
            GL20.glUseProgram(previousProgram);
            // HUD 渲染依赖 GlStateManager 的状态缓存，这里用 GlStateManager
            // 恢复，确保缓存与真实 GL 状态一致。
            GlStateManager.viewport(previousViewport.get(0), previousViewport.get(1),
                    previousViewport.get(2), previousViewport.get(3));
            GlStateManager.colorMask(previousColorMask.get(0) != 0, previousColorMask.get(1) != 0,
                    previousColorMask.get(2) != 0, previousColorMask.get(3) != 0);
            GlStateManager.depthMask(depthMaskWasEnabled);
            GL14.glBlendFuncSeparate(blendSrcRgb, blendDstRgb, blendSrcAlpha, blendDstAlpha);
            if (blendWasEnabled) {
                GlStateManager.enableBlend();
            } else {
                GlStateManager.disableBlend();
            }
            if (depthWasEnabled) {
                GlStateManager.enableDepth();
            } else {
                GlStateManager.disableDepth();
            }
            if (cullWasEnabled) {
                GlStateManager.enableCull();
            } else {
                GlStateManager.disableCull();
            }
            if (lightingWasEnabled) {
                GlStateManager.enableLighting();
            } else {
                GlStateManager.disableLighting();
            }
            if (textureWasEnabled) {
                GlStateManager.enableTexture2D();
            } else {
                GlStateManager.disableTexture2D();
            }
            GlStateManager.alphaFunc(alphaTestFunc, alphaTestRef);
            if (alphaTestWasEnabled) {
                GlStateManager.enableAlpha();
            } else {
                GlStateManager.disableAlpha();
            }
            if (scissorWasEnabled) {
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
            } else {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }
            GlStateManager.setActiveTexture(activeTextureUnit);
        }
    }

    private static void resetActiveTextures() {
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(0);
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE1);
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(0);
    }
}
