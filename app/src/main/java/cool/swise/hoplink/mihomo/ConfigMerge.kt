package cool.swise.hoplink.mihomo

/**
 * Merges a profile's override map into its parsed configuration.
 *
 * Nested maps merge key by key, so an override can change one DNS field without
 * restating the rest; lists and scalars replace the profile value.
 */
internal object ConfigMerge {

    fun merge(base: Map<*, *>, override: Map<*, *>): MutableMap<String, Any?> {
        val result = linkedMapOf<String, Any?>()
        base.forEach { (key, value) -> result[key.toString()] = value }
        override.forEach { (key, value) ->
            val name = key.toString()
            val current = result[name]
            result[name] = if (current is Map<*, *> && value is Map<*, *>) {
                merge(current, value)
            } else {
                value
            }
        }
        return result
    }
}
