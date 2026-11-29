package dev.itemlock.client

import dev.itemlock.ItemLockMode
import dev.itemlock.ItemLockRules
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

/**
 * The creative inventory manipulates slots client-side and only reports results to the server, so the lock has
 * to be enforced in the screen itself. Bedrock applies item_lock in creative mode as well.
 */
object CreativeLockGuard {
	private const val OUTSIDE_WINDOW = -999

	/** @return true if the click was blocked or fully handled here. */
	fun beforeSlotClicked(
		screen: CreativeModeInventoryScreen,
		destroySlot: Slot?,
		slot: Slot?,
		slotId: Int,
		button: Int,
		input: ContainerInput,
	): Boolean {
		val minecraft = Minecraft.getInstance()
		val player = minecraft.player ?: return false
		val violation = findViolation(screen, destroySlot, slot, slotId, button, input, player)
		if (violation != null) {
			LockNotification.show(violation)
			return true
		}
		// Shift-clicking the destroy slot clears the whole inventory; keep the locked stacks.
		if (slot != null && slot === destroySlot && input == ContainerInput.QUICK_MOVE && hasLockedItems(player)) {
			clearInventoryKeepingLocked(minecraft, player)
			return true
		}
		return false
	}

	private fun findViolation(
		screen: CreativeModeInventoryScreen,
		destroySlot: Slot?,
		slot: Slot?,
		slotId: Int,
		button: Int,
		input: ContainerInput,
		player: LocalPlayer,
	): ItemLockMode? {
		val carried = screen.getMenu().carried
		val carriedLock = ItemLockRules.modeOf(carried)
		val inventoryTab = screen.isInventoryOpen
		val throwing = input == ContainerInput.THROW || (slotId == OUTSIDE_WINDOW && input == ContainerInput.PICKUP)

		if (slot == null) {
			// Throwing the cursor stack out of the window.
			if (carriedLock != null && (throwing || slotId == OUTSIDE_WINDOW) && input != ContainerInput.QUICK_CRAFT) return carriedLock
			return if (inventoryTab) ItemLockRules.findClickViolation(player.inventoryMenu, slotId, button, input, player) else null
		}

		// Any click on the destroy slot deletes the cursor stack (shift-click instead clears the inventory, see above).
		if (slot === destroySlot) return if (input == ContainerInput.QUICK_MOVE) null else carriedLock

		val item = slot.item
		if (throwing) return ItemLockRules.modeOf(item)

		if (slot.container !is Inventory) {
			// Clicking an item palette slot replaces or shrinks the cursor stack.
			if (carriedLock != null && (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE)) return carriedLock
			// A number key over a palette item overwrites that hotbar slot.
			if (!inventoryTab && input == ContainerInput.SWAP) return ItemLockRules.modeOf(player.inventory.getItem(button))
		}

		if (inventoryTab) {
			// The inventory tab forwards to the real inventory menu (slot indices are identical).
			return ItemLockRules.findClickViolation(player.inventoryMenu, slot.index, button, input, player)
		}
		if (slot.container is Inventory) {
			// In item tabs, shift-clicking a hotbar slot deletes the stack.
			if (input == ContainerInput.QUICK_MOVE) return ItemLockRules.modeOf(item)
			return ItemLockRules.findClickViolation(screen.getMenu(), slot.index, button, input, player)
		}
		return null
	}

	/** Closing the creative inventory with a locked stack on the cursor would lose it; put it back. */
	fun returnCarriedOnClose(screen: CreativeModeInventoryScreen) {
		val minecraft = Minecraft.getInstance()
		val player = minecraft.player ?: return
		val menu = screen.getMenu()
		val carried = menu.carried
		if (!ItemLockRules.isLocked(carried)) return
		val inventory = player.inventory
		val free = inventory.freeSlot
		if (free == -1) return
		inventory.setItem(free, carried.copy())
		menu.carried = ItemStack.EMPTY
		minecraft.gameMode?.handleCreativeModeItemAdd(inventory.getItem(free), toMenuSlot(free))
	}

	/** Loading a saved hotbar (X + number) must not replace locked hotbar stacks. */
	fun loadHotbarKeepingLocked(minecraft: Minecraft, index: Int): Boolean {
		val player = minecraft.player ?: return false
		val inventory = player.inventory
		if (!ItemLockRules.hotbarHasLocked(inventory)) return false

		val saved = minecraft.hotbarManager.get(index).load(player.level().registryAccess())
		for (i in 0 until Inventory.getSelectionSize()) {
			if (ItemLockRules.isLocked(inventory.getItem(i))) continue
			val stack = saved[i]
			inventory.setItem(i, stack)
			minecraft.gameMode?.handleCreativeModeItemAdd(stack, toMenuSlot(i))
		}
		player.inventoryMenu.broadcastChanges()
		return true
	}

	private fun hasLockedItems(player: LocalPlayer): Boolean {
		for (slot in player.inventoryMenu.slots) {
			if (ItemLockRules.isLocked(slot.item)) return true
		}
		return false
	}

	private fun clearInventoryKeepingLocked(minecraft: Minecraft, player: LocalPlayer) {
		val slots = player.inventoryMenu.slots
		for (i in slots.indices) {
			if (ItemLockRules.isLocked(slots[i].item)) continue
			slots[i].set(ItemStack.EMPTY)
			minecraft.gameMode?.handleCreativeModeItemAdd(ItemStack.EMPTY, i)
		}
	}

	/** Inventory index (hotbar 0-8, main 9-35) to InventoryMenu slot index. */
	private fun toMenuSlot(inventorySlot: Int): Int = if (inventorySlot < 9) inventorySlot + 36 else inventorySlot
}
