package dev.itemlock.mixin

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import dev.itemlock.ItemLockRules
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

// Kotlin mixin rules used throughout this package: abstract class, private handlers, no lambdas, no `when` on
// enums and no companion objects, so the compiler never emits helper classes inside the mixin package.
@Mixin(AbstractContainerMenu::class)
abstract class AbstractContainerMenuMixin {
	/**
	 * Every container click (both the client-side prediction and the authoritative server click) passes through
	 * here. Forbidden clicks are dropped; allowed clicks are verified afterwards and rolled back if a locked item
	 * still managed to leave the inventory (e.g. through a modded menu's quickMoveStack).
	 */
	@WrapOperation(
		method = ["clicked"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;doClick(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V",
		)],
	)
	private fun itemlock_guardClick(
		menu: AbstractContainerMenu,
		slotIndex: Int,
		buttonNum: Int,
		input: ContainerInput,
		player: Player,
		original: Operation<Void>,
	) {
		if (ItemLockRules.findClickViolation(menu, slotIndex, buttonNum, input, player) != null) return

		val snapshot = ItemLockRules.snapshot(menu, player)
		original.call(menu, slotIndex, buttonNum, input, player)
		if (snapshot != null && ItemLockRules.isViolated(snapshot, menu, player)) {
			ItemLockRules.restore(snapshot, menu, player)
		}
	}

	/** Covers Slot subclasses that override mayPlace without calling super (furnace fuel, armor, anvil...). */
	@WrapOperation(
		method = ["doClick", "moveItemStackTo"],
		at = [At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;mayPlace(Lnet/minecraft/world/item/ItemStack;)Z")],
	)
	private fun itemlock_restrictPlace(slot: Slot, stack: ItemStack, original: Operation<Boolean>): Boolean =
		ItemLockRules.mayPlaceInto(slot, stack) && original.call(slot, stack)

	@WrapOperation(
		method = ["doClick"],
		at = [At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;mayPickup(Lnet/minecraft/world/entity/player/Player;)Z")],
	)
	private fun itemlock_restrictPickup(slot: Slot, player: Player, original: Operation<Boolean>): Boolean =
		ItemLockRules.mayPickupFrom(slot) && original.call(slot, player)

	/**
	 * Closing a menu while holding a locked stack (or with one in its grid): put it back instead of dropping it.
	 * A dead player's menu is closed on respawn; then the stack drops as usual, since a lock doesn't survive death
	 * (and Bedrock drops cursor stacks on death even with keep_on_death).
	 */
	@WrapOperation(
		method = ["removed", "clearContainer"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;dropOrPlaceInInventory(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
		)],
	)
	private fun itemlock_keepLockedCarried(player: Player, carried: ItemStack, original: Operation<Void>) {
		if (ItemLockRules.isLocked(carried) && !player.isDeadOrDying) {
			ItemLockRules.returnToInventory(player, carried)
		} else {
			original.call(player, carried)
		}
	}
}
