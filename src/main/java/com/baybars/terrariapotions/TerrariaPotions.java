package com.baybars.terrariapotions;

import com.baybars.terrariapotions.config.Config;
import com.baybars.terrariapotions.teleportation.TeleportationPotionItem;
import com.baybars.terrariapotions.wormhole.WormholeManager;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TerrariaPotions implements ModInitializer {
	public static final String MOD_ID = "terrariapotions";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Config.load();
		ModItems.initialize();
		ModLootTables.initialize();

		CommonPotion.initialize();
		TeleportationPotionItem.initialize();
		WormholeManager.initialize();
	}
}