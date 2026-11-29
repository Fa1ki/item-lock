package dev.itemlock.mixin

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import dev.itemlock.ItemLockRules
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.animal.allay.Allay
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse
import net.minecraft.world.entity.animal.equine.AbstractHorse
import net.minecraft.world.entity.animal.wolf.Wolf
import net.minecraft.world.entity.decoration.ArmorStand
import net.minecraft.world.entity.decoration.ItemFrame
import net.minecraft.world.entity.monster.cubemob.SulfurCube
import net.minecraft.world.entity.monster.piglin.Piglin
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.phys.Vec3
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

// Interactions that hand the held item over to an entity. Bedrock considers these "removing" the item
// (MCPE-138479 item frames, fixed), so locked items are refused. Using an item up (feeding, name tags,
// placing, throwing) is still allowed, exactly like on Bedrock.

@Mixin(ItemFrame::class)
abstract class ItemFrameMixin {
	@Inject(method = ["interact"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_rejectLocked(player: Player, hand: InteractionHand, location: Vec3, cir: CallbackInfoReturnable<InteractionResult>) {
		val frame = (this as Any) as ItemFrame
		if (frame.item.isEmpty && ItemLockRules.isLocked(player.getItemInHand(hand))) {
			cir.returnValue = InteractionResult.PASS
		}
	}
}

@Mixin(ArmorStand::class)
abstract class ArmorStandMixin {
	@Inject(method = ["interact"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_rejectLocked(player: Player, hand: InteractionHand, location: Vec3, cir: CallbackInfoReturnable<InteractionResult>) {
		val stack = player.getItemInHand(hand)
		if (ItemLockRules.isLocked(stack) && !stack.`is`(Items.NAME_TAG)) {
			cir.returnValue = InteractionResult.PASS
		}
	}
}

@Mixin(Allay::class)
abstract class AllayMixin {
	/** Injected right where the allay copies the held item into its own hand. */
	@Inject(
		method = ["mobInteract"],
		at = [At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;copyWithCount(I)Lnet/minecraft/world/item/ItemStack;")],
		cancellable = true,
	)
	private fun itemlock_refuseLockedGift(player: Player, hand: InteractionHand, cir: CallbackInfoReturnable<InteractionResult>) {
		if (ItemLockRules.isLocked(player.getItemInHand(hand))) cir.returnValue = InteractionResult.PASS
	}
}

@Mixin(Piglin::class)
abstract class PiglinMixin {
	@WrapOperation(
		method = ["mobInteract"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/monster/piglin/PiglinAi;mobInteract(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/piglin/Piglin;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
		)],
	)
	private fun itemlock_refuseLockedBarter(
		level: ServerLevel,
		piglin: Piglin,
		player: Player,
		hand: InteractionHand,
		original: Operation<InteractionResult>,
	): InteractionResult =
		if (ItemLockRules.isLocked(player.getItemInHand(hand))) InteractionResult.PASS else original.call(level, piglin, player, hand)

	/** Client-side prediction of the same check. */
	@WrapOperation(
		method = ["mobInteract"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/monster/piglin/PiglinAi;canAdmire(Lnet/minecraft/world/entity/monster/piglin/Piglin;Lnet/minecraft/world/item/ItemStack;)Z",
		)],
	)
	private fun itemlock_noAdmiringLocked(piglin: Piglin, stack: ItemStack, original: Operation<Boolean>): Boolean =
		!ItemLockRules.isLocked(stack) && original.call(piglin, stack)
}

@Mixin(AbstractHorse::class)
abstract class AbstractHorseMixin {
	/** Horse armor / llama carpets put on by right-clicking the mount. */
	@WrapOperation(
		method = ["mobInteract"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/animal/equine/AbstractHorse;isEquippableInSlot(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;)Z",
		)],
	)
	private fun itemlock_noLockedBodyArmor(horse: AbstractHorse, stack: ItemStack, slot: EquipmentSlot, original: Operation<Boolean>): Boolean =
		!ItemLockRules.isLocked(stack) && original.call(horse, stack, slot)
}

@Mixin(AbstractChestedHorse::class)
abstract class AbstractChestedHorseMixin {
	@Inject(method = ["equipChest"], at = [At("HEAD")], cancellable = true)
	private fun itemlock_noLockedChest(player: Player, stack: ItemStack, ci: CallbackInfo) {
		if (ItemLockRules.isLocked(stack)) ci.cancel()
	}
}

@Mixin(Wolf::class)
abstract class WolfMixin {
	@WrapOperation(
		method = ["mobInteract"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/animal/wolf/Wolf;isEquippableInSlot(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;)Z",
		)],
	)
	private fun itemlock_noLockedWolfArmor(wolf: Wolf, stack: ItemStack, slot: EquipmentSlot, original: Operation<Boolean>): Boolean =
		!ItemLockRules.isLocked(stack) && original.call(wolf, stack, slot)
}

@Mixin(SulfurCube::class)
abstract class SulfurCubeMixin {
	/** Sulfur cubes swallow the held item when right-clicked. */
	@WrapOperation(
		method = ["mobInteract"],
		at = [At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/monster/cubemob/SulfurCube;isSwallowableItem(Lnet/minecraft/world/item/ItemStack;)Z",
		)],
	)
	private fun itemlock_noSwallowingLocked(stack: ItemStack, original: Operation<Boolean>): Boolean =
		!ItemLockRules.isLocked(stack) && original.call(stack)
}
