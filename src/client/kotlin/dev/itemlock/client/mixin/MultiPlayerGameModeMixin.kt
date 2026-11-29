package dev.itemlock.client.mixin

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import dev.itemlock.ItemLockRules
import dev.itemlock.client.ClientClickGuard
import net.minecraft.client.multiplayer.MultiPlayerGameMode
import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerInput
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(MultiPlayerGameMode::class)
abstract class MultiPlayerGameModeMixin {
	/** Refused clicks are neither predicted nor sent; the warning popup is shown instead. */
	@Inject(method = ["handleContainerInput"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_guardContainerInput(
		containerId: Int,
		slotNum: Int,
		buttonNum: Int,
		input: ContainerInput,
		player: Player,
		ci: CallbackInfo,
	) {
		if (ClientClickGuard.blockContainerInput(containerId, slotNum, buttonNum, input, player)) ci.cancel()
	}

	@WrapOperation(
		method = ["handleContainerInput"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;clicked(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V",
		)],
	)
	private fun itemlock_noticeBlockedQuickMove(
		menu: AbstractContainerMenu,
		slotNum: Int,
		buttonNum: Int,
		input: ContainerInput,
		player: Player,
		original: Operation<Void>,
	) {
		val watched = ClientClickGuard.watchQuickMove(menu, slotNum, input)
		original.call(menu, slotNum, buttonNum, input, player)
		if (watched != null) ClientClickGuard.afterQuickMove(menu, slotNum, watched)
	}

	/** The drop key outside of menus: don't predict (or send) a drop the server will refuse. */
	@Inject(method = ["dropItem"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_guardDropKey(player: LocalPlayer, all: Boolean, ci: CallbackInfo) {
		if (ItemLockRules.isLocked(player.inventory.selectedItem)) ci.cancel()
	}
}
