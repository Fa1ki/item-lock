package dev.itemlock

import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.BlockTags
import net.minecraft.util.Prediction
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import kotlin.math.min

/**
 * All item lock decisions live here; the mixins only call into this object.
 *
 * Bedrock semantics being reproduced:
 * * `lock_in_slot`: the stack can't be taken out of, swapped out of or replaced in its slot, can't be dropped,
 *   destroyed, crafted with, put in a bundle or handed to a block/entity. It can still be used (placed, eaten,
 *   thrown, worn) where it is.
 * * `lock_in_inventory`: like the above, except that it may move freely between the player's own slots
 *   (hotbar, main inventory, armor, offhand and the cursor).
 * * Neither mode keeps the item on death; locked items drop like everything else unless `keepInventory` is on.
 */
object ItemLockRules {
	private const val OUTSIDE_WINDOW = -999

	@JvmStatic
	fun modeOf(stack: ItemStack): ItemLockMode? = if (stack.isEmpty) null else stack.get(ItemLockComponents.ITEM_LOCK)

	@JvmStatic
	fun isLocked(stack: ItemStack): Boolean = modeOf(stack) != null

	@JvmStatic
	fun isLockedInSlot(stack: ItemStack): Boolean = modeOf(stack) == ItemLockMode.LOCK_IN_SLOT

	/** A slot that is backed by a player inventory (hotbar, main inventory, armor, offhand). */
	@JvmStatic
	fun isPlayerInventorySlot(slot: Slot): Boolean = slot.container is Inventory

	/** Locked items may only ever be placed into slots of the player's own inventory. */
	@JvmStatic
	fun mayPlaceInto(slot: Slot, stack: ItemStack): Boolean = !isLocked(stack) || isPlayerInventorySlot(slot)

	/** A `lock_in_slot` stack never leaves its slot through the UI. */
	@JvmStatic
	fun mayPickupFrom(slot: Slot): Boolean = !isLockedInSlot(slot.item)

	// ------------------------------------------------------------------------------------------------------------
	// Container clicks
	// ------------------------------------------------------------------------------------------------------------

	/**
	 * Checks a container click before it is performed.
	 *
	 * @return the lock that forbids the click (used for Bedrock's warning popup), or `null` if it may proceed.
	 */
	@JvmStatic
	fun findClickViolation(
		menu: AbstractContainerMenu,
		slotIndex: Int,
		button: Int,
		input: ContainerInput,
		player: Player,
	): ItemLockMode? = when (input) {
		ContainerInput.PICKUP, ContainerInput.QUICK_MOVE -> checkPickup(menu, slotIndex, button, input)
		ContainerInput.SWAP -> checkSwap(menu, slotIndex, button, player)
		ContainerInput.THROW -> checkThrow(menu, slotIndex)
		ContainerInput.PICKUP_ALL -> modeOf(menu.carried)?.takeIf { it == ItemLockMode.LOCK_IN_SLOT }
		ContainerInput.CLONE, ContainerInput.QUICK_CRAFT -> null
	}

	private fun checkPickup(menu: AbstractContainerMenu, slotIndex: Int, button: Int, input: ContainerInput): ItemLockMode? {
		if (button != 0 && button != 1) return null
		val carried = menu.carried
		val carriedLock = modeOf(carried)
		// Clicking outside the window drops the cursor stack.
		if (slotIndex == OUTSIDE_WINDOW) return carriedLock
		val slot = slotAt(menu, slotIndex) ?: return null
		val item = slot.item
		val itemLock = modeOf(item)

		if (itemLock == ItemLockMode.LOCK_IN_SLOT) return itemLock
		// A lock_in_inventory stack may be shift-clicked; mayPlaceInto() keeps it out of foreign slots.
		if (input == ContainerInput.QUICK_MOVE) return null
		// Putting a locked cursor stack into (or swapping it with) a container slot.
		if (carriedLock != null && !isPlayerInventorySlot(slot)) return carriedLock
		if (button == 0) {
			// Bundles insert on a primary click, in both directions.
			if (itemLock != null && carried.has(DataComponents.BUNDLE_CONTENTS)) return itemLock
			if (carriedLock != null && item.has(DataComponents.BUNDLE_CONTENTS)) return carriedLock
		}
		return null
	}

	private fun checkSwap(menu: AbstractContainerMenu, slotIndex: Int, button: Int, player: Player): ItemLockMode? {
		if (button !in 0..8 && button != Inventory.SLOT_OFFHAND) return null
		val target = slotAt(menu, slotIndex) ?: return null
		val inventory = player.inventory
		// Swapping a slot with itself changes nothing.
		if (target.container === inventory && target.containerSlot == button) return null

		val source = inventory.getItem(button)
		val sourceLock = modeOf(source)
		val targetItem = target.item
		val targetLock = modeOf(targetItem)

		if (sourceLock == ItemLockMode.LOCK_IN_SLOT) return sourceLock
		if (targetLock == ItemLockMode.LOCK_IN_SLOT) return targetLock
		if (sourceLock != null && !isPlayerInventorySlot(target)) return sourceLock
		// Vanilla drops the displaced stack if it can't be put back (oversized source stack + full inventory).
		if (targetLock != null && !source.isEmpty && source.count > target.getMaxStackSize(source) &&
			!hasRoomFor(inventory, targetItem)
		) {
			return targetLock
		}
		return null
	}

	private fun checkThrow(menu: AbstractContainerMenu, slotIndex: Int): ItemLockMode? {
		if (!menu.carried.isEmpty) return null
		return modeOf(slotAt(menu, slotIndex)?.item ?: return null)
	}

	private fun slotAt(menu: AbstractContainerMenu, slotIndex: Int): Slot? =
		if (slotIndex >= 0 && slotIndex < menu.slots.size) menu.slots[slotIndex] else null

	private fun hasRoomFor(inventory: Inventory, stack: ItemStack): Boolean =
		inventory.getSlotWithRemainingSpace(stack) != -1 || inventory.freeSlot != -1

	// ------------------------------------------------------------------------------------------------------------
	// Safety net: whatever a menu does in quickMoveStack/clicked (modded menus included), locked items must not
	// leave the player's inventory and lock_in_slot stacks must stay put. Otherwise the click is rolled back.
	// ------------------------------------------------------------------------------------------------------------

	class ClickSnapshot internal constructor(
		internal val inventory: List<ItemStack>,
		internal val menuSlots: List<ItemStack>,
		internal val carried: ItemStack,
		internal val lockedCount: Int,
		internal val pinned: Map<Int, ItemStack>,
	)

	@JvmStatic
	fun snapshot(menu: AbstractContainerMenu, player: Player): ClickSnapshot? {
		val inventory = player.inventory
		if (!involvesLockedItems(menu, inventory)) return null

		val inventoryCopy = ArrayList<ItemStack>(inventory.containerSize)
		val pinned = HashMap<Int, ItemStack>()
		for (i in 0 until inventory.containerSize) {
			val stack = inventory.getItem(i)
			inventoryCopy.add(stack.copy())
			if (isLockedInSlot(stack)) pinned[i] = stack.copy()
		}
		val menuCopy = ArrayList<ItemStack>(menu.slots.size)
		for (slot in menu.slots) menuCopy.add(slot.item.copy())
		return ClickSnapshot(inventoryCopy, menuCopy, menu.carried.copy(), countLocked(inventory, menu.carried), pinned)
	}

	@JvmStatic
	fun isViolated(snapshot: ClickSnapshot, menu: AbstractContainerMenu, player: Player): Boolean {
		val inventory = player.inventory
		for ((index, stack) in snapshot.pinned) {
			if (!ItemStack.matches(stack, inventory.getItem(index))) return true
		}
		return countLocked(inventory, menu.carried) < snapshot.lockedCount
	}

	@JvmStatic
	fun restore(snapshot: ClickSnapshot, menu: AbstractContainerMenu, player: Player) {
		val inventory = player.inventory
		for (i in snapshot.inventory.indices) inventory.setItem(i, snapshot.inventory[i].copy())
		val slots = menu.slots
		for (i in 0 until min(slots.size, snapshot.menuSlots.size)) {
			val slot = slots[i]
			if (slot.container !== inventory) slot.set(snapshot.menuSlots[i].copy())
		}
		menu.carried = snapshot.carried.copy()
	}

	private fun involvesLockedItems(menu: AbstractContainerMenu, inventory: Inventory): Boolean {
		if (isLocked(menu.carried)) return true
		for (i in 0 until inventory.containerSize) {
			if (isLocked(inventory.getItem(i))) return true
		}
		for (slot in menu.slots) {
			if (isLocked(slot.item)) return true
		}
		return false
	}

	private fun countLocked(inventory: Inventory, carried: ItemStack): Int {
		var count = if (isLocked(carried)) carried.count else 0
		for (i in 0 until inventory.containerSize) {
			val stack = inventory.getItem(i)
			if (isLocked(stack)) count += stack.count
		}
		return count
	}

	// ------------------------------------------------------------------------------------------------------------
	// Cursor stacks that would otherwise be dropped
	// ------------------------------------------------------------------------------------------------------------

	/**
	 * Puts a locked stack back into the player's inventory instead of dropping it. If the inventory is full, an
	 * unlocked stack is pushed out (dropped) to make room, so the locked one never ends up on the ground.
	 */
	@JvmStatic
	fun returnToInventory(player: Player, stack: ItemStack) {
		val inventory = player.inventory
		while (!stack.isEmpty) {
			var slot = inventory.getSlotWithRemainingSpace(stack)
			if (slot == -1) slot = inventory.freeSlot
			if (slot == -1) break
			val existing = inventory.getItem(slot)
			if (existing.isEmpty) {
				inventory.setItem(slot, stack.copyAndClear())
			} else {
				val moved = min(stack.count, inventory.getMaxStackSize(existing) - existing.count)
				if (moved <= 0) break
				existing.grow(moved)
				stack.shrink(moved)
			}
		}
		while (!stack.isEmpty) {
			val slot = (0 until Inventory.INVENTORY_SIZE).firstOrNull { !isLocked(inventory.getItem(it)) } ?: break
			val displaced = inventory.getItem(slot)
			inventory.setItem(slot, stack.split(min(stack.count, stack.maxStackSize)))
			player.drop(displaced, false, Prediction.SERVER_ONLY)
		}
		// Only reachable when every single slot already holds a locked stack.
		if (!stack.isEmpty) player.drop(stack, false, Prediction.SERVER_ONLY)
		inventory.setChanged()
	}

	/** Called before a player is saved on disconnect, while the cursor stack would otherwise be dropped. */
	@JvmStatic
	fun stashLockedCarried(player: ServerPlayer) {
		stashCarried(player, player.containerMenu)
		if (player.inventoryMenu !== player.containerMenu) stashCarried(player, player.inventoryMenu)
	}

	private fun stashCarried(player: ServerPlayer, menu: AbstractContainerMenu) {
		val carried = menu.carried
		if (!isLocked(carried)) return
		menu.carried = ItemStack.EMPTY
		returnToInventory(player, carried)
	}

	// ------------------------------------------------------------------------------------------------------------
	// Hotbar pick (middle click)
	// ------------------------------------------------------------------------------------------------------------

	/** Picking a block must never push a locked stack out of the hotbar (Bedrock 26.20, MCPE-152556). */
	@JvmStatic
	fun adjustSuitableHotbarSlot(inventory: Inventory, original: Int): Int {
		if (!isLocked(inventory.getItem(original))) return original
		val selected = inventory.selectedSlot
		val hotbar = Inventory.getSelectionSize()
		for (offset in 0 until hotbar) {
			val index = (selected + offset) % hotbar
			if (inventory.getItem(index).isEmpty) return index
		}
		for (offset in 0 until hotbar) {
			val index = (selected + offset) % hotbar
			val stack = inventory.getItem(index)
			if (!isLocked(stack) && !stack.isEnchanted) return index
		}
		for (offset in 0 until hotbar) {
			val index = (selected + offset) % hotbar
			if (!isLocked(inventory.getItem(index))) return index
		}
		return original
	}

	@JvmStatic
	fun canPickSlot(inventory: Inventory, sourceSlot: Int): Boolean {
		val target = inventory.suitableHotbarSlot
		return !isLockedInSlot(inventory.getItem(target)) && !isLockedInSlot(inventory.getItem(sourceSlot))
	}

	@JvmStatic
	fun canAddAndPick(inventory: Inventory): Boolean {
		val current = inventory.getItem(inventory.suitableHotbarSlot)
		if (isLockedInSlot(current)) return false
		// Without a free slot vanilla would overwrite (delete) the hotbar stack.
		return !isLocked(current) || inventory.freeSlot != -1
	}

	// ------------------------------------------------------------------------------------------------------------
	// Right-click equipping
	// ------------------------------------------------------------------------------------------------------------

	/**
	 * Right-click equipping swaps the hand with an armor slot: a move, so refused for lock_in_slot on either side.
	 * With a stacked hand item the worn piece goes to the inventory instead, and is dropped if that is full.
	 */
	@JvmStatic
	fun canSwapWithEquipment(player: Player, inHand: ItemStack, equipped: ItemStack): Boolean {
		if (isLockedInSlot(inHand) || isLockedInSlot(equipped)) return false
		if (isLocked(equipped) && inHand.count > 1 && !hasRoomFor(player.inventory, equipped)) return false
		return true
	}

	// ------------------------------------------------------------------------------------------------------------
	// Packets
	// ------------------------------------------------------------------------------------------------------------

	@JvmStatic
	fun resyncSlot(player: ServerPlayer, inventorySlot: Int) {
		player.connection.send(player.inventory.createInventoryUpdatePacket(inventorySlot))
	}

	@JvmStatic
	fun resyncHands(player: ServerPlayer) {
		resyncSlot(player, player.inventory.selectedSlot)
		resyncSlot(player, Inventory.SLOT_OFFHAND)
	}

	/**
	 * Creative mode slots are client-authoritative. The modded client enforces the lock in the creative screen;
	 * the server additionally refuses creative drops of locked items and any change to a `lock_in_slot` slot.
	 */
	@JvmStatic
	fun allowCreativeSlotChange(player: ServerPlayer, slotNum: Int, stack: ItemStack): Boolean {
		if (!player.hasInfiniteMaterials()) return true
		if (slotNum < 0) return !isLocked(stack)
		if (slotNum < 1 || slotNum > 45) return true
		val current = player.inventoryMenu.getSlot(slotNum).item
		if (isLockedInSlot(current) && !ItemStack.matches(current, stack)) {
			// Pretend the client now has `stack` so the next broadcast sends the real contents back.
			player.inventoryMenu.setRemoteSlot(slotNum, stack)
			player.inventoryMenu.broadcastChanges()
			return false
		}
		return true
	}

	// ------------------------------------------------------------------------------------------------------------
	// World interactions
	// ------------------------------------------------------------------------------------------------------------

	/**
	 * Blocks in `#itemlock:rejects_locked_items` refuse locked items. Returning TRY_WITH_EMPTY_HAND keeps the
	 * block's empty-hand behaviour (read a lectern, eject a disc, take a book) and the item's own use.
	 */
	@JvmStatic
	fun blockUseOverride(state: BlockState, stack: ItemStack, player: Player, hand: InteractionHand): InteractionResult? {
		if (!state.`is`(ItemLockTags.REJECTS_LOCKED_ITEMS)) return null
		val shelf = state.`is`(BlockTags.WOODEN_SHELVES)
		if (isLocked(stack)) return if (shelf) InteractionResult.CONSUME else InteractionResult.TRY_WITH_EMPTY_HAND
		// A powered shelf swaps whole hotbar sections at once.
		if (shelf && hand == InteractionHand.MAIN_HAND &&
			state.getValueOrElse(BlockStateProperties.POWERED, false) && hotbarHasLocked(player.inventory)
		) {
			return InteractionResult.CONSUME
		}
		return null
	}

	@JvmStatic
	fun hotbarHasLocked(inventory: Inventory): Boolean {
		for (i in 0 until Inventory.getSelectionSize()) {
			if (isLocked(inventory.getItem(i))) return true
		}
		return false
	}
}
