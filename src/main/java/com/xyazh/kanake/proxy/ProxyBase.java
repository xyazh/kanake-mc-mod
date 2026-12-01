package com.xyazh.kanake.proxy;

import net.minecraft.item.Item;
import net.minecraft.world.World;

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
}
