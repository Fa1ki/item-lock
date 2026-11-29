package dev.itemlock.mixin

import dev.itemlock.ItemLockRules
import dev.itemlock.KeepOnDeath
import net.minecraft.server.level.ServerPlayer
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(ServerPlayer::class)
abstract class ServerPlayerMixin {
	/** The drop key (Q / Ctrl+Q) outside of a menu. */
	@Inject(method = ["drop(Z)V"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_guardDropKey(all: Boolean, ci: CallbackInfo) {
		val player = (this as Any) as ServerPlayer
		if (ItemLockRules.isLocked(player.inventory.selectedItem)) {
			ItemLockRules.resyncSlot(player, player.inventory.selectedSlot)
			ci.cancel()
		}
	}

	/** Runs before the player is saved, so a locked cursor stack ends up in the saved inventory, not on the ground. */
	@Inject(method = ["disconnect"], at = [At("HEAD")])
	private fun itemlock_stashLockedCarried(ci: CallbackInfo) {
		ItemLockRules.stashLockedCarried((this as Any) as ServerPlayer)
	}

	/** The respawned player (this) gets the dead player's keep_on_death stacks back, in the same slots. */
	@Inject(method = ["restoreFrom"], at = [At("TAIL")])
	private fun itemlock_restoreKeptItems(oldPlayer: ServerPlayer, restoreAll: Boolean, ci: CallbackInfo) {
		KeepOnDeath.restoreAfterRespawn(oldPlayer, (this as Any) as ServerPlayer)
	}
}
