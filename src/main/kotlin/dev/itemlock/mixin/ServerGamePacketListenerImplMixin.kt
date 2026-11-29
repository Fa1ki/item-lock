package dev.itemlock.mixin

import dev.itemlock.ItemLockRules
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket
import net.minecraft.server.network.ServerGamePacketListenerImpl
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(ServerGamePacketListenerImpl::class)
abstract class ServerGamePacketListenerImplMixin {
	/** The swap-offhand key (F) outside of a menu. Injected after the main-thread hand-off. */
	@Inject(
		method = ["handlePlayerAction"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket;getAction()Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket\$Action;",
		)],
		cancellable = true,
	)
	private fun itemlock_guardOffhandSwap(packet: ServerboundPlayerActionPacket, ci: CallbackInfo) {
		if (packet.action != ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND) return
		val player = ((this as Any) as ServerGamePacketListenerImpl).player
		if (ItemLockRules.isLockedInSlot(player.mainHandItem) || ItemLockRules.isLockedInSlot(player.offhandItem)) {
			ItemLockRules.resyncHands(player)
			ci.cancel()
		}
	}

	@Inject(
		method = ["handleSetCreativeModeSlot"],
		at = [At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;hasInfiniteMaterials()Z")],
		cancellable = true,
	)
	private fun itemlock_guardCreativeSlot(packet: ServerboundSetCreativeModeSlotPacket, ci: CallbackInfo) {
		val player = ((this as Any) as ServerGamePacketListenerImpl).player
		if (!ItemLockRules.allowCreativeSlotChange(player, packet.slotNum().toInt(), packet.itemStack())) ci.cancel()
	}
}
