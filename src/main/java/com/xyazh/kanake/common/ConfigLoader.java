package com.xyazh.kanake.common;

import com.xyazh.kanake.Kanake;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class ConfigLoader
{
    private static Configuration config;
    public static int diamondBurnTime;
    /**
     * 魔法渲染模式：
     * legacy   = 保持原来的方式，直接把粒子画进世界（会经过 OptiFine 光影管线）
     * offscreen= 把魔法画到独立帧缓冲，在世界渲染结束后再合成（绕过光影，保留世界深度遮挡）
     * auto     = 仅在 OptiFine 光影开启时使用 offscreen，其余情况保持 legacy
     */
    public static String magicRenderMode = "auto";

    public static void init(FMLPreInitializationEvent event){
        config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();
        load();
    }

    public static void load()
    {
        Kanake.logger.info("Started loading config. ");
        String comment;
        comment = "How many seconds can acceleration diamond burn in acceleration furnace. ";
        diamondBurnTime = config.get("pedestal_recipes", "diamondBurnTime", 640, comment).getInt();
        comment = "Magic rendering mode: legacy = draw magic in the world (affected by OptiFine shaders); "
                + "offscreen = draw magic into a separate framebuffer and composite it after world rendering "
                + "(bypasses shaders, keeps world depth occlusion); auto = offscreen only when OptiFine shaders are active.";
        magicRenderMode = config.get("render", "magicRenderMode", "auto", comment).getString();
        if (!"legacy".equalsIgnoreCase(magicRenderMode)
                && !"offscreen".equalsIgnoreCase(magicRenderMode)
                && !"auto".equalsIgnoreCase(magicRenderMode)) {
            magicRenderMode = "auto";
        }
        config.save();
        Kanake.logger.info("Finished loading config. magicRenderMode=" + magicRenderMode);
    }
}