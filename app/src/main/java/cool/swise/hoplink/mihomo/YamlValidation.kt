package cool.swise.hoplink.mihomo

import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.error.MarkedYAMLException
import org.yaml.snakeyaml.error.YAMLException

/**
 * Parses [content] as a YAML mapping and returns a readable error with the
 * line and column of the problem, or null when the document is valid.
 */
internal fun validateYamlDocument(content: String): String? {
    return try {
        val parsed = Yaml().load<Any?>(content)
        when (parsed) {
            is Map<*, *> -> null
            null -> "配置为空"
            else -> "配置根节点必须是映射"
        }
    } catch (e: MarkedYAMLException) {
        val mark = e.problemMark
        val detail = e.problem ?: "YAML 语法错误"
        if (mark == null) {
            detail
        } else {
            "第 ${mark.line + 1} 行，第 ${mark.column + 1} 列：$detail"
        }
    } catch (e: YAMLException) {
        e.message ?: "YAML 解析失败"
    }
}
