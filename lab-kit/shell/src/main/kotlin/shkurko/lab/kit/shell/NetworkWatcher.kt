package shkurko.lab.kit.shell

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Зовёт [onOnline], когда появился интернет: сеть по умолчанию стала VALIDATED (Android проверил выход наружу).
 * Только на переходе «не было → есть»: onCapabilitiesChanged приходит и от смены уровня сигнала — без этого
 * отправка очереди запускалась бы на каждое такое событие.
 * Сеть уже есть при регистрации — Android сразу присылает её состояние, [onOnline] вызовется и тогда.
 */
internal class NetworkWatcher(private val onOnline: () -> Unit) {
    private val online = AtomicBoolean(false)

    /** На весь процесс: отписываться незачем, сервисы живут, пока жив процесс. */
    fun start(context: Context) {
        // колбэк создаётся здесь, а не полем: в unit-тесте [changed] Android-классы недоступны
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                changed(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
            }

            override fun onLost(network: Network) {
                changed(false)
            }
        }
        context.getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(callback)
    }

    fun changed(validated: Boolean) {
        val was = online.getAndSet(validated)
        if (validated && !was) onOnline()
    }
}
