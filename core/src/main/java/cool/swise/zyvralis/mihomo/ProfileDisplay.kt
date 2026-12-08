package cool.swise.zyvralis.mihomo

import cool.swise.zyvralis.i18n.t

/** Display name that follows the current language for the built-in profile. */
fun Profile.displayName(): String = if (builtin) t("内置直连配置") else name
