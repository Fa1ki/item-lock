package dev.itemlock.client.mixin

import dev.itemlock.client.CreativeLockGuard
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.Slot
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.gen.Accessor
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(CreativeModeInventoryScreen::class)
interface CreativeModeInventoryScreenAccessor {
	@Accessor("destroyItemSlot")
	fun itemlockGetDestroyItemSlot(): Slot?
}

@Mixin(CreativeModeInventoryScreen::class)
abstract class CreativeModeInventoryScreenMixin {
	@Inject(method = ["slotClicked"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_guardCreativeClick(slot: Slot?, slotId: Int, buttonNum: Int, input: ContainerInput, ci: CallbackInfo) {
		val screen = (this as Any) as CreativeModeInventoryScreen
		val destroySlot = ((this as Any) as CreativeModeInventoryScreenAccessor).itemlockGetDestroyItemSlot()
		if (CreativeLockGuard.beforeSlotClicked(screen, destroySlot, slot, slotId, buttonNum, input)) ci.cancel()
	}

	@Inject(method = ["removed"], at = [At("HEAD")])
	private fun itemlock_returnLockedCarried(ci: CallbackInfo) {
		CreativeLockGuard.returnCarriedOnClose((this as Any) as CreativeModeInventoryScreen)
	}
}
