package com.baybars.terrariapotions.client;

import net.fabricmc.api.ClientModInitializer;

public class TerrariaPotionsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		WormholeClientState.initialize();
	}
}