package cool.swise.zyvralis.di

import android.content.Context
import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.mihomo.ControllerEndpoint
import cool.swise.zyvralis.mihomo.MihomoApiClient
import cool.swise.zyvralis.mihomo.MihomoConfigManager
import cool.swise.zyvralis.service.ProxyVpnService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MihomoModule {

    @Provides
    @Singleton
    fun provideMihomoApiClient(settings: SettingsStore): MihomoApiClient =
        MihomoApiClient {
            ProxyVpnService.controllerEndpoint.value
                ?: ControllerEndpoint(
                    port = settings.ensureControllerPort(),
                    secret = settings.ensureControllerSecret()
                )
        }

    @Provides
    @Singleton
    fun provideMihomoConfigManager(
        @ApplicationContext context: Context
    ): MihomoConfigManager = MihomoConfigManager(context)
}
