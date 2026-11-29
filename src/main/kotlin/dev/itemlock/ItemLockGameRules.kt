package dev.itemlock

import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder
import net.minecraft.world.level.gamerules.GameRule
import net.minecraft.world.level.gamerules.GameRuleCategory

object ItemLockGameRules {
	/**
	 * Java counterpart of Bedrock's `/gamerule showtags`: when `false`, the lock triangles, the darker locked
	 * slot background and the lock tooltip lines are hidden. The lock itself keeps working.
	 *
	 * `/gamerule itemlock:show_tags false`
	 */
	@JvmField
	val SHOW_TAGS: GameRule<Boolean> = GameRuleBuilder.forBoolean(true)
		.category(GameRuleCategory.PLAYER)
		.buildAndRegister(ItemLock.id("show_tags"))

	fun init() = Unit
}
