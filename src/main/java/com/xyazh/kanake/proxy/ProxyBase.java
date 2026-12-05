package com.xyazh.kanake.proxy;

import com.xyazh.kanake.entity.EntityNatureHalo;
import com.xyazh.kanake.entity.EntityTreeMan;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

public class ProxyBase {
	public boolean isServer()
	{
		return false;
	}

	public void registerItemRenderer(Item item, int meta, String id) {
		//Ignored
	}

	public void registerItemRenderer(Item item, String name, int meta) {
		//Ignored
	}

	public void registerParticles() {
		//Ignored on the server
	}

	public void registerItemStackRenderers() {
		//Ignored on the server
	}

	/**
	 * Client-only mana-link mote. Kept on the proxy so common TileEntity code
	 * never references a client-only particle class.
	 */
	public void spawnManaFlowParticle(World world, double x, double y, double z,
									  double targetX, double targetY, double targetZ,
									  int color, float scale) {
		//Ignored on the server
	}

	/**
	 * Client-only praise altar effects. These are kept behind the proxy so the
	 * common tile never links against client particle classes.
	 */
	public void spawnPraiseAltarConsumeEffect(World world, BlockPos corePos,
											 List<ItemStack> items) {
		//Ignored on the server
	}

	public void spawnPraiseAltarSummonEffect(World world, BlockPos corePos) {
		//Ignored on the server
	}

	public void spawnTreeManMagicCircle(World world, EntityTreeMan tree) {
		//Ignored on the server
	}

	public void spawnNatureHaloParticle(World world, EntityNatureHalo halo) {
		//Ignored on the server
	}
}
