package dev.itemlock.client

import dev.itemlock.ItemLockDisplay
import dev.itemlock.ShowTagsPayload
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.ExtractItemDecorationsCallback
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen

object ItemLockClient : ClientModInitializer {
	override fun onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(ShowTagsPayload.TYPE) { payload, _ ->
			ItemLockDisplay.showTags = payload.show
		}
		ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
			ItemLockDisplay.showTags = true
			LockNotification.clear()
		}

		// Red/yellow triangle on every rendered stack: container slots, hotbar and the cursor stack.
		ExtractItemDecorationsCallback.EVENT.register { graphics, _, stack, x, y ->
			LockIndicators.extractTriangle(graphics, stack, x, y)
		}

		// Bedrock's "item_lock_notification" lives on container screens only.
		ScreenEvents.AFTER_INIT.register { _, screen, _, _ ->
			if (screen is AbstractContainerScreen<*>) {
				ScreenEvents.afterExtract(screen).register { current, graphics, _, _, _ ->
					LockNotification.extract(graphics, current.width, current.height)
				}
				ScreenEvents.remove(screen).register { LockNotification.clear() }
			}
		}
	}
}
