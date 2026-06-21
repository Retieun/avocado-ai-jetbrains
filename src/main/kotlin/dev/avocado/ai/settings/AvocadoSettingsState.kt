package dev.avocado.ai.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@Service(Service.Level.APP)
@State(name = "AvocadoAISettings", storages = [Storage("avocado-ai.xml")])
class AvocadoSettingsState : SimplePersistentStateComponent<AvocadoSettingsState.Settings>(Settings()) {
    class Settings : BaseState() {
        var model by string("gpt-4.1-mini")
        var timeoutSeconds by property(30)
    }

    var model: String
        get() = state.model ?: "gpt-4.1-mini"
        set(value) {
            state.model = value.ifBlank { "gpt-4.1-mini" }
        }

    var timeoutSeconds: Int
        get() = state.timeoutSeconds.coerceAtLeast(5)
        set(value) {
            state.timeoutSeconds = value.coerceAtLeast(5)
        }

    companion object {
        fun getInstance(): AvocadoSettingsState =
            ApplicationManager.getApplication().getService(AvocadoSettingsState::class.java)
    }
}
