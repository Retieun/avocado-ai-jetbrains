package dev.avocado.ai.settings

import com.intellij.credentialStore.CredentialAttributes
import com.intellij.credentialStore.Credentials
import com.intellij.ide.passwordSafe.PasswordSafe

class CredentialService {
    private val attributes = CredentialAttributes("AvocadoAI.OpenAI.ApiKey")

    fun getApiKey(): String? = PasswordSafe.instance.get(attributes)?.getPasswordAsString()?.takeIf { it.isNotBlank() }

    fun setApiKey(apiKey: String) {
        val credentials = if (apiKey.isBlank()) null else Credentials("OpenAI API Key", apiKey)
        PasswordSafe.instance.set(attributes, credentials)
    }
}
