package dev.avocado.ai.actions

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.ui.Messages
import com.intellij.psi.PsiDocumentManager
import com.jetbrains.python.psi.PyFile
import dev.avocado.ai.files.TestFileInserter
import dev.avocado.ai.generation.PythonFunctionContext
import dev.avocado.ai.openai.OpenAiClient
import dev.avocado.ai.psi.PythonFunctionReader
import dev.avocado.ai.psi.ReadResult
import dev.avocado.ai.settings.AvocadoSettingsState
import dev.avocado.ai.settings.CredentialService
import dev.avocado.ai.ui.GeneratedTestsDialog

class GenerateTestsAction : AnAction() {
    private val reader = PythonFunctionReader()
    private val openAiClient = OpenAiClient()
    private val credentials = CredentialService()

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val project = e.project
        val editor = e.getData(CommonDataKeys.EDITOR)
        val psiFile = e.getData(CommonDataKeys.PSI_FILE)
        e.presentation.isEnabledAndVisible = project != null && editor != null && psiFile is PyFile
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val psiFile = PsiDocumentManager.getInstance(project).getPsiFile(editor.document) ?: return

        val context = when (val result = reader.read(project, editor, psiFile)) {
            is ReadResult.Context -> result.context
            is ReadResult.Unsupported -> {
                Messages.showWarningDialog(project, result.message, "Avocado AI")
                return
            }
        }

        val apiKey = credentials.getApiKey()
        if (apiKey == null) {
            Messages.showWarningDialog(project, "Configure your OpenAI API key in Settings | Avocado AI.", "Avocado AI")
            return
        }

        val sourceFile = psiFile.virtualFile
        if (sourceFile == null) {
            Messages.showWarningDialog(project, "Avocado AI could not resolve the current source file.", "Avocado AI")
            return
        }

        generateInBackground(project, sourceFile, context, apiKey)
    }

    private fun generateInBackground(
        project: com.intellij.openapi.project.Project,
        sourceFile: VirtualFile,
        context: PythonFunctionContext,
        apiKey: String,
    ) {
        ProgressManager.getInstance().run(object : Task.Backgroundable(project, "Generating pytest tests with Avocado AI", true) {
            private var generatedCode: String? = null
            private var error: Throwable? = null

            override fun run(indicator: ProgressIndicator) {
                try {
                    indicator.text = "Calling OpenAI"
                    generatedCode = generate(context, apiKey)
                } catch (throwable: Throwable) {
                    error = throwable
                }
            }

            override fun onSuccess() {
                error?.let {
                    Messages.showErrorDialog(project, it.message ?: "Failed to generate tests.", "Avocado AI")
                    return
                }
                val code = generatedCode ?: return
                val dialog = GeneratedTestsDialog(
                    project = project,
                    initialCode = code,
                    onInsert = { insertGeneratedTests(project, sourceFile, it) },
                    onRegenerate = { generate(context, apiKey) },
                )
                dialog.show()
            }
        })
    }

    private fun generate(context: PythonFunctionContext, apiKey: String): String {
        val settings = AvocadoSettingsState.getInstance()
        return openAiClient.generateTests(apiKey, settings.model, settings.timeoutSeconds, context)
    }

    private fun insertGeneratedTests(project: com.intellij.openapi.project.Project, sourceFile: VirtualFile, generatedCode: String) {
        ApplicationManager.getApplication().invokeLater {
            val target = TestFileInserter().insert(project, sourceFile, generatedCode)
            Messages.showInfoMessage(project, "Inserted tests into ${target.path}.", "Avocado AI")
        }
    }
}
