package dev.avocado.ai.ui

import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.components.JBScrollPane
import java.awt.BorderLayout
import java.awt.datatransfer.StringSelection
import javax.swing.Action
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JTextArea

class GeneratedTestsDialog(
    project: Project,
    initialCode: String,
    private val onInsert: (String) -> Unit,
    private val onRegenerate: () -> String,
) : DialogWrapper(project) {
    private val codeArea = JTextArea(initialCode, 24, 88).apply {
        lineWrap = false
        tabSize = 4
    }

    init {
        title = "Avocado AI Generated Tests"
        setOKButtonText("Insert into Test File")
        init()
    }

    override fun createCenterPanel(): JComponent =
        JPanel(BorderLayout()).apply {
            add(JBScrollPane(codeArea), BorderLayout.CENTER)
        }

    override fun createActions(): Array<Action> =
        arrayOf(okAction, CopyAction(), RegenerateAction(), cancelAction)

    override fun doOKAction() {
        onInsert(codeArea.text)
        super.doOKAction()
    }

    private inner class CopyAction : DialogWrapperAction("Copy") {
        override fun doAction(e: java.awt.event.ActionEvent?) {
            CopyPasteManager.getInstance().setContents(StringSelection(codeArea.text))
        }
    }

    private inner class RegenerateAction : DialogWrapperAction("Regenerate") {
        override fun doAction(e: java.awt.event.ActionEvent?) {
            codeArea.text = onRegenerate()
        }
    }
}
