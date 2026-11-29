package dev.itemlock

/**
 * Client-visible display state. Lives in common code because the tooltip provider ([ItemLockMode]) is common.
 * On a client it mirrors the server's `itemlock:show_tags` game rule; a dedicated server never reads it.
 */
object ItemLockDisplay {
	@Volatile
	@JvmStatic
	var showTags: Boolean = true
}
