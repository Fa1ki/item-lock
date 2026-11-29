package dev.itemlock

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponentGetter
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.Prediction
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipProvider
import java.util.function.Consumer

/**
 * Bedrock's `minecraft:keep_on_death`, as `itemlock:keep_on_death={}`.
 *
 * * When a player dies, the item stays in its slot (hotbar, main inventory, armor or offhand) and is still there
 *   after respawning, whatever `keepInventory` says.
 * * It wins over Curse of Vanishing.
 * * Like on Bedrock, it only covers the inventory itself: a kept item on the cursor or in the crafting grid at the
 *   moment of death still drops, and mobs don't keep anything (they don't respawn).
 * * Tooltip: Bedrock's `item.itemLock.keepOnDeath`, "This item is not lost on death".
 */
object KeepOnDeath : TooltipProvider {
	@JvmStatic
	fun isKept(stack: ItemStack): Boolean = !stack.isEmpty && stack.has(ItemLockComponents.KEEP_ON_DEATH)

	/** Takes the kept stacks out of the inventory before the death drop. Returns `null` if there are none. */
	@JvmStatic
	fun takeKept(inventory: Inventory): Map<Int, ItemStack>? {
		var kept: HashMap<Int, ItemStack>? = null
		for (i in 0 until inventory.containerSize) {
			val stack = inventory.getItem(i)
			if (!isKept(stack)) continue
			if (kept == null) kept = HashMap()
			kept[i] = stack
			inventory.setItem(i, ItemStack.EMPTY)
		}
		return kept
	}

	/** Puts the kept stacks back into the very slots they came from. */
	@JvmStatic
	fun putBack(inventory: Inventory, kept: Map<Int, ItemStack>?) {
		if (kept == null) return
		for ((slot, stack) in kept) inventory.setItem(slot, stack)
		inventory.setChanged()
	}

	/**
	 * After respawning without keepInventory the new player starts empty; carry the kept stacks over from the dead
	 * player. Stacks vanilla already transferred (keepInventory, returning from the End) are the same instances
	 * and are skipped.
	 */
	@JvmStatic
	fun restoreAfterRespawn(oldPlayer: ServerPlayer, newPlayer: ServerPlayer) {
		val from = oldPlayer.inventory
		val to = newPlayer.inventory
		for (i in 0 until from.containerSize) {
			val stack = from.getItem(i)
			if (!isKept(stack) || to.getItem(i) === stack) continue
			val copy = stack.copy()
			if (to.getItem(i).isEmpty) {
				to.setItem(i, copy)
				continue
			}
			val free = to.freeSlot
			if (free != -1) to.setItem(free, copy) else newPlayer.drop(copy, false, Prediction.SERVER_ONLY)
		}
		to.setChanged()
	}

	override fun addToTooltip(
		context: Item.TooltipContext,
		consumer: Consumer<Component>,
		flag: TooltipFlag,
		components: DataComponentGetter,
	) {
		// Hidden together with the lock lines by `/gamerule itemlock:show_tags false` (Bedrock's showtags).
		if (!ItemLockDisplay.showTags) return
		consumer.accept(Component.translatable("item.itemLock.keepOnDeath").withStyle(ChatFormatting.GRAY))
	}
}
