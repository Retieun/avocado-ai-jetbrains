package dev.avocado.ai.settings

import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPasswordField
import com.intellij.ui.components.JBTextField
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JSpinner
import javax.swing.SpinnerNumberModel

class AvocadoConfigurable : Configurable {
    private val settings = AvocadoSettingsState.getInstance()
    private val credentials = CredentialService()
    private val apiKeyField = JBPasswordField()
    private val modelField = JBTextField()
    private val timeoutSpinner = JSpinner(SpinnerNumberModel(30, 5, 180, 1))

    override fun getDisplayName(): String = "Avocado AI"

    override fun createComponent(): JComponent {
        val panel = JPanel(GridBagLayout())
        val c = GridBagConstraints().apply {
            fill = GridBagConstraints.HORIZONTAL
            weightx = 1.0
            insets.set(6, 6, 6, 6)
        }

        fun addRow(row: Int, label: String, component: JComponent) {
            c.gridx = 0
            c.gridy = row
            c.weightx = 0.0
            panel.add(JBLabel(label), c)
            c.gridx = 1
            c.weightx = 1.0
            panel.add(component, c)
        }

        addRow(0, "OpenAI API key", apiKeyField)
        addRow(1, "Model", modelField)
        addRow(2, "Timeout seconds", timeoutSpinner)

        c.gridx = 0
        c.gridy = 3
        c.gridwidth = 2
        panel.add(
            JBLabel("Avocado AI sends the current function, current file imports, and file metadata only."),
            c
        )
        reset()
        return panel
    }

    override fun isModified(): Boolean =
        String(apiKeyField.password) != (credentials.getApiKey() ?: "") ||
            modelField.text != settings.model ||
            timeoutSpinner.value as Int != settings.timeoutSeconds

    override fun apply() {
        credentials.setApiKey(String(apiKeyField.password))
        settings.model = modelField.text
        settings.timeoutSeconds = timeoutSpinner.value as Int
    }

    override fun reset() {
        apiKeyField.text = credentials.getApiKey() ?: ""
        modelField.text = settings.model
        timeoutSpinner.value = settings.timeoutSeconds
    }
}
