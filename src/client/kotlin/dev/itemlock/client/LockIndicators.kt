package dev.itemlock.client

import dev.itemlock.ItemLock
import dev.itemlock.ItemLockDisplay
import dev.itemlock.ItemLockMode
import dev.itemlock.ItemLockRules
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack

/**
 * Bedrock's lock indicators.
 *
 * * `textures/ui/item_lock_red` / `item_lock_yellow`: a 16x16 overlay drawn over the item with a small triangle in
 *   the upper left corner. Here they are GUI sprites (`itemlock:item_lock_red` / `itemlock:item_lock_yellow`) so a
 *   resource pack can restyle them, just like on Bedrock.
 * * `textures/ui/cell_image_lock`: locked stacks sit on a darker slot (#595959 instead of #8B8B8B) in menus.
 */
object LockIndicators {
	private val LOCK_IN_SLOT_SPRITE: Identifier = ItemLock.id("item_lock_red")
	private val LOCK_IN_INVENTORY_SPRITE: Identifier = ItemLock.id("item_lock_yellow")

	/** Center colour of Bedrock's cell_image_lock (the regular slot is #8B8B8B). */
	private const val LOCKED_CELL_COLOR: Int = 0xFF595959.toInt()

	fun extractTriangle(graphics: GuiGraphicsExtractor, stack: ItemStack, x: Int, y: Int) {
		if (!ItemLockDisplay.showTags) return
		val mode = ItemLockRules.modeOf(stack) ?: return
		val sprite = if (mode == ItemLockMode.LOCK_IN_SLOT) LOCK_IN_SLOT_SPRITE else LOCK_IN_INVENTORY_SPRITE
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 16, 16)
	}

	/** Called with the pose already translated to the menu's top-left corner, before the hover highlight. */
	fun extractLockedCells(graphics: GuiGraphicsExtractor, menu: AbstractContainerMenu) {
		if (!ItemLockDisplay.showTags) return
		for (slot in menu.slots) {
			if (!slot.isActive || !ItemLockRules.isLocked(slot.item)) continue
			val x = slot.x
			val y = slot.y
			graphics.fill(x, y, x + 16, y + 16, LOCKED_CELL_COLOR)
			// The two bevel corners of a slot use the fill colour too.
			graphics.fill(x + 16, y - 1, x + 17, y, LOCKED_CELL_COLOR)
			graphics.fill(x - 1, y + 16, x, y + 17, LOCKED_CELL_COLOR)
		}
	}
}
