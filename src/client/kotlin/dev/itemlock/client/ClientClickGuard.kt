package dev.itemlock.client

import dev.itemlock.ItemLockRules
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.item.ItemStack

/** Client side of the container rules: refuse before anything is predicted or sent, and show Bedrock's warning. */
object ClientClickGuard {
	fun blockContainerInput(containerId: Int, slotNum: Int, buttonNum: Int, input: ContainerInput, player: Player): Boolean {
		val menu = player.containerMenu
		if (containerId != menu.containerId) return false
		val violation = ItemLockRules.findClickViolation(menu, slotNum, buttonNum, input, player) ?: return false
		LockNotification.show(violation)
		return true
	}

	/** Shift-clicking a lock_in_inventory stack in a chest-like menu may legitimately end up moving nothing. */
	fun watchQuickMove(menu: AbstractContainerMenu, slotNum: Int, input: ContainerInput): ItemStack? {
		if (input != ContainerInput.QUICK_MOVE || menu is InventoryMenu) return null
		if (slotNum < 0 || slotNum >= menu.slots.size) return null
		val stack = menu.slots[slotNum].item
		return if (ItemLockRules.isLocked(stack)) stack.copy() else null
	}

	fun afterQuickMove(menu: AbstractContainerMenu, slotNum: Int, before: ItemStack) {
		if (ItemStack.matches(before, menu.slots[slotNum].item)) {
			val mode = ItemLockRules.modeOf(before) ?: return
			LockNotification.show(mode)
		}
	}
}
