package io.github.vulturetone.ollamalink

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@Service(Service.Level.APP)
@State(name = "OllamaLinkSettings", storages = [Storage("ollama-link.xml")])
class OllamaLinkSettings : PersistentStateComponent<OllamaLinkSettings.Data> {
    class Data {
        var enabled: Boolean = true
        var url: String = "http://localhost:11434"
        var model: String = "qwen2.5-coder:7b"
        var debounceMs: Int = 180
        var maxTokens: Int = 96
        var contextChars: Int = 4000
        var singleLine: Boolean = true
        /** One stop token per line; `\n` stands for a newline. */
        var stopTokens: String = ""
    }

    private var data = Data()

    override fun getState(): Data = data

    override fun loadState(state: Data) {
        data = state
    }

    companion object {
        fun getInstance(): OllamaLinkSettings = ApplicationManager.getApplication().getService(OllamaLinkSettings::class.java)
    }
}
