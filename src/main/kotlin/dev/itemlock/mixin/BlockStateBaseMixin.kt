package dev.itemlock.mixin

import dev.itemlock.ItemLockRules
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

/** Flower pots, campfires, lecterns, shelves, decorated pots, ... (see #itemlock:rejects_locked_items). */
@Mixin(BlockBehaviour.BlockStateBase::class)
abstract class BlockStateBaseMixin {
	@Inject(method = ["useItemOn"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_rejectLockedItems(
		stack: ItemStack,
		level: Level,
		player: Player,
		hand: InteractionHand,
		hitResult: BlockHitResult,
		cir: CallbackInfoReturnable<InteractionResult>,
	) {
		val override = ItemLockRules.blockUseOverride((this as Any) as BlockState, stack, player, hand)
		if (override != null) cir.returnValue = override
	}
}
