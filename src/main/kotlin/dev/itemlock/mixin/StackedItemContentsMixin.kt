package dev.itemlock.mixin

import dev.itemlock.ItemLockRules
import net.minecraft.world.entity.player.StackedItemContents
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

/** Locked items are not counted as available ingredients by the recipe book (client display and server fill). */
@Mixin(StackedItemContents::class)
abstract class StackedItemContentsMixin {
	@Inject(method = ["accountSimpleStack"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_skipLocked(stack: ItemStack, ci: CallbackInfo) {
		if (ItemLockRules.isLocked(stack)) ci.cancel()
	}
}
