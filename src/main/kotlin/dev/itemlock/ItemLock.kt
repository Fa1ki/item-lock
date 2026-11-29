package dev.itemlock

import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.gamerule.v1.GameRuleEvents
import net.fabricmc.fabric.api.item.v1.ItemComponentTooltipProviderRegistry
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.resources.Identifier
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer

/**
 * Bedrock Edition's `minecraft:item_lock` and `minecraft:keep_on_death` for Java Edition, as data components:
 *
 * * `/give @p minecraft:stone[itemlock:item_lock="lock_in_inventory"]`
 * * `/give @p minecraft:diamond_sword[itemlock:keep_on_death={}]`
 */
object ItemLock : ModInitializer {
	const val MOD_ID: String = "itemlock"

	@JvmStatic
	fun id(path: String): Identifier = Identifier.fromNamespaceAndPath(MOD_ID, path)

	override fun onInitialize() {
		ItemLockComponents.init()
		ItemLockGameRules.init()

		// The tooltip lines sit at the bottom of the component tooltips, like Bedrock's hover text:
		// first the lock lines, then "This item is not lost on death".
		ItemComponentTooltipProviderRegistry.addLast(ItemLockComponents.ITEM_LOCK)
		ItemComponentTooltipProviderRegistry.addLast(ItemLockComponents.KEEP_ON_DEATH) { KeepOnDeath }

		PayloadTypeRegistry.clientboundPlay().register(ShowTagsPayload.TYPE, ShowTagsPayload.CODEC)

		ServerPlayConnectionEvents.JOIN.register { handler, _, server ->
			syncShowTags(handler.player, server.gameRules.get(ItemLockGameRules.SHOW_TAGS))
		}
		GameRuleEvents.changeCallback(ItemLockGameRules.SHOW_TAGS).register { value, server ->
			broadcastShowTags(server, value)
		}
	}

	private fun broadcastShowTags(server: MinecraftServer, value: Boolean) {
		for (player in server.playerList.players) {
			syncShowTags(player, value)
		}
	}

	private fun syncShowTags(player: ServerPlayer, value: Boolean) {
		if (ServerPlayNetworking.canSend(player, ShowTagsPayload.TYPE)) {
			ServerPlayNetworking.send(player, ShowTagsPayload(value))
		}
	}
}
