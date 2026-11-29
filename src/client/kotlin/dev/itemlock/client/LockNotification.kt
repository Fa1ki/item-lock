package dev.itemlock.client

import dev.itemlock.ItemLockMode
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import net.minecraft.util.ARGB
import net.minecraft.util.Util

/**
 * Bedrock's `item_lock_notification`: when a locked item is moved in a way the lock forbids, a one-line warning
 * ("★ Can't Move Items can't be: moved, dropped, removed, crafted with") appears centred at the top of the menu,
 * 6% down from the top edge, on a 60% black backdrop, and fades out over 2 seconds (in_quint easing).
 */
object LockNotification {
	private const val DURATION_MS = 2000L
	private const val BACKGROUND_ALPHA = 0.6f
	private const val PADDING_X = 6
	private const val PADDING_Y = 5

	private var message: Component? = null
	private var shownAt = 0L

	fun show(mode: ItemLockMode) {
		message = Component.translatable(mode.popupNoticeKey)
		shownAt = Util.getMillis()
	}

	fun clear() {
		message = null
	}

	fun extract(graphics: GuiGraphicsExtractor, screenWidth: Int, screenHeight: Int) {
		val text = message ?: return
		val elapsed = Util.getMillis() - shownAt
		if (elapsed >= DURATION_MS) {
			message = null
			return
		}
		val t = elapsed.toFloat() / DURATION_MS
		val fade = 1f - t * t * t * t * t

		val font = Minecraft.getInstance().font
		val width = font.width(text) + PADDING_X * 2
		val height = font.lineHeight + PADDING_Y
		val x = (screenWidth - width) / 2
		val y = (screenHeight * 0.06f).toInt()
		val background = ARGB.color(BACKGROUND_ALPHA * fade, 0x000000)

		graphics.nextStratum()
		// hud_tip_text_background: a black panel with clipped corners.
		graphics.fill(x + 1, y, x + width - 1, y + height, background)
		graphics.fill(x, y + 1, x + 1, y + height - 1, background)
		graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, background)
		graphics.text(font, text, x + PADDING_X, y + (height - font.lineHeight) / 2 + 1, ARGB.color(fade, 0xFFFFFF), false)
	}
}
