package dev.itemlock.mixin

import com.llamalad7.mixinextras.injector.ModifyReturnValue
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import dev.itemlock.ItemLockRules
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(Inventory::class)
abstract class InventoryMixin {
	/** Pick block picks a hotbar slot to overwrite; never choose one that holds a locked stack. */
	@ModifyReturnValue(method = ["getSuitableHotbarSlot"], at = [At("RETURN")])
	private fun itemlock_avoidLockedHotbarSlot(original: Int): Int =
		ItemLockRules.adjustSuitableHotbarSlot((this as Any) as Inventory, original)

	@Inject(method = ["pickSlot"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_guardPickSlot(slot: Int, ci: CallbackInfo) {
		if (!ItemLockRules.canPickSlot((this as Any) as Inventory, slot)) ci.cancel()
	}

	@Inject(method = ["addAndPickItem"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_guardAddAndPick(stack: ItemStack, ci: CallbackInfo) {
		if (!ItemLockRules.canAddAndPick((this as Any) as Inventory)) ci.cancel()
	}

	/** The recipe book must not pull locked ingredients into the crafting grid ("can't be crafted with"). */
	@WrapOperation(
		method = ["findSlotMatchingCraftingIngredient"],
		at = [At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;isUsableForCrafting(Lnet/minecraft/world/item/ItemStack;)Z")],
	)
	private fun itemlock_excludeLockedIngredients(stack: ItemStack, original: Operation<Boolean>): Boolean =
		!ItemLockRules.isLocked(stack) && original.call(stack)
}
