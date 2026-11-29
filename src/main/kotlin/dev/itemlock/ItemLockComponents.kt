package dev.itemlock

import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.util.Unit as McUnit

object ItemLockComponents {
	/**
	 * `itemlock:item_lock`, the Java counterpart of Bedrock's `minecraft:item_lock` item NBT component.
	 *
	 * Value: `"lock_in_slot"` or `"lock_in_inventory"`.
	 */
	@JvmField
	val ITEM_LOCK: DataComponentType<ItemLockMode> = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		ItemLock.id("item_lock"),
		DataComponentType.builder<ItemLockMode>()
			.persistent(ItemLockMode.CODEC)
			.networkSynchronized(ItemLockMode.STREAM_CODEC)
			.build(),
	)

	/**
	 * `itemlock:keep_on_death`, the Java counterpart of Bedrock's `minecraft:keep_on_death`: the player keeps the
	 * item (in the same slot) when they die, even with `keepInventory` off.
	 *
	 * Value: `{}`, like vanilla's `minecraft:unbreakable`.
	 */
	@JvmField
	val KEEP_ON_DEATH: DataComponentType<McUnit> = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		ItemLock.id("keep_on_death"),
		DataComponentType.builder<McUnit>()
			.persistent(McUnit.CODEC)
			.networkSynchronized(McUnit.STREAM_CODEC)
			.build(),
	)

	/** Forces class initialisation (and therefore registration) during mod init. */
	fun init() = Unit
}
