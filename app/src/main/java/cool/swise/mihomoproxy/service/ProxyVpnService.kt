package cool.swise.mihomoproxy.service

import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.lifecycle.LifecycleService

class ProxyVpnService : LifecycleService() {

    override fun onBind(intent: Intent): IBinder? {
        return super.onBind(intent)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "ProxyVpnService started")
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDestroy() {
        Log.d(TAG, "ProxyVpnService destroyed")
        super.onDestroy()
    }

    private companion object {
        const val TAG = "ProxyVpnService"
    }
}
