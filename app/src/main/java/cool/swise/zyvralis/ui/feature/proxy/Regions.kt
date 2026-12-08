package cool.swise.zyvralis.ui.feature.proxy

/**
 * Infers a country or region from a node name.
 *
 * Node names come from subscriptions, so the result is a best-effort label and
 * is only returned when the name contains an unambiguous token. Callers must
 * treat a null result as "unknown" rather than guessing.
 */
object Regions {

    private val names = listOf(
        "香港" to "香港",
        "Hong Kong" to "香港",
        "台湾" to "台湾",
        "臺灣" to "台湾",
        "Taiwan" to "台湾",
        "日本" to "日本",
        "Japan" to "日本",
        "东京" to "日本",
        "大阪" to "日本",
        "新加坡" to "新加坡",
        "Singapore" to "新加坡",
        "狮城" to "新加坡",
        "美国" to "美国",
        "United States" to "美国",
        "洛杉矶" to "美国",
        "圣何塞" to "美国",
        "西雅图" to "美国",
        "纽约" to "美国",
        "韩国" to "韩国",
        "Korea" to "韩国",
        "首尔" to "韩国",
        "英国" to "英国",
        "United Kingdom" to "英国",
        "伦敦" to "英国",
        "德国" to "德国",
        "Germany" to "德国",
        "法兰克福" to "德国",
        "法国" to "法国",
        "France" to "法国",
        "巴黎" to "法国",
        "荷兰" to "荷兰",
        "Netherlands" to "荷兰",
        "阿姆斯特丹" to "荷兰",
        "俄罗斯" to "俄罗斯",
        "Russia" to "俄罗斯",
        "加拿大" to "加拿大",
        "Canada" to "加拿大",
        "澳大利亚" to "澳大利亚",
        "Australia" to "澳大利亚",
        "印度" to "印度",
        "India" to "印度",
        "土耳其" to "土耳其",
        "Turkey" to "土耳其",
        "巴西" to "巴西",
        "Brazil" to "巴西",
        "马来西亚" to "马来西亚",
        "Malaysia" to "马来西亚",
        "泰国" to "泰国",
        "Thailand" to "泰国",
        "越南" to "越南",
        "Vietnam" to "越南",
        "菲律宾" to "菲律宾",
        "Philippines" to "菲律宾",
        "印度尼西亚" to "印度尼西亚",
        "Indonesia" to "印度尼西亚",
        "阿联酋" to "阿联酋",
        "UAE" to "阿联酋",
        "迪拜" to "阿联酋"
    )

    private val codes = listOf(
        "HK" to "香港",
        "TW" to "台湾",
        "JP" to "日本",
        "SG" to "新加坡",
        "US" to "美国",
        "KR" to "韩国",
        "UK" to "英国",
        "GB" to "英国",
        "DE" to "德国",
        "FR" to "法国",
        "NL" to "荷兰",
        "RU" to "俄罗斯",
        "CA" to "加拿大",
        "AU" to "澳大利亚",
        "IN" to "印度",
        "TR" to "土耳其",
        "BR" to "巴西",
        "MY" to "马来西亚",
        "TH" to "泰国",
        "VN" to "越南",
        "PH" to "菲律宾",
        "ID" to "印度尼西亚",
        "AE" to "阿联酋"
    )

    fun infer(nodeName: String): String? {
        names.firstOrNull { (token, _) -> nodeName.contains(token, ignoreCase = true) }
            ?.let { return it.second }

        codes.firstOrNull { (code, _) ->
            Regex("(?<![A-Za-z])${Regex.escape(code)}(?![A-Za-z])", RegexOption.IGNORE_CASE)
                .containsMatchIn(nodeName)
        }?.let { return it.second }

        return null
    }
}
