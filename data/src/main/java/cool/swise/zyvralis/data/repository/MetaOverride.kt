package cool.swise.zyvralis.data.repository

/** How the Meta settings form renders and serializes one override field. */
enum class MetaFieldKind { Bool, TriState, Text, Number, Lines, Hosts, Policy, Choice }

/**
 * One value the Meta settings page edits.
 *
 * [path] addresses the field in the profile configuration, so the same model
 * can read the effective value (profile + override) and write only the
 * override. [defaultValue] is what the form shows when neither source sets it.
 */
data class MetaField(
    val id: String,
    val path: List<String>,
    val kind: MetaFieldKind,
    val label: String,
    val hint: String = "",
    val defaultValue: String = "",
    val options: List<Pair<String, String>> = emptyList()
)

data class MetaGroup(val title: String, val fields: List<MetaField>)

/** Values shown by the Meta settings page for the active profile. */
data class MetaSnapshot(val profileId: String, val values: Map<String, String>)

/**
 * The Meta settings surface, mirroring the configuration fields CMFA exposes.
 *
 * Reading returns effective values so the form shows what the core will use.
 * Writing compares against the values the form was opened with and only
 * persists fields the user changed, leaving profile values untouched.
 */
object MetaFields {

    private val triStateOptions = listOf(
        "inherit" to "跟随全局",
        "true" to "开启",
        "false" to "关闭"
    )

    private val findProcessOptions = listOf(
        "always" to "始终",
        "strict" to "按需",
        "off" to "关闭"
    )

    private val filterModeOptions = listOf(
        "blacklist" to "黑名单",
        "whitelist" to "白名单",
        "rule" to "规则"
    )

    private val dnsModeOptions = listOf(
        "fake-ip" to "fake-ip",
        "redir-host" to "redir-host",
        "normal" to "normal"
    )

    private val dnsEnableOptions = listOf(
        "inherit" to "不修改",
        "true" to "强制开启",
        "false" to "使用内置"
    )

    val groups: List<MetaGroup> = listOf(
        MetaGroup(
            title = "连接优化",
            fields = listOf(
                MetaField("unified-delay", listOf("unified-delay"), MetaFieldKind.Bool,
                    "统一延迟", "用一次握手时间计算延迟，结果更接近实际连接"),
                MetaField("tcp-concurrent", listOf("tcp-concurrent"), MetaFieldKind.Bool,
                    "TCP 并发", "对同一目标并发建立连接，取最快的一条"),
                MetaField("fingerprint", listOf("global-client-fingerprint"), MetaFieldKind.Text,
                    "全局客户端指纹", "留空使用配置值"),
                MetaField("geodata-mode", listOf("geodata-mode"), MetaFieldKind.Bool,
                    "Geodata 模式", "使用 .dat 格式的 Geo 数据"),
                MetaField("find-process-mode", listOf("find-process-mode"), MetaFieldKind.Choice,
                    "查找进程模式", "按需解析进程；始终解析可保证应用名与 PROCESS-NAME 规则",
                    defaultValue = "always", options = findProcessOptions)
            )
        ),
        MetaGroup(
            title = "流量嗅探",
            fields = listOf(
                MetaField("sniffer-enable", listOf("sniffer", "enable"), MetaFieldKind.Bool,
                    "启用嗅探", "从流量中还原域名，供规则匹配使用"),
                MetaField("sniffer-override", listOf("sniffer", "override-destination"), MetaFieldKind.Bool,
                    "覆盖目标地址", "嗅探到域名后用域名代替连接目标"),
                MetaField("sniff-http-ports", listOf("sniffer", "sniff", "HTTP", "ports"),
                    MetaFieldKind.Lines, "HTTP 嗅探端口", "每行一个端口或范围；留空使用默认值"),
                MetaField("sniff-http-override", listOf("sniffer", "sniff", "HTTP", "override-destination"),
                    MetaFieldKind.TriState, "HTTP 覆盖目标地址", "覆盖全局的覆盖目标地址设置",
                    options = triStateOptions),
                MetaField("sniff-tls-ports", listOf("sniffer", "sniff", "TLS", "ports"),
                    MetaFieldKind.Lines, "TLS 嗅探端口", "每行一个端口或范围；留空使用默认值"),
                MetaField("sniff-tls-override", listOf("sniffer", "sniff", "TLS", "override-destination"),
                    MetaFieldKind.TriState, "TLS 覆盖目标地址", "覆盖全局的覆盖目标地址设置",
                    options = triStateOptions),
                MetaField("sniff-quic-ports", listOf("sniffer", "sniff", "QUIC", "ports"),
                    MetaFieldKind.Lines, "QUIC 嗅探端口", "每行一个端口或范围；留空使用默认值"),
                MetaField("sniff-quic-override", listOf("sniffer", "sniff", "QUIC", "override-destination"),
                    MetaFieldKind.TriState, "QUIC 覆盖目标地址", "覆盖全局的覆盖目标地址设置",
                    options = triStateOptions),
                MetaField("force-dns-mapping", listOf("sniffer", "force-dns-mapping"), MetaFieldKind.Bool,
                    "强制 DNS 映射", "按 DNS 映射结果改写连接目标"),
                MetaField("parse-pure-ip", listOf("sniffer", "parse-pure-ip"), MetaFieldKind.Bool,
                    "解析纯 IP 连接", "对纯 IP 连接也尝试嗅探域名"),
                MetaField("force-domain", listOf("sniffer", "force-domain"), MetaFieldKind.Lines,
                    "强制解析域名", "每行一个域名"),
                MetaField("skip-domain", listOf("sniffer", "skip-domain"), MetaFieldKind.Lines,
                    "跳过域名", "每行一个域名"),
                MetaField("skip-src-address", listOf("sniffer", "skip-src-address"), MetaFieldKind.Lines,
                    "跳过源 IP", "每行一个 CIDR"),
                MetaField("skip-dst-address", listOf("sniffer", "skip-dst-address"), MetaFieldKind.Lines,
                    "跳过目标 IP", "每行一个 CIDR")
            )
        ),
        MetaGroup(
            title = "端口与入站",
            fields = listOf(
                MetaField("http-port", listOf("port"), MetaFieldKind.Number, "HTTP 端口"),
                MetaField("socks-port", listOf("socks-port"), MetaFieldKind.Number, "Socks 端口"),
                MetaField("redir-port", listOf("redir-port"), MetaFieldKind.Number, "Redirect 端口"),
                MetaField("tproxy-port", listOf("tproxy-port"), MetaFieldKind.Number, "TProxy 端口"),
                MetaField("authentication", listOf("authentication"), MetaFieldKind.Lines,
                    "认证", "每行 user:pass"),
                MetaField("bind-address", listOf("bind-address"), MetaFieldKind.Text,
                    "监听地址", "留空使用配置值"),
                MetaField("cors-origins", listOf("external-controller-cors", "allow-origins"),
                    MetaFieldKind.Lines, "控制器 CORS 允许来源", "每行一个来源"),
                MetaField("cors-private", listOf("external-controller-cors", "allow-private-network"),
                    MetaFieldKind.Bool, "允许私有网络访问控制器",
                    "允许来自私有网络的 CORS 请求")
            )
        ),
        MetaGroup(
            title = "DNS",
            fields = listOf(
                MetaField("dns-enable", listOf("dns", "enable"), MetaFieldKind.TriState,
                    "DNS 策略", "不修改时 Zyvralis 保持开启；关闭后 TUN 内的 DNS 查询将无内核应答",
                    defaultValue = "true", options = dnsEnableOptions),
                MetaField("dns-mode", listOf("dns", "enhanced-mode"), MetaFieldKind.Choice,
                    "解析模式", defaultValue = "redir-host", options = dnsModeOptions),
                MetaField("nameserver", listOf("dns", "nameserver"), MetaFieldKind.Lines,
                    "主 DNS", "每行一个"),
                MetaField("fallback", listOf("dns", "fallback"), MetaFieldKind.Lines,
                    "备用 DNS", "每行一个"),
                MetaField("default-nameserver", listOf("dns", "default-nameserver"), MetaFieldKind.Lines,
                    "Default Name Server", "用于解析 DNS 服务器地址，每行一个"),
                MetaField("fake-ip-range", listOf("dns", "fake-ip-range"), MetaFieldKind.Text,
                    "fake-ip 网段", "留空使用配置值", defaultValue = "198.18.0.1/16"),
                MetaField("dns-respect-rules", listOf("dns", "respect-rules"), MetaFieldKind.Bool,
                    "DNS 遵循规则", "DNS 连接也经过规则匹配"),
                MetaField("dns-prefer-h3", listOf("dns", "prefer-h3"), MetaFieldKind.Bool,
                    "优先 HTTP/3", "DoH 优先使用 HTTP/3"),
                MetaField("dns-ipv6", listOf("dns", "ipv6"), MetaFieldKind.Bool,
                    "DNS IPv6", "允许解析 AAAA 记录"),
                MetaField("dns-ipv6-timeout", listOf("dns", "ipv6-timeout"), MetaFieldKind.Number,
                    "IPv6 超时", "毫秒；留空使用配置值", defaultValue = "100"),
                MetaField("dns-use-hosts", listOf("dns", "use-hosts"), MetaFieldKind.Bool,
                    "使用 Hosts", "解析时使用 Hosts 表", defaultValue = "true"),
                MetaField("dns-append-system", listOf("clash-for-android", "append-system-dns"),
                    MetaFieldKind.Bool, "追加系统 DNS", "把系统 DNS 追加到内核 DNS 列表"),
                MetaField("dns-use-system-hosts", listOf("dns", "use-system-hosts"),
                    MetaFieldKind.Bool, "使用系统 Hosts", "使用系统 Hosts", defaultValue = "true"),
                MetaField("dns-listen", listOf("dns", "listen"), MetaFieldKind.Text,
                    "DNS 监听地址", "留空使用配置值"),
                MetaField("fake-ip-filter", listOf("dns", "fake-ip-filter"), MetaFieldKind.Lines,
                    "FakeIP 过滤器", "每行一个域名或规则"),
                MetaField("fake-ip-filter-mode", listOf("dns", "fake-ip-filter-mode"),
                    MetaFieldKind.Choice, "FakeIP 过滤模式",
                    defaultValue = "blacklist", options = filterModeOptions),
                MetaField("fallback-geoip", listOf("dns", "fallback-filter", "geoip"),
                    MetaFieldKind.Bool, "GeoIP Fallback", "按 GeoIP 结果选择 fallback",
                    defaultValue = "true"),
                MetaField("fallback-geoip-code", listOf("dns", "fallback-filter", "geoip-code"),
                    MetaFieldKind.Text, "OneIP Fallback 区域代码", "例如 CN",
                    defaultValue = "CN"),
                MetaField("fallback-domain", listOf("dns", "fallback-filter", "domain"),
                    MetaFieldKind.Lines, "域名 Fallback", "每行一个域名"),
                MetaField("fallback-ipcidr", listOf("dns", "fallback-filter", "ipcidr"),
                    MetaFieldKind.Lines, "IPCIDR Fallback", "每行一个 CIDR"),
                MetaField("nameserver-policy", listOf("dns", "nameserver-policy"),
                    MetaFieldKind.Policy, "Name Server 策略", "每行 domain server1,server2")
            )
        ),
        MetaGroup(
            title = "Hosts",
            fields = listOf(
                MetaField("hosts", listOf("hosts"), MetaFieldKind.Hosts,
                    "Hosts", "每行 domain ip，多个 IP 用逗号分隔")
            )
        )
    )

    val all: List<MetaField> = groups.flatMap { it.fields }

    /** Effective values for the form, falling back to each field's default. */
    fun read(effective: Map<*, *>?): Map<String, String> {
        val normalized = normalizeSniffer(effective)
        return all.associate { field -> field.id to readValue(normalized, field) }
    }

    /**
     * Applies only fields whose value differs from [initial] to [base].
     *
     * [base] is the profile's override map; [initial] is what [read] returned
     * when the form opened. Fields the user did not touch are left alone, so a
     * profile value is never overwritten by an untouched default.
     */
    fun apply(
        base: Map<*, *>?,
        values: Map<String, String>,
        initial: Map<String, String>
    ): MutableMap<String, Any?> {
        val result = mutableCopy(base) ?: linkedMapOf<String, Any?>()
        normalizeSnifferInPlace(result)
        all.forEach { field ->
            if (values[field.id] == initial[field.id]) return@forEach
            val text = values[field.id].orEmpty().trim()
            when (field.kind) {
                MetaFieldKind.Bool -> setPath(result, field.path, text == "true")
                MetaFieldKind.TriState -> when (text) {
                    "true" -> setPath(result, field.path, true)
                    "false" -> setPath(result, field.path, false)
                    else -> removePath(result, field.path)
                }
                MetaFieldKind.Number -> {
                    val number = text.toIntOrNull()
                    if (number == null) removePath(result, field.path)
                    else setPath(result, field.path, number)
                }
                MetaFieldKind.Text, MetaFieldKind.Choice -> {
                    if (text.isEmpty()) removePath(result, field.path)
                    else setPath(result, field.path, text)
                }
                MetaFieldKind.Lines -> {
                    val list = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    if (list.isEmpty()) removePath(result, field.path)
                    else setPath(result, field.path, list)
                }
                MetaFieldKind.Hosts, MetaFieldKind.Policy -> {
                    val map = parsePairs(text)
                    if (map.isEmpty()) removePath(result, field.path)
                    else setPath(result, field.path, map)
                }
            }
        }
        return result
    }

    private fun readValue(root: Map<*, *>?, field: MetaField): String {
        val value = getPath(root, field.path)
        return when (field.kind) {
            MetaFieldKind.Bool -> when (value) {
                is Boolean -> value.toString()
                is String -> value.trim().lowercase()
                    .takeIf { it == "true" || it == "false" }
                else -> null
            } ?: field.defaultValue.ifEmpty { "false" }
            MetaFieldKind.TriState -> value?.toString()
                ?: field.defaultValue.ifEmpty { "inherit" }
            MetaFieldKind.Text, MetaFieldKind.Number, MetaFieldKind.Choice ->
                value?.toString() ?: field.defaultValue
            MetaFieldKind.Lines -> listText(value)
            MetaFieldKind.Hosts, MetaFieldKind.Policy -> mapText(value)
        }
    }

    /**
     * Normalizes the sniffer protocol keys to the uppercase spelling mihomo
     * documents. A profile may use a different case; keeping both spellings
     * would make the merged config resolve to the same sniffer type twice.
     */
    private fun normalizeSniffer(config: Map<*, *>?): Map<*, *>? {
        if (config == null) return null
        val sniffer = config["sniffer"] as? Map<*, *> ?: return config
        val sniff = sniffer["sniff"] as? Map<*, *> ?: return config
        val normalizedSniffer = linkedMapOf<String, Any?>()
        sniffer.forEach { (key, value) -> normalizedSniffer[key.toString()] = value }
        normalizedSniffer["sniff"] = normalizeSniffMap(sniff)
        val result = linkedMapOf<String, Any?>()
        config.forEach { (key, value) -> result[key.toString()] = value }
        result["sniffer"] = normalizedSniffer
        return result
    }

    private fun normalizeSnifferInPlace(config: MutableMap<String, Any?>) {
        val sniffer = config["sniffer"] as? MutableMap<*, *> ?: return
        val sniff = sniffer["sniff"] as? MutableMap<*, *> ?: return
        @Suppress("UNCHECKED_CAST")
        val mutableSniff = sniff as MutableMap<String, Any?>
        val normalized = normalizeSniffMap(mutableSniff)
        mutableSniff.clear()
        mutableSniff.putAll(normalized)
    }

    private fun normalizeSniffMap(sniff: Map<*, *>): MutableMap<String, Any?> {
        val normalized = linkedMapOf<String, Any?>()
        sniff.forEach { (key, value) ->
            val name = key.toString()
            if (name != name.uppercase()) {
                val upper = name.uppercase()
                if (!normalized.containsKey(upper)) normalized[upper] = value
            }
        }
        sniff.forEach { (key, value) ->
            val name = key.toString()
            if (name == name.uppercase()) normalized[name] = value
        }
        return normalized
    }

    private fun getPath(root: Map<*, *>?, path: List<String>): Any? {
        var current: Any? = root
        for (key in path) {
            current = (current as? Map<*, *>)?.get(key) ?: return null
        }
        return current
    }

    private fun setPath(root: MutableMap<String, Any?>, path: List<String>, value: Any?) {
        var current = root
        path.dropLast(1).forEach { key ->
            val next = current[key] as? MutableMap<*, *>
            current = if (next != null) {
                @Suppress("UNCHECKED_CAST")
                next as MutableMap<String, Any?>
            } else {
                val created = linkedMapOf<String, Any?>()
                current[key] = created
                created
            }
        }
        current[path.last()] = value
    }

    private fun removePath(root: MutableMap<String, Any?>, path: List<String>) {
        val parents = mutableListOf<Pair<MutableMap<String, Any?>, String>>()
        var current = root
        path.dropLast(1).forEach { key ->
            val next = current[key] as? MutableMap<*, *> ?: return
            @Suppress("UNCHECKED_CAST")
            val nextMap = next as MutableMap<String, Any?>
            parents += current to key
            current = nextMap
        }
        current.remove(path.last())
        parents.asReversed().forEach { (parent, key) ->
            val child = parent[key] as? Map<*, *>
            if (child != null && child.isEmpty()) parent.remove(key) else return
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun mutableCopy(value: Any?): MutableMap<String, Any?>? = when (value) {
        is Map<*, *> -> linkedMapOf<String, Any?>().apply {
            value.forEach { (key, item) -> this[key.toString()] = mutableCopyValue(item) }
        }
        else -> null
    }

    private fun mutableCopyValue(value: Any?): Any? = when (value) {
        is Map<*, *> -> linkedMapOf<String, Any?>().apply {
            value.forEach { (key, item) -> this[key.toString()] = mutableCopyValue(item) }
        }
        is List<*> -> value.map { mutableCopyValue(it) }.toMutableList()
        else -> value
    }

    private fun listText(value: Any?): String = when (value) {
        is List<*> -> value.joinToString("\n") { it?.toString().orEmpty() }
        is String -> value
        else -> ""
    }

    private fun mapText(value: Any?): String {
        val map = value as? Map<*, *> ?: return ""
        return map.entries.joinToString("\n") { (key, item) ->
            val text = when (item) {
                is List<*> -> item.joinToString(",") { it?.toString().orEmpty() }
                null -> ""
                else -> item.toString()
            }
            if (text.isBlank()) key.toString() else "${key} $text"
        }
    }

    private fun parsePairs(text: String): MutableMap<String, Any?> {
        val result = linkedMapOf<String, Any?>()
        text.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val parts = trimmed.split(Regex("\\s+"), limit = 2)
            if (parts.size < 2) return@forEach
            val key = parts[0]
            val items = parts[1].split(',').map { it.trim() }.filter { it.isNotEmpty() }
            if (key.isNotEmpty() && items.isNotEmpty()) {
                result[key] = if (items.size == 1) items[0] else items
            }
        }
        return result
    }
}
