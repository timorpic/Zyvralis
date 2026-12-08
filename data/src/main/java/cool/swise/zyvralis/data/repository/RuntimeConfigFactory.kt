package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.mihomo.MihomoConfigManager
import cool.swise.zyvralis.mihomo.Profile
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Builds the runtime YAML from the current settings.
 *
 * Every caller that starts, reloads or validates a profile goes through here,
 * so the controller secret, live preferences and runtime file location have a
 * single source.
 */
@Singleton
class RuntimeConfigFactory @Inject constructor(
    private val settings: SettingsStore,
    private val configManager: MihomoConfigManager
) {

    suspend fun prepare(profile: Profile, httpProxyPort: Int? = null): File {
        val current = settings.snapshot.first()
        return configManager.prepareRuntimeConfig(
            profile = profile,
            controllerPort = settings.ensureControllerPort(),
            controllerSecret = settings.ensureControllerSecret(),
            allowLan = current.allowLan,
            ipv6 = current.ipv6,
            logLevel = current.logLevel,
            ageSecretKey = profile.ageSecretKey?.takeIf { it.isNotBlank() } ?: current.ageSecretKey,
            httpProxyPort = httpProxyPort,
            controllerHost = if (current.controllerLanAccess) "0.0.0.0" else "127.0.0.1"
        ).getOrThrow()
    }

    suspend fun prepareFromContent(
        content: String,
        runtimeFile: File,
        override: Map<*, *>? = null,
        ageSecretKey: String? = null
    ): File {
        val current = settings.snapshot.first()
        return configManager.prepareRuntimeConfigFromContent(
            content = content,
            controllerPort = settings.ensureControllerPort(),
            controllerSecret = settings.ensureControllerSecret(),
            allowLan = current.allowLan,
            ipv6 = current.ipv6,
            logLevel = current.logLevel,
            ageSecretKey = ageSecretKey?.takeIf { it.isNotBlank() } ?: current.ageSecretKey,
            runtimeFile = runtimeFile,
            override = override
        ).getOrThrow()
    }
}
