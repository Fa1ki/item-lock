package dev.itemlock.client.mixin

import dev.itemlock.client.LockIndicators
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(AbstractContainerScreen::class)
abstract class AbstractContainerScreenMixin {
	/** Darker cell behind locked stacks, drawn after the background but before the hover highlight and items. */
	@Inject(
		method = ["extractContents"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractSlotHighlightBack(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
		)],
	)
	private fun itemlock_extractLockedCells(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, a: Float, ci: CallbackInfo) {
		LockIndicators.extractLockedCells(graphics, ((this as Any) as AbstractContainerScreen<*>).getMenu())
	}
}
