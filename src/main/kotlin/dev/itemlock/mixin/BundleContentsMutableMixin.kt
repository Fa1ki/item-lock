package dev.itemlock.mixin

import dev.itemlock.ItemLockRules
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.BundleContents
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

/** "Can't be placed in a bundle" (Bedrock wiki), for both bundle click directions. */
@Mixin(BundleContents.Mutable::class)
abstract class BundleContentsMutableMixin {
	@Inject(method = ["tryInsert"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_rejectLocked(stack: ItemStack, cir: CallbackInfoReturnable<Int>) {
		if (ItemLockRules.isLocked(stack)) cir.returnValue = 0
	}

	@Inject(method = ["tryTransfer"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_rejectLockedSlot(slot: Slot, player: Player, cir: CallbackInfoReturnable<Int>) {
		if (ItemLockRules.isLocked(slot.item)) cir.returnValue = 0
	}
}
