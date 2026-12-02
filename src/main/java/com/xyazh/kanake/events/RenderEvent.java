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
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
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
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;

@Mod.EventBusSubscriber(modid = Kanake.MODID, value = Side.CLIENT)
@SideOnly(Side.CLIENT)
public class RenderEvent {
    /**
     * A deferred draw is only valid for the client world that submitted it.
     * The old global Runnable queue let effects from another dimension leak
     * into the current one.
     */
    public static final ArrayList<PostRenderTask> POST_RENDER_TASKS = new ArrayList<>();
    public static final ArrayDeque<SimpleParticle> PARTICLES = new ArrayDeque<>();
    public static FramebufferExample LIGHT_FBO = null;
    public static FramebufferExample PONG_FBO = null;
    public static FramebufferExample MAGIC_FBO = null;
    public static FramebufferExample HAND_MASK_FBO = null;
    public static Shader EFFECT_SHADER = null;
    public static Shader WINDOW_SHADER = null;
    public static Shader PONG_SHADER = null;
    public static Shader MAGIC_SHADER = null;
    public static Minecraft MC = null;
    private static float lastParticlePartialTicks = 0.0f;
    private static boolean hasLastParticlePartialTicks = false;

    // 离屏魔法层（offscreen/auto）：世界渲染阶段只画到 MAGIC_FBO，HUD 阶段
    // 再合成到最终画面；泛光纹理也缓存在这里。
    private static FramebufferExample pendingBloom = null;
    private static FramebufferExample pendingMagicLayer = null;
    private static World pendingWorld = null;
    private static World lastWorld = null;
    private static long pendingBloomSetTime = 0L;
    private static final long PENDING_BLOOM_TTL_MS = 500L;
    private static boolean loggedDepthCopyFailure = false;
    private static boolean loggedModeSelection = false;
    private static boolean offscreenMagicFailed = false;
    private static boolean loggedOffscreenFailure = false;
    private static boolean loggedHandDepth = false;
    private static boolean loggedDepthDiagnostics = false;
    private static boolean loggedHandMaskFailure = false;

    @SubscribeEvent
    public static void onRenderInit(TextureStitchEvent.Post event) {
        LIGHT_FBO = new FramebufferExample(false, 0.5f, GL11.GL_LINEAR);
        PONG_FBO = new FramebufferExample(false, 0.25f, GL11.GL_LINEAR);
        EFFECT_SHADER = ShaderManager.loadVMWShader("effect");
        WINDOW_SHADER = ShaderManager.loadVMWShader("window");
        PONG_SHADER = ShaderManager.loadVMWShader("pong");
        try {
            MAGIC_FBO = new FramebufferExample(true, true);
            HAND_MASK_FBO = new FramebufferExample(false, 1.0f, GL11.GL_LINEAR);
            MAGIC_SHADER = ShaderManager.loadVMWShader("magic");
        } catch (Throwable t) {
            MAGIC_FBO = null;
            MAGIC_SHADER = null;
            offscreenMagicFailed = true;
            Kanake.logger.error("Failed to initialize the offscreen magic layer; legacy rendering will be used.", t);
        }
        if (MAGIC_FBO == null || MAGIC_SHADER == null || MAGIC_SHADER.getShaderId() == 0) {
            offscreenMagicFailed = true;
            Kanake.logger.warn("Offscreen magic layer unavailable (shader/framebuffer); legacy rendering will be used.");
        }
        MC = Minecraft.getMinecraft();
    }

    @SubscribeEvent
    public static void onTickWorld(TickEvent.ClientTickEvent event){
        if (event.phase != TickEvent.Phase.END || MC == null)
        {
            return;
        }
        World world = MC.world;
        if (world == null) {
            clearWorldBoundState();
            lastWorld = null;
            return;
        }
        if (lastWorld != null && lastWorld != world) {
            // A client world change means every queued effect belongs to the
            // old dimension. Drop it instead of rendering it globally.
            clearWorldBoundState();
        }
        lastWorld = world;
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
            if (particle.world != world) {
                iterator.remove();
                continue;
            }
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
        renderParticles(partialTicks, 0.0F);
    }

    /**
     * 渲染粒子。additiveBrightness > 0 时在正常绘制之后再画一遍加法提亮，
     * 用于 legacy 模式（没有泛光）时补偿魔法亮度。
     */
    public static void renderParticles(float partialTicks, float additiveBrightness) {
        float f = ActiveRenderInfo.getRotationX();
        float f1 = ActiveRenderInfo.getRotationZ();
        float f2 = ActiveRenderInfo.getRotationYZ();
        float f3 = ActiveRenderInfo.getRotationXY();
        float f4 = ActiveRenderInfo.getRotationXZ();
        EntityPlayerSP entityIn = Minecraft.getMinecraft().player;
        SimpleParticle.interpPosX = entityIn.lastTickPosX + (entityIn.posX - entityIn.lastTickPosX) * (double)partialTicks;
        SimpleParticle.interpPosY = entityIn.lastTickPosY + (entityIn.posY - entityIn.lastTickPosY) * (double)partialTicks;
        SimpleParticle.interpPosZ = entityIn.lastTickPosZ + (entityIn.posZ - entityIn.lastTickPosZ) * (double)partialTicks;
        boolean cullEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GlStateManager.disableCull();
        renderParticleGeometry(entityIn, partialTicks, f, f1, f2, f3, f4, false, 0.0F);
        if (additiveBrightness > 0.0F) {
            renderParticleGeometry(entityIn, partialTicks, f, f1, f2, f3, f4, true,
                    Math.min(1.0F, additiveBrightness));
        }
        if (cullEnabled) {
            GlStateManager.enableCull();
        }
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GL14.glBlendColor(0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static void renderParticleGeometry(EntityPlayerSP entityIn, float partialTicks,
                                               float f, float f1, float f2, float f3, float f4,
                                               boolean additive, float additiveBrightness) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
        World currentWorld = entityIn.world;
        for (SimpleParticle particle : PARTICLES){
            if (particle.world != currentWorld) {
                continue;
            }
            // This is the same argument order used by vanilla ParticleManager:
            // X, XZ, Z, YZ, XY. Do not reorder these values; doing so makes
            // every billboard face the wrong direction.
            particle.renderParticle(buffer, entityIn, partialTicks, f, f4, f1, f2, f3);
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        if (additive) {
            // 加法提亮：源颜色 * constantAlpha 叠加到目标。
            GL14.glBlendColor(0.0F, 0.0F, 0.0F, additiveBrightness);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.CONSTANT_ALPHA,
                    GlStateManager.DestFactor.ONE);
        } else {
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        }
        GlStateManager.alphaFunc(516, 0.003921569F);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        tessellator.draw();

        // Keep the lightning opaque (alpha 1.0). With additive blending the
        // lightning gets the same brightness compensation as the particles.
        buffer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
        WideLightningWorldRenderer.render(buffer, partialTicks);
        // Always finish the buffer, even when no lightning vertices were added.
        // Otherwise BufferBuilder stays in the "Already building" state and the
        // next particle pass throws IllegalStateException.
        tessellator.draw();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GL14.glBlendColor(0.0F, 0.0F, 0.0F, 0.0F);
    }

    public static void addPostRenderTask(World world, Runnable task) {
        if (world != null) {
            POST_RENDER_TASKS.add(new PostRenderTask(world, task));
        }
    }

    public static void addPostRenderTask(Runnable task) {
        addPostRenderTask(MC == null ? null : MC.world, task);
    }

    public static boolean isCurrentWorld(World world) {
        return world != null && MC != null && MC.world == world;
    }

    public static void foreachPostRenderTask(boolean clear) {
        World currentWorld = MC == null ? null : MC.world;
        for (PostRenderTask task : POST_RENDER_TASKS) {
            if (task.world != currentWorld) {
                continue;
            }
            try {
                task.action.run();
            } catch (Exception e) {
                Kanake.logger.error("Error in post render task: " + task.action.toString());
                e.printStackTrace();
            }
        }
        if (clear) {
            POST_RENDER_TASKS.clear();
        }
    }

    private static void clearWorldBoundState() {
        POST_RENDER_TASKS.clear();
        PARTICLES.clear();
        LifeDrainParticleSystem.clearAll();
        pendingBloom = null;
        pendingMagicLayer = null;
        pendingWorld = null;
        pendingBloomSetTime = 0L;
        hasLastParticlePartialTicks = false;
    }

    private static final class PostRenderTask {
        private final World world;
        private final Runnable action;

        private PostRenderTask(World world, Runnable action) {
            this.world = world;
            this.action = action;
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

    private static boolean optifineDepthFailed = false;
    private static Class<?> optifineShadersClassForDepth = null;
    private static Field optifineDepthTexturesField = null;
    private static Field optifineUsedDepthBuffersField = null;

    /**
     * OptiFine 的 depthtex2 是手部深度纹理（hand depth）。光影模式下主帧
     * 缓冲在 HUD 阶段的深度不一定包含手部（hand pass 使用自己的目标），
     * 所以直接取 OptiFine 的手部深度纹理做逐像素比较。
     */
    private static int getOptiFineHandDepthTexture() {
        if (optifineDepthFailed) {
            return 0;
        }
        try {
            if (optifineShadersClassForDepth == null) {
                optifineShadersClassForDepth = Class.forName("net.optifine.shaders.Shaders");
                optifineDepthTexturesField = optifineShadersClassForDepth.getDeclaredField("dfbDepthTextures");
                optifineDepthTexturesField.setAccessible(true);
                optifineUsedDepthBuffersField = optifineShadersClassForDepth.getDeclaredField("usedDepthBuffers");
                optifineUsedDepthBuffersField.setAccessible(true);
            }
            IntBuffer textures = (IntBuffer) optifineDepthTexturesField.get(null);
            if (textures == null || textures.limit() <= 2) {
                return 0;
            }
            int texture = textures.get(2);
            return texture > 0 ? texture : 0;
        } catch (Throwable t) {
            optifineDepthFailed = true;
            return 0;
        }
    }

    /**
     * 手部渲染前复制一份“没有手部的世界颜色”。HUD 阶段把它与主画面
     * 比较，颜色发生变化的像素就是手部/手持物品覆盖的区域，用作遮罩。
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (isOptiFineShadersActive() || HAND_MASK_FBO == null) {
            return;
        }
        try {
            HAND_MASK_FBO.copyColorFrom(GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING));
        } catch (Throwable t) {
            if (!loggedHandMaskFailure) {
                loggedHandMaskFailure = true;
                Kanake.logger.error("Failed to copy the pre-hand scene for the hand mask.", t);
            }
        }
    }

    /**
     * 是否使用离屏魔法层：
     * legacy    永远不用（保持原来的世界内绘制）；
     * offscreen 永远使用；
     * auto      优先使用离屏层，初始化/运行时失败时通过 offscreenMagicFailed 回退 legacy。
     */
    private static boolean useOffscreenMagicLayer() {
        if (offscreenMagicFailed) {
            return false;
        }
        String mode = ConfigLoader.magicRenderMode;
        if (mode == null || "legacy".equalsIgnoreCase(mode)) {
            return false;
        }
        // offscreen 与 auto 都优先使用离屏层。auto 在初始化或运行时失败时
        // 会通过 offscreenMagicFailed 自动回退到 legacy。
        return true;
    }

    private static float getLegacyBrightness() {
        float brightness = ConfigLoader.magicBrightness;
        if (ConfigLoader.brightenWhenNoBloom) {
            brightness *= ConfigLoader.noBloomBrightness;
        }
        return brightness;
    }

    private static float getOffscreenBrightness() {
        float brightness = ConfigLoader.magicBrightness;
        if (!ConfigLoader.bloomEnabled && ConfigLoader.brightenWhenNoBloom) {
            brightness *= ConfigLoader.noBloomBrightness;
        }
        return brightness;
    }

    /**
     * 离屏魔法层：把粒子渲染到 MAGIC_FBO（复制世界深度），并可选生成泛光。
     */
    private static void renderOffscreenMagic(float partialTicks, int previousFramebuffer) {
        MAGIC_FBO.renderToFramebufferStart();
        // 复制当前世界的深度，让粒子被地形/建筑正常遮挡。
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
            RenderEvent.renderParticles(partialTicks);
        } finally {
            endOptiFineBypass(bypass);
            MAGIC_FBO.renderToFramebufferEnd();
        }
        pendingMagicLayer = MAGIC_FBO;
        pendingBloom = (ConfigLoader.bloomEnabled && EFFECT_SHADER != null
                && EFFECT_SHADER.getShaderId() != 0 && PONG_SHADER != null
                && PONG_SHADER.getShaderId() != 0)
                ? renderBloomFrame(MAGIC_FBO) : null;
        pendingWorld = MC.world;
        pendingBloomSetTime = System.currentTimeMillis();
    }

    @SubscribeEvent
    public static void onWorldRendered(RenderWorldLastEvent event) {
        if (MC == null || MC.world == null) {
            return;
        }
        if (lastWorld != null && lastWorld != MC.world) {
            // Covers a dimension change that happened between client ticks.
            clearWorldBoundState();
        }
        lastWorld = MC.world;

        // 记录进入渲染管线前的 GL 状态。OptiFine 光影模式会把当前的 shader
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
                try {
                    renderOffscreenMagic(event.getPartialTicks(), previousFramebuffer);
                    return;
                } catch (Throwable t) {
                    offscreenMagicFailed = true;
                    if (!loggedOffscreenFailure) {
                        loggedOffscreenFailure = true;
                        Kanake.logger.error("Offscreen magic rendering failed; falling back to legacy rendering.", t);
                    }
                    // 确保回到世界帧缓冲，再执行回退绘制
                    OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, previousFramebuffer);
                }
            }

            // legacy（以及 offscreen 失败回退）：直接把魔法绘制到世界。
            // 不再生成/叠加泛光；没有泛光带来的亮度缺失由加法提亮补偿。
            RenderEvent.foreachPostRenderTask(true);
            float legacyBrightness = getLegacyBrightness();
            RenderEvent.renderParticles(event.getPartialTicks(),
                    Math.max(0.0F, legacyBrightness - 1.0F));
        } finally {
            // 同步 GlStateManager 缓存到进入时状态，避免下一帧云层/天空渲染
            // 因缓存与真实 GL 状态不一致而跳过必要的状态设置。
            GlStateManager.setActiveTexture(activeTextureUnit);
            if (blendWasEnabled) {
                GlStateManager.enableBlend();
            } else {
                GlStateManager.disableBlend();
            }
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            if (depthWasEnabled) {
                GlStateManager.enableDepth();
            } else {
                GlStateManager.disableDepth();
            }
            GlStateManager.depthMask(depthMaskWasEnabled);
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
            GlStateManager.colorMask(previousColorMask.get(0) != 0, previousColorMask.get(1) != 0,
                    previousColorMask.get(2) != 0, previousColorMask.get(3) != 0);
            GlStateManager.viewport(previousViewport.get(0), previousViewport.get(1),
                    previousViewport.get(2), previousViewport.get(3));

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

            // 清除离屏渲染可能残留的固定管线状态。特别是 GL_COLOR_MATERIAL
            // 会让后续云层/天气的顶点颜色被材质/光照覆盖，导致云层不随天色变暗。
            GlStateManager.disableColorMaterial();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableNormalize();
            GlStateManager.disableColorLogic();
            GL11.glDisable(GL11.GL_COLOR_MATERIAL);
            GL11.glDisable(GL11.GL_TEXTURE_GEN_S);
            GL11.glDisable(GL11.GL_TEXTURE_GEN_T);
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glDisable(GL11.GL_NORMALIZE);
            GL11.glDisable(GL13.GL_SAMPLE_ALPHA_TO_COVERAGE);
            GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            GL14.glBlendColor(0.0F, 0.0F, 0.0F, 0.0F);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /**
     * 从 MAGIC_FBO（离屏魔法层）提取并模糊出泛光纹理。
     */
    private static FramebufferExample renderBloomFrame(FramebufferExample particleSource) {
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
        GlStateManager.enableTexture2D();
        particleSource.bindFramebufferTexture();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, particleSource.getFramebufferTexture());

        GlStateManager.disableCull();
        EFFECT_SHADER.use();
        EFFECT_SHADER.uniform1i("tex0", 0);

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
    private static void drawBloomToScreen(FramebufferExample bloom, FramebufferExample depthSource,
                                          int sceneTexture, float intensity,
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

            // 深度纹理（MAGIC_FBO 的深度），用于 gl_FragDepth 与主画面深度
            // （手部/手持物品）比较。
            int depthTexture = depthSource != null ? depthSource.getDepthTexture() : 0;
            if (depthTexture < 0) {
                depthTexture = 0;
            }
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE1);
            GlStateManager.enableTexture2D();
            GlStateManager.bindTexture(depthTexture);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTexture);

            int handDepthTexture = getOptiFineHandDepthTexture();
            if (handDepthTexture < 0) {
                handDepthTexture = 0;
            }
            boolean useHandMask = !isOptiFineShadersActive() && HAND_MASK_FBO != null
                    && HAND_MASK_FBO.getFramebufferTexture() > 0 && sceneTexture > 0;
            int handTexture = useHandMask ? HAND_MASK_FBO.getFramebufferTexture() : handDepthTexture;
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE2);
            GlStateManager.enableTexture2D();
            GlStateManager.bindTexture(handTexture);
            GL13.glActiveTexture(GL13.GL_TEXTURE2);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, handTexture);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE3);
            GlStateManager.enableTexture2D();
            GlStateManager.bindTexture(sceneTexture);
            GL13.glActiveTexture(GL13.GL_TEXTURE3);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, sceneTexture);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);

            // 第一人称手部/物品渲染会改变大量固定管线状态。window.frag 输出
            // alpha=0，只要 alpha test 或 sample-alpha-to-coverage 仍然启用，
            // 整个四边形就会被丢弃；blend equation 被改成减法时加法泛光同样
            // 会消失。这里用原生 GL 强制重置为已知状态。
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL13.GL_SAMPLE_ALPHA_TO_COVERAGE);
            GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            // 启用深度测试：window.frag 写入 MAGIC_FBO 的深度，主画面对应
            // 像素的深度包含第一人称手部/手持物品，从而遮挡泛光。
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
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
            WINDOW_SHADER.uniform1i("depthTex", 1);
            WINDOW_SHADER.uniform1i("handDepthTex", 2);
            WINDOW_SHADER.uniform1i("handMaskTex", 2);
            WINDOW_SHADER.uniform1i("sceneTex", 3);
            WINDOW_SHADER.uniform1i("useHandDepth", useHandMask ? 0 : (handDepthTexture > 0 ? 1 : 0));
            WINDOW_SHADER.uniform1i("useHandMask", useHandMask ? 1 : 0);
            WINDOW_SHADER.uniform1f("intensity", intensity);

            GlStateManager.viewport(viewportX, viewportY, viewportWidth, viewportHeight);
            // 使用立即模式而不是 Tessellator：OptiFine 会替换/接管 Tessellator
            // 的绘制路径，手部渲染后残留的 VBO/客户端状态可能让全屏四边形
            // 画不出来或画到错误的位置。
            drawFullscreenQuadImmediate();
            WINDOW_SHADER.release();
        } finally {
            GL11.glPopAttrib();
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE3);
            GlStateManager.bindTexture(0);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE2);
            GlStateManager.bindTexture(0);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE1);
            GlStateManager.bindTexture(0);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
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
    private static void drawMagicLayerToScreen(FramebufferExample layer, float brightness,
                                               int sceneTexture, int viewportX, int viewportY,
                                               int viewportWidth, int viewportHeight) {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
            GlStateManager.enableTexture2D();
            layer.bindFramebufferTexture();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, layer.getFramebufferTexture());

            int depthTexture = layer.getDepthTexture();
            if (depthTexture < 0) {
                depthTexture = 0;
            }
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE1);
            GlStateManager.enableTexture2D();
            GlStateManager.bindTexture(depthTexture);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTexture);

            int handDepthTexture = getOptiFineHandDepthTexture();
            if (handDepthTexture < 0) {
                handDepthTexture = 0;
            }
            boolean useHandMask = !isOptiFineShadersActive() && HAND_MASK_FBO != null
                    && HAND_MASK_FBO.getFramebufferTexture() > 0 && sceneTexture > 0;
            int handTexture = useHandMask ? HAND_MASK_FBO.getFramebufferTexture() : handDepthTexture;
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE2);
            GlStateManager.enableTexture2D();
            GlStateManager.bindTexture(handTexture);
            GL13.glActiveTexture(GL13.GL_TEXTURE2);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, handTexture);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE3);
            GlStateManager.enableTexture2D();
            GlStateManager.bindTexture(sceneTexture);
            GL13.glActiveTexture(GL13.GL_TEXTURE3);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, sceneTexture);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);

            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL13.GL_SAMPLE_ALPHA_TO_COVERAGE);
            GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            // 启用深度测试：magic.frag 写入 MAGIC_FBO 的深度，主画面对应
            // 像素的深度包含第一人称手部/手持物品，从而遮挡魔法。
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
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
            // The magic layer stores premultiplied RGB (normal alpha blending),
            // so the color factor must be ONE here. Using SRC_ALPHA would apply
            // the coverage alpha a second time and leave dark, jagged fringes
            // around antialiased magic effects.
            GL14.glBlendFuncSeparate(GL11.GL_ONE,
                    ConfigLoader.magicAdditive ? GL11.GL_ONE : GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

            MAGIC_SHADER.use();
            MAGIC_SHADER.uniform1i("tex0", 0);
            MAGIC_SHADER.uniform1i("depthTex", 1);
            MAGIC_SHADER.uniform1i("handDepthTex", 2);
            MAGIC_SHADER.uniform1i("handMaskTex", 2);
            MAGIC_SHADER.uniform1i("sceneTex", 3);
            MAGIC_SHADER.uniform1i("useHandDepth", useHandMask ? 0 : (handDepthTexture > 0 ? 1 : 0));
            MAGIC_SHADER.uniform1i("useHandMask", useHandMask ? 1 : 0);
            MAGIC_SHADER.uniform1f("brightness", brightness);
            GlStateManager.viewport(viewportX, viewportY, viewportWidth, viewportHeight);
            drawFullscreenQuadImmediate();
            MAGIC_SHADER.release();
        } finally {
            GL11.glPopAttrib();
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE3);
            GlStateManager.bindTexture(0);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE2);
            GlStateManager.bindTexture(0);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE1);
            GlStateManager.bindTexture(0);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
        }
    }

    public static FramebufferExample fboPingPong(FramebufferExample fboPing){
        FramebufferExample fboPong = PONG_FBO;
        FramebufferExample[] fbo = {fboPing, fboPong};
        PONG_SHADER.use();
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
        PONG_SHADER.uniform1i("tex0", 0);
        PONG_SHADER.uniform1f("radius", ConfigLoader.bloomRadius);
        int iterations = Math.max(1, Math.min(16, ConfigLoader.bloomIterations));
        FramebufferExample result = fboPing;
        for(int i = 0;i < iterations;i++){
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

    private static float readDepth(int framebuffer, int x, int y) {
        if (framebuffer < 0) {
            return -1.0F;
        }
        FloatBuffer buffer = BufferUtils.createFloatBuffer(1);
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, framebuffer);
        GL11.glReadPixels(x, y, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, buffer);
        return buffer.get(0);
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
        if (!loggedHandDepth) {
            loggedHandDepth = true;
            Kanake.logger.info("OptiFine hand depth texture: " + getOptiFineHandDepthTexture()
                    + ", depthtex2 support: " + (getOptiFineHandDepthTexture() > 0));
        }
        if (!loggedDepthDiagnostics) {
            loggedDepthDiagnostics = true;
            int currentFbo = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
            int vanillaFbo = MC.getFramebuffer() != null ? MC.getFramebuffer().framebufferObject : -1;
            float currentBottom = readDepth(currentFbo, MC.displayWidth / 2, 10);
            float currentCenter = readDepth(currentFbo, MC.displayWidth / 2, MC.displayHeight / 2);
            float vanillaBottom = readDepth(vanillaFbo, MC.displayWidth / 2, 10);
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, currentFbo);
            Kanake.logger.info("Depth diagnostics: currentFbo=" + currentFbo + ", vanillaFbo=" + vanillaFbo
                    + ", currentBottom=" + currentBottom + ", currentCenter=" + currentCenter
                    + ", vanillaBottom=" + vanillaBottom);
        }
        FramebufferExample magic = pendingMagicLayer;
        FramebufferExample bloom = pendingBloom;
        World pendingSourceWorld = pendingWorld;
        long bloomTime = pendingBloomSetTime;
        pendingMagicLayer = null;
        pendingBloom = null;
        pendingWorld = null;
        pendingBloomSetTime = 0L;
        if ((magic == null && bloom == null) || MC == null || MC.world == null
                || pendingSourceWorld != MC.world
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
            // 优先使用当前绑定的帧缓冲。HUD 阶段 OptiFine 可能把最终画面绑定在
            // 它自己的目标上，这个目标的深度才包含第一人称手部/手持物品；如果
            // 强行切换到 vanilla framebuffer，深度测试会失效。
            int currentFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
            int targetWidth = MC.displayWidth;
            int targetHeight = MC.displayHeight;
            net.minecraft.client.shader.Framebuffer targetFramebuffer = MC.getFramebuffer();
            if (currentFramebuffer == 0 && targetFramebuffer != null && targetFramebuffer.framebufferObject >= 0) {
                targetFramebuffer.bindFramebuffer(true);
                targetWidth = targetFramebuffer.framebufferWidth;
                targetHeight = targetFramebuffer.framebufferHeight;
            }
            int sceneTexture = targetFramebuffer != null ? targetFramebuffer.framebufferTexture : 0;
            if (magic != null) {
                drawMagicLayerToScreen(magic, getOffscreenBrightness(), sceneTexture, 0, 0, targetWidth, targetHeight);
            }
            if (bloom != null) {
                drawBloomToScreen(bloom, magic, sceneTexture, ConfigLoader.bloomIntensity, 0, 0, targetWidth, targetHeight);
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
            resetActiveTextures();
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
            GlStateManager.bindTexture(previousTexture);
            GlStateManager.setActiveTexture(activeTextureUnit);

            // HUD 合成后恢复可能影响下一帧云层/天气渲染的固定管线状态。
            GlStateManager.disableColorMaterial();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableNormalize();
            GlStateManager.disableColorLogic();
            GL11.glDisable(GL11.GL_COLOR_MATERIAL);
            GL11.glDisable(GL11.GL_TEXTURE_GEN_S);
            GL11.glDisable(GL11.GL_TEXTURE_GEN_T);
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glDisable(GL11.GL_NORMALIZE);
            GL11.glDisable(GL13.GL_SAMPLE_ALPHA_TO_COVERAGE);
            GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            GL14.glBlendColor(0.0F, 0.0F, 0.0F, 0.0F);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static void resetActiveTextures() {
        // 原生调用确保纹理单元 0/1 的 GL_TEXTURE_2D 真正启用、绑定为 0，
        // 同时更新 GlStateManager 缓存。否则下一帧云层/天空调用
        // GlStateManager.enableTexture2D() 时会被错误的缓存跳过，纹理不生效。
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE1);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }
}

