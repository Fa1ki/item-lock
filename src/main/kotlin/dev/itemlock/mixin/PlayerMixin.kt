package dev.itemlock.mixin

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import dev.itemlock.KeepOnDeath
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(Player::class)
abstract class PlayerMixin {
	/** Death drop (only reached with keepInventory off): kept stacks sit it out and go back into their slots. */
	@WrapOperation(
		method = ["dropEquipment"],
		at = [At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V")],
	)
	private fun itemlock_keepOnDeath(inventory: Inventory, original: Operation<Void>) {
		val kept = KeepOnDeath.takeKept(inventory)
		original.call(inventory)
		KeepOnDeath.putBack(inventory, kept)
	}

	/** keep_on_death takes priority over Curse of Vanishing, as on Bedrock. */
	@WrapOperation(
		method = ["destroyVanishingCursedItems"],
		at = [At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;removeItemNoUpdate(I)Lnet/minecraft/world/item/ItemStack;")],
	)
	private fun itemlock_keptBeatsVanishing(inventory: Inventory, slot: Int, original: Operation<ItemStack>): ItemStack =
		if (KeepOnDeath.isKept(inventory.getItem(slot))) ItemStack.EMPTY else original.call(inventory, slot)
}
