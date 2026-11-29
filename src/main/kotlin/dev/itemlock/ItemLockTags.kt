package dev.itemlock

import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.level.block.Block

object ItemLockTags {
	/**
	 * Blocks that would take the held item out of the player's inventory when it is used on them
	 * (flower pots, campfires, lecterns, shelves, decorated pots, ...). Locked items are refused by these.
	 * Data packs can extend the tag for modded blocks.
	 */
	@JvmField
	val REJECTS_LOCKED_ITEMS: TagKey<Block> = TagKey.create(Registries.BLOCK, ItemLock.id("rejects_locked_items"))
}
