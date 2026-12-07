package com.xyazh.kanake;

import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.entity.NuclearStrikeChunkLoader;
import com.xyazh.kanake.gen.GenOreHarmoniumCrystal;
import com.xyazh.kanake.gen.GenOrePolluteSalt;
import com.xyazh.kanake.gui.ModGuis;
import com.xyazh.kanake.init.LoopThread;
import com.xyazh.kanake.init.RegistryHandler;
import com.xyazh.kanake.network.*;
import com.xyazh.kanake.particle.ModParticles;
import com.xyazh.kanake.proxy.ProxyBase;
import com.xyazh.kanake.recipes.analyzer.AnalyzerRecipes;
import com.xyazh.kanake.recipes.brewing.MyBrewing;
import com.xyazh.kanake.recipes.furnace.MyFurnace;
import com.xyazh.kanake.recipes.inscriber.InscriberRecipes;
import com.xyazh.kanake.recipes.mono.MonoRecipes;
import com.xyazh.kanake.recipes.refinery.ManaRefineryRecipes;
import com.xyazh.kanake.recipes.shaper.ShaperRecipes;
import com.xyazh.kanake.recipes.sifter.SifterRecipes;
import com.xyazh.kanake.recipes.worldcraft.WorldCraftRecipes;
import com.xyazh.kanake.util.Reference;
import com.xyazh.kanake.world.ModWorlds;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Logger;

import java.util.Random;

@Mod(modid = Kanake.MODID, name = Kanake.NAME, version = Kanake.VERSION, dependencies = "required-after:baubles@[1.5.0,)")
public class Kanake
{
    public static final String MODID = "kanake";
    public static final String NAME = "Kannmein na kenndaimahou";
    public static final String VERSION = "0.5.10.beta";

    public static SimpleNetworkWrapper network;

    public static Logger logger;

    public static Random rand = new Random();

    @Mod.Instance
    public static Kanake instance;

    @SidedProxy(clientSide = Reference.CLIENT_PROXY_CLASS, serverSide = Reference.SERVER_PROXY_CLASS)
    public static ProxyBase proxy;

    public static boolean HAS_BAUBLES = false;
    public static boolean HAS_OPT = false;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event)
    {
        logger = event.getModLog();
        network = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        HAS_BAUBLES = Loader.isModLoaded("baubles");
        HAS_OPT = Loader.isModLoaded("optifine");
        if (!HAS_BAUBLES) {
            // required-after:baubles 已经保证依赖存在，这里只是防御性日志
            logger.error("Baubles (>= 1.5.0) is required by kanake but was not detected!");
        }
        ConfigLoader.init(event);
        LoopThread.creatThread();
        RegistryHandler.preInitRegistries(event);
        GameRegistry.registerWorldGenerator(new GenOreHarmoniumCrystal(),130);
        GameRegistry.registerWorldGenerator(new GenOrePolluteSalt(),130);
        NuclearStrikeChunkLoader.registerCallback();

        network.registerMessage(new SpawnParticlesHandler(),SpawnParticlesPacket.class,0,Side.CLIENT);
        network.registerMessage(new ManaHandler(), ManaPacket.class, 2, Side.CLIENT);
        network.registerMessage(new PlayerManaHandler(), PlayerManaPacket.class, 3, Side.CLIENT);
        network.registerMessage(new EntityDataHandler(), EntityDataPacket.class, 4, Side.CLIENT);

        if(Side.CLIENT.equals(event.getSide())){
            preInitClient(event);
        }else {
            preInitServer(event);
        }

        ModWorlds.registerAllDim();
    }

    @SideOnly(Side.CLIENT)
    public void preInitClient(FMLPreInitializationEvent event){
    }

    public void preInitServer(FMLPreInitializationEvent event){

    }

    @EventHandler
    public void init(FMLInitializationEvent event)
    {
        if(Side.CLIENT == event.getSide()){
            proxy.registerParticles();
            proxy.registerItemStackRenderers();
            ModParticles.appendAllParticlesToMyMap();
        }
        ModGuis.registerGuis();
        RegistryHandler.registerOreDictionary();
        // Run on both sides; the registry has an internal once-guard. This
        // also covers integrated servers, where the lifecycle event may be
        // dispatched with the client side.
        com.xyazh.kanake.entity.EntitySpawnRegistry.register();
        // Pre-init normally registers this already. Calling it here as well is
        // harmless and covers unusual load orders where the mod instance was
        // not available during preInit.
        NuclearStrikeChunkLoader.registerCallback();
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        RegistryHandler.postInitReg();
        MonoRecipes.reload();
        AnalyzerRecipes.reload();
        ManaRefineryRecipes.reload();
        com.xyazh.kanake.recipes.praisealtar.PraiseAltarRecipes.reload();
        WorldCraftRecipes.reload();
        InscriberRecipes.reload();
        ShaperRecipes.reload();
        SifterRecipes.reload();
        MyBrewing.addBrewingRecipes();
        MyFurnace.addFurnaceRecipes();
    }

    @EventHandler
    public static void serverInit(FMLServerStartingEvent event) {
        RegistryHandler.serverRegistries(event);
    }
}
