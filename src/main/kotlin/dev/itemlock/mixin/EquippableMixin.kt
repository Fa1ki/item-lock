package dev.itemlock.mixin

import dev.itemlock.ItemLockRules
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.equipment.Equippable
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Mixin(Equippable::class)
abstract class EquippableMixin {
	/**
	 * Right-click equipping swaps the hand and the armor slot. That is a move, so it is refused when either side
	 * is lock_in_slot. lock_in_inventory armor may be equipped (it stays in the inventory).
	 */
	@Inject(method = ["swapWithEquipmentSlot"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_guardArmorSwap(inHand: ItemStack, player: Player, cir: CallbackInfoReturnable<InteractionResult>) {
		val slot = ((this as Any) as Equippable).slot()
		if (!ItemLockRules.canSwapWithEquipment(player, inHand, player.getItemBySlot(slot))) {
			cir.returnValue = InteractionResult.FAIL
		}
	}

	/** Saddles, harnesses and other "equip on interact" items would be handed to the mob. */
	@Inject(method = ["equipOnTarget"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_guardEquipOnMob(
		player: Player,
		target: LivingEntity,
		stack: ItemStack,
		cir: CallbackInfoReturnable<InteractionResult>,
	) {
		if (ItemLockRules.isLocked(stack)) cir.returnValue = InteractionResult.PASS
	}
}
