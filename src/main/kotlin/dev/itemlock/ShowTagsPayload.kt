package dev.itemlock

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/** Server → client: current value of the `itemlock:show_tags` game rule. */
data class ShowTagsPayload(val show: Boolean) : CustomPacketPayload {
	override fun type(): CustomPacketPayload.Type<ShowTagsPayload> = TYPE

	companion object {
		@JvmField
		val TYPE: CustomPacketPayload.Type<ShowTagsPayload> = CustomPacketPayload.Type(ItemLock.id("show_tags"))

		@JvmField
		val CODEC: StreamCodec<ByteBuf, ShowTagsPayload> = ByteBufCodecs.BOOL.map(::ShowTagsPayload, ShowTagsPayload::show)
	}
}
