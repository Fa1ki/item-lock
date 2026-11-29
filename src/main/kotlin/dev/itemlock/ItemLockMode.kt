package dev.itemlock

import com.mojang.serialization.Codec
import io.netty.buffer.ByteBuf
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponentGetter
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.util.ByIdMap
import net.minecraft.util.StringRepresentable
import net.minecraft.world.item.Item
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipProvider
import java.util.function.Consumer

/**
 * The two Bedrock lock modes.
 *
 * * [LOCK_IN_SLOT]: the item can't be moved out of its slot, dropped, removed or crafted with (red triangle).
 * * [LOCK_IN_INVENTORY]: the item can move around the player's inventory, but can't be dropped, removed from
 *   the inventory or crafted with (yellow triangle).
 *
 * The translation keys are the ones Bedrock uses, so a Bedrock `en_US.lang` translates them 1:1.
 */
enum class ItemLockMode(
	private val serializedName: String,
	/** Bedrock's `item.itemLock.cantMove` / `item.itemLock.cantDrop` hover text header. */
	val hoverTextKey: String,
	/** Bedrock's `item.itemLock.hoverText.cantBe.*` entries listed under the header. */
	val restrictionKeys: List<String>,
	/** Bedrock's `item.itemLock.popupNotice.*` text shown when a blocked move is attempted. */
	val popupNoticeKey: String,
) : StringRepresentable, TooltipProvider {
	LOCK_IN_SLOT(
		"lock_in_slot",
		"item.itemLock.cantMove",
		listOf(
			"item.itemLock.hoverText.cantBe.moved",
			"item.itemLock.hoverText.cantBe.dropped",
			"item.itemLock.hoverText.cantBe.removed",
			"item.itemLock.hoverText.cantBe.craftedWith",
		),
		"item.itemLock.popupNotice.cantMove",
	),
	LOCK_IN_INVENTORY(
		"lock_in_inventory",
		"item.itemLock.cantDrop",
		listOf(
			"item.itemLock.hoverText.cantBe.dropped",
			"item.itemLock.hoverText.cantBe.removed",
			"item.itemLock.hoverText.cantBe.craftedWith",
		),
		"item.itemLock.popupNotice.cantDrop",
	);

	override fun getSerializedName(): String = serializedName

	override fun addToTooltip(
		context: Item.TooltipContext,
		consumer: Consumer<Component>,
		flag: TooltipFlag,
		components: DataComponentGetter,
	) {
		// Bedrock hides these lines with `/gamerule showtags false`; here that is `itemlock:show_tags`.
		if (!ItemLockDisplay.showTags) return

		consumer.accept(Component.translatable(hoverTextKey).withStyle(ChatFormatting.GRAY))
		for (key in restrictionKeys) {
			consumer.accept(
				Component.translatable("item.itemLock.hoverText.entry", Component.translatable(key))
					.withStyle(ChatFormatting.GRAY),
			)
		}
	}

	companion object {
		/** Plain string, so the component is written as `[itemlock:item_lock="lock_in_inventory"]`. */
		@JvmField
		val CODEC: Codec<ItemLockMode> = StringRepresentable.fromEnum(ItemLockMode::values)

		private val BY_ID = ByIdMap.continuous(
			{ mode: ItemLockMode -> mode.ordinal },
			entries.toTypedArray(),
			ByIdMap.OutOfBoundsStrategy.ZERO,
		)

		@JvmField
		val STREAM_CODEC: StreamCodec<ByteBuf, ItemLockMode> = ByteBufCodecs.idMapper(BY_ID) { mode -> mode.ordinal }
	}
}
