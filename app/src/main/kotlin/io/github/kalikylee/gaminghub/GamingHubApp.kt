package io.github.kalikylee.gaminghub

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.kalikylee.gaminghub.domain.classify.AutoUpdateCatalog
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class GamingHubApp : Application() {

    @Inject
    lateinit var autoUpdateCatalog: AutoUpdateCatalog

    override fun onCreate() {
        super.onCreate()
        // Só faz algo se a pessoa ligou "Atualizar sozinho" em Ajustes, e no máximo uma vez por dia.
        // Falhas (sem internet, assinatura inválida...) não derrubam o app.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                autoUpdateCatalog.runIfDue()
            } catch (e: Exception) {
                // Sem catálogo novo, vale o que já está em uso.
            }
        }
    }
}
