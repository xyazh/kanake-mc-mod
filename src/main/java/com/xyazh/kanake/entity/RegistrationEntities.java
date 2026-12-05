package com.xyazh.kanake.entity;

import com.xyazh.kanake.Kanake;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.EntityRegistry;

@Mod.EventBusSubscriber(modid = Kanake.MODID)
public class RegistrationEntities {
    @SubscribeEvent
    public static void onEntityRegistation(RegistryEvent.Register<EntityEntry> event) {
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityFireBall.class)
                .id(new ResourceLocation(Kanake.MODID, "fire_ball"), 233)
                .name("fire_ball")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityKoori.class)
                .id(new ResourceLocation(Kanake.MODID, "koori"), 234)
                .name("koori")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityFireCurse.class)
                .id(new ResourceLocation(Kanake.MODID, "fire_curse"), 235)
                .name("fire_curse")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityIceFrost.class)
                .id(new ResourceLocation(Kanake.MODID, "ice_frost"), 236)
                .name("ice_frost")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityForeverItem.class)
                .id(new ResourceLocation(Kanake.MODID, "forever_item"), 237)
                .name("forever_item")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntitySpawnParticle.class)
                .id(new ResourceLocation(Kanake.MODID, "particle_entity"), 238)
                .name("particle_entity")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityFireBallLookAt.class)
                .id(new ResourceLocation(Kanake.MODID, "fire_ball_look_at"), 239)
                .name("fire_ball_look_at")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityExplosionLookAt.class)
                .id(new ResourceLocation(Kanake.MODID, "explosion_look_at"), 240)
                .name("explosion_look_at")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityExplosion.class)
                .id(new ResourceLocation(Kanake.MODID, "explosion"), 241)
                .name("explosion")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityMagic.class)
                .id(new ResourceLocation(Kanake.MODID, "magic"), 242)
                .name("magic")
                .tracker(1024, 3, true)
                .build()
        );
        EntityRegistry.registerModEntity(new ResourceLocation(Kanake.MODID,"ws_knight"),
                EntityWSKnight.class,
                "ws_knight",
                243,
                Kanake.instance,
                50,
                3,
                true,
                0xcccccc, 0x7777ff
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityBlockingLookAt.class)
                .id(new ResourceLocation(Kanake.MODID, "blocking_look_at"), 244)
                .name("blocking_look_at")
                .tracker(1024, 3, true)
                .build()
        );
        EntityRegistry.registerModEntity(new ResourceLocation(Kanake.MODID,"magic_witch"),
                EntityMagicWitch.class,
                "magic_witch",
                245,
                Kanake.instance,
                50,
                3,
                true,
                0xcccccc, 0x9d08bf
        );
        EntityRegistry.registerModEntity(new ResourceLocation(Kanake.MODID,"ws_soul"),
                EntityWSSoul.class,
                "ws_soul",
                246,
                Kanake.instance,
                50,
                3,
                true,
                0xcccccc, 0xaaaaaa
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityWSSoulBullet.class)
                .id(new ResourceLocation(Kanake.MODID, "ws_soul_bullet"), 247)
                .name("ws_soul_bullet")
                .tracker(1024, 3, true)
                .build()
        );
        EntityRegistry.registerModEntity(new ResourceLocation(Kanake.MODID,"tree_man"),
                EntityTreeMan.class,
                "tree_man",
                248,
                Kanake.instance,
                50,
                3,
                true,
                0xcccccc, 0x00ff00
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityLaunch.class)
                .id(new ResourceLocation(Kanake.MODID, "launch"), 249)
                .name("launch")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityEmptyMagic.class)
                .id(new ResourceLocation(Kanake.MODID, "empty_magic"), 250)
                .name("empty_magic")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityDestroy.class)
                .id(new ResourceLocation(Kanake.MODID, "destroy"), 251)
                .name("destroy")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityBlackHole.class)
                .id(new ResourceLocation(Kanake.MODID, "black_hole"), 252)
                .name("black_hole")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityBiimu.class)
                .id(new ResourceLocation(Kanake.MODID, "biimu"), 253)
                .name("biimu")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityEnderBolt.class)
                .id(new ResourceLocation(Kanake.MODID, "ender_bolt"), 254)
                .name("ender_bolt")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityLifeDrain.class)
                .id(new ResourceLocation(Kanake.MODID, "life_drain"), 255)
                .name("life_drain")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntitySkyStrikeProjectile.class)
                .id(new ResourceLocation(Kanake.MODID, "sky_strike_projectile"), 256)
                .name("sky_strike_projectile")
                .tracker(1024, 1, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntitySkyStrike.class)
                .id(new ResourceLocation(Kanake.MODID, "sky_strike"), 257)
                .name("sky_strike")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityEye.class)
                .id(new ResourceLocation(Kanake.MODID, "eye"), 258)
                .name("eye")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityMagicCannonCharge.class)
                .id(new ResourceLocation(Kanake.MODID, "magic_cannon_charge"), 259)
                .name("magic_cannon_charge")
                .tracker(1024, 2, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityMagicCannonBeam.class)
                .id(new ResourceLocation(Kanake.MODID, "magic_cannon_beam"), 260)
                .name("magic_cannon_beam")
                .tracker(1024, 2, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityGuardianBeam.class)
                .id(new ResourceLocation(Kanake.MODID, "guardian_beam"), 261)
                .name("guardian_beam")
                .tracker(1024, 1, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntitySilentRain.class)
                .id(new ResourceLocation(Kanake.MODID, "silent_rain"), 262)
                .name("silent_rain")
                .tracker(1024, 20, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityGodWrath.class)
                .id(new ResourceLocation(Kanake.MODID, "god_wrath"), 263)
                .name("god_wrath")
                .tracker(1024, 1, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityGodWrathBeam.class)
                .id(new ResourceLocation(Kanake.MODID, "god_wrath_beam"), 264)
                .name("god_wrath_beam")
                .tracker(1024, 1, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityNuclearStrike.class)
                .id(new ResourceLocation(Kanake.MODID, "nuclear_strike"), 265)
                .name("nuclear_strike")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityHeavenStrike.class)
                .id(new ResourceLocation(Kanake.MODID, "heaven_strike"), 266)
                .name("heaven_strike")
                .tracker(1024, 3, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntitySuperBlackHole.class)
                .id(new ResourceLocation(Kanake.MODID, "super_black_hole"), 267)
                .name("super_black_hole")
                // Both sides derive the radius independently, so there is no
                // dynamic state to sync. The ritual is stationary; a slow
                // tracker interval is enough for spawn/removal tracking.
                .tracker(1024, 20, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityStar.class)
                .id(new ResourceLocation(Kanake.MODID, "star"), 268)
                .name("star")
                // Temperature and animation are computed locally from the
                // client entity age, so no per-tick state packets are needed.
                .tracker(1024, 20, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityWideLightningStrike.class)
                .id(new ResourceLocation(Kanake.MODID, "wide_lightning"), 269)
                .name("wide_lightning")
                // The array and central bolt are driven by the entity age on
                // both sides. Chain links are separate, short-lived entities.
                .tracker(1024, 20, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityWideLightningBolt.class)
                .id(new ResourceLocation(Kanake.MODID, "wide_lightning_bolt"), 270)
                .name("wide_lightning_bolt")
                // Endpoint and seed are included in the spawn packet. The
                // entity lives for twelve ticks and never changes state.
                .tracker(512, 20, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityAltarCoreItem.class)
                .id(new ResourceLocation(Kanake.MODID, "altar_core_item"), 271)
                .name("altar_core_item")
                .tracker(128, 10, true)
                .build()
        );
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityNatureHalo.class)
                .id(new ResourceLocation(Kanake.MODID, "nature_halo"), 272)
                .name("nature_halo")
                .tracker(128, 5, true)
                .build()
        );
    }
}

