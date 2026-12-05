package com.xyazh.kanake.proxy;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.blocks.praisealtar.PraiseAltarStructure;
import com.xyazh.kanake.entity.EntityNatureHalo;
import com.xyazh.kanake.entity.EntityTreeMan;
import com.xyazh.kanake.particle.ClientParticles;
import com.xyazh.kanake.particle.simple.particles.ManaFlowMoteParticle;
import com.xyazh.kanake.particle.simple.particles.NatureHaloParticle;
import com.xyazh.kanake.particle.simple.particles.PraiseAltarBeamParticle;
import com.xyazh.kanake.particle.simple.particles.PraiseAltarLightParticle;
import com.xyazh.kanake.particle.simple.particles.TreeManMagicCircleParticle;
import com.xyazh.kanake.render.ScrollItemStackRenderer;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.model.ModelLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ClientProxy extends ProxyBase {
    public static final List<KeyBinding> KEY_BINDINGS = new ArrayList<KeyBinding>();


	public boolean isServer()
	{
		return false;
	}

	public void registerItemRenderer(Item item, int meta, String id)
	{
		ModelLoader.setCustomModelResourceLocation(item, meta, new ModelResourceLocation(Objects.requireNonNull(item.getRegistryName()), id));
	}

	public void registerItemRenderer(Item item, String name, int meta)
	{
		ModelResourceLocation resourceLocation = new ModelResourceLocation(String.format("%s:%s", Kanake.MODID, name), "inventory");
		ModelLoader.setCustomModelResourceLocation(item, meta, resourceLocation);
	}

	@Override
	public void registerParticles() {
		ClientParticles.register();
	}

	@Override
	public void registerItemStackRenderers() {
		ScrollItemStackRenderer.registerAll();
	}

	@Override
	public void spawnManaFlowParticle(World world, double x, double y, double z,
									  double targetX, double targetY, double targetZ,
									  int color, float scale) {
		new ManaFlowMoteParticle(world, x, y, z, targetX, targetY, targetZ, color, scale);
	}

	@Override
	public void spawnPraiseAltarConsumeEffect(World world, BlockPos corePos,
											  List<ItemStack> items) {
		if (world == null || corePos == null) {
			return;
		}
		List<ItemStack> effectItems = items == null ? new ArrayList<>() : items;
		for (int i = 0; i < PraiseAltarStructure.PEDESTALS.length; ++i) {
			BlockPos offset = PraiseAltarStructure.PEDESTALS[i];
			double x = corePos.getX() + offset.getX() + 0.5D;
			double y = corePos.getY() + offset.getY() + 0.35D;
			double z = corePos.getZ() + offset.getZ() + 0.5D;
			ItemStack stack = i < effectItems.size()
					? effectItems.get(i) : ItemStack.EMPTY;
			if (!stack.isEmpty()) {
				world.spawnParticle(EnumParticleTypes.ITEM_CRACK,
						x, y, z,
						(world.rand.nextDouble() - 0.5D) * 0.08D,
						0.08D + world.rand.nextDouble() * 0.08D,
						(world.rand.nextDouble() - 0.5D) * 0.08D,
						Item.getIdFromItem(stack.getItem()), stack.getMetadata());
			}
			new PraiseAltarLightParticle(world, x, y, z, 1.5D, 0.035D,
					0.95F, 0.55F, 1.0F, 0.035F,
					24 + world.rand.nextInt(16));
			new PraiseAltarLightParticle(world, x, y, z, 1.0D, 0.025D,
					1.0F, 0.82F, 0.42F, 0.022F,
					18 + world.rand.nextInt(12));
		}
	}

	@Override
	public void spawnPraiseAltarSummonEffect(World world, BlockPos corePos) {
		if (world == null || corePos == null) {
			return;
		}
		double x = corePos.getX() + 0.5D;
		double y = corePos.getY() + 0.8D;
		double z = corePos.getZ() + 0.5D;
		double topY = world.getHeight();
		new PraiseAltarBeamParticle(world, x, y, z, topY, 0.16F,
				0.98F, 0.78F, 1.0F, 42);
		for (int i = 0; i < 8; ++i) {
			double angle = i * Math.PI / 4.0D;
			double radius = 0.45D + world.rand.nextDouble() * 0.35D;
			new PraiseAltarLightParticle(world,
					x + Math.cos(angle) * radius, y,
					z + Math.sin(angle) * radius,
					2.2D, 0.045D,
					0.85F, 0.55F, 1.0F, 0.035F,
					30 + world.rand.nextInt(14));
		}
	}

	@Override
	public void spawnTreeManMagicCircle(World world, EntityTreeMan tree) {
		if (world != null && tree != null) {
			new TreeManMagicCircleParticle(world, tree);
		}
	}

	@Override
	public void spawnNatureHaloParticle(World world, EntityNatureHalo halo) {
		if (world != null && halo != null) {
			new NatureHaloParticle(world, halo);
		}
	}


}
