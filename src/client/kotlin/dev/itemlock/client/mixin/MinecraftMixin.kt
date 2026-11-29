package dev.itemlock.client.mixin

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import dev.itemlock.client.CreativeLockGuard
import net.minecraft.client.Minecraft
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(Minecraft::class)
abstract class MinecraftMixin {
	/** Creative saved hotbars (X + number) would overwrite locked hotbar stacks. */
	@WrapOperation(
		method = ["handleKeybinds"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen;handleHotbarLoadOrSave(Lnet/minecraft/client/Minecraft;IZZ)V",
		)],
	)
	private fun itemlock_keepLockedHotbar(minecraft: Minecraft, index: Int, load: Boolean, save: Boolean, original: Operation<Void>) {
		if (load && CreativeLockGuard.loadHotbarKeepingLocked(minecraft, index)) return
		original.call(minecraft, index, load, save)
	}
}
