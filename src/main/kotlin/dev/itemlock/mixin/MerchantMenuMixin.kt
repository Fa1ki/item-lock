package dev.itemlock.mixin

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import dev.itemlock.ItemLockRules
import net.minecraft.world.inventory.MerchantMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.trading.ItemCost
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

/** Selecting a trade auto-fills the payment slots straight from the inventory; skip locked stacks. */
@Mixin(MerchantMenu::class)
abstract class MerchantMenuMixin {
	@WrapOperation(
		method = ["moveFromInventoryToPaymentSlot"],
		at = [At(value = "INVOKE", target = "Lnet/minecraft/world/item/trading/ItemCost;test(Lnet/minecraft/world/item/ItemStack;)Z")],
	)
	private fun itemlock_skipLockedPayment(cost: ItemCost, stack: ItemStack, original: Operation<Boolean>): Boolean =
		!ItemLockRules.isLocked(stack) && original.call(cost, stack)
}
