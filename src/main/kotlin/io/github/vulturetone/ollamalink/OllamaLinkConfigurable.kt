package io.github.vulturetone.ollamalink

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.bindIntText
import com.intellij.ui.dsl.builder.bindItem
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.columns
import com.intellij.ui.dsl.builder.panel
import javax.swing.JLabel
import javax.swing.JTextField

class OllamaLinkConfigurable : BoundConfigurable("Ollama Link") {
    override fun createPanel(): DialogPanel {
        val s = OllamaLinkSettings.getInstance().state
        // Editable, so a model that is not pulled yet (or Ollama being down) never blocks typing a name.
        val modelBox = ComboBox<String>().apply {
            isEditable = true
            addItem(s.model)
        }
        lateinit var urlField: JTextField
        lateinit var status: JLabel

        fun refresh() {
            val url = urlField.text
            status.text = "Loading models..."
            ApplicationManager.getApplication().executeOnPooledThread {
                val result = runCatching { OllamaClient.listModels(url) }
                ApplicationManager.getApplication().invokeLater({
                    result.onSuccess { names ->
                        val current = modelBox.selectedItem as? String
                        modelBox.removeAllItems()
                        names.forEach(modelBox::addItem)
                        modelBox.selectedItem = current
                        status.text = "${names.size} models available"
                    }.onFailure {
                        status.text = "Could not reach Ollama: ${it.message}"
                    }
                }, ModalityState.any())
            }
        }

        return panel {
            row { checkBox("Enable inline completion").bindSelected(s::enabled) }
            row("Ollama URL:") { urlField = textField().columns(30).bindText(s::url).component }
            row("Model:") {
                cell(modelBox).bindItem({ s.model }, { s.model = it.orEmpty() })
                button("Refresh") { refresh() }
                status = label("").component
            }
            row { comment("Must support fill-in-the-middle, e.g. qwen2.5-coder, starcoder2, codellama") }
            row {
                checkBox("Single-line suggestions").bindSelected(s::singleLine)
                    .comment("Completes the rest of the current line only; nothing is suggested when the next token would be a newline")
            }
            row("Stop tokens:") {
                textArea().applyToComponent { rows = 3 }.columns(30).bindText(s::stopTokens)
                    .comment("One per line; \\n is a newline. Generation stops at the first match, e.g. // to never suggest a comment")
            }
            row("Debounce (ms):") { intTextField(0..5000).bindIntText(s::debounceMs) }
            row("Max tokens:") { intTextField(1..2048).bindIntText(s::maxTokens) }
            row("Context (chars before caret):") { intTextField(200..64000).bindIntText(s::contextChars).comment("0.25 x this value is used as a suffix") }
        }.also { refresh() }
    }
}
