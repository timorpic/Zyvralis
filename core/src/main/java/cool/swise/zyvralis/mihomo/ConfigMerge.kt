package cool.swise.zyvralis.mihomo

/**
 * Merges a profile's override map into its parsed configuration.
 *
 * Nested maps merge key by key, so an override can change one DNS field without
 * restating the rest; lists and scalars replace the profile value.
 *
 * `prepend-rules`, `append-rules`, `prepend-proxies`, `append-proxies`,
 * `prepend-proxy-groups` and `append-proxy-groups` add entries to the matching
 * list instead of replacing it. The pseudo keys never reach the core.
 */
internal object ConfigMerge {

    private val LIST_KEYS = listOf("rules", "proxies", "proxy-groups")

    fun merge(base: Map<*, *>, override: Map<*, *>): MutableMap<String, Any?> {
        val result = linkedMapOf<String, Any?>()
        base.forEach { (key, value) -> result[key.toString()] = value }

        val prepends = linkedMapOf<String, List<Any?>>()
        val appends = linkedMapOf<String, List<Any?>>()
        override.forEach { (key, value) ->
            val name = key.toString()
            val target = LIST_KEYS.firstOrNull { name == "prepend-$it" || name == "append-$it" }
            if (target != null) {
                val entries = value as? List<*> ?: return@forEach
                val bucket = if (name.startsWith("prepend-")) prepends else appends
                bucket[target] = bucket[target].orEmpty() + entries
                return@forEach
            }
            val current = result[name]
            result[name] = if (current is Map<*, *> && value is Map<*, *>) {
                merge(current, value)
            } else {
                value
            }
        }

        prepends.forEach { (target, entries) ->
            result[target] = entries + (result[target] as? List<*>).orEmpty()
        }
        appends.forEach { (target, entries) ->
            result[target] = (result[target] as? List<*>).orEmpty() + entries
        }
        return result
    }
}
