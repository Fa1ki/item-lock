package dev.itemlock.mixin

import dev.itemlock.ItemLockRules
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

/** Base-class checks, used by safeInsert/tryRemove/bundles and every slot type that doesn't override these. */
@Mixin(Slot::class)
abstract class SlotMixin {
	@Inject(method = ["mayPlace"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_mayPlace(stack: ItemStack, cir: CallbackInfoReturnable<Boolean>) {
		if (!ItemLockRules.mayPlaceInto((this as Any) as Slot, stack)) cir.returnValue = false
	}

	@Inject(method = ["mayPickup"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_mayPickup(player: Player, cir: CallbackInfoReturnable<Boolean>) {
		if (!ItemLockRules.mayPickupFrom((this as Any) as Slot)) cir.returnValue = false
	}
}
