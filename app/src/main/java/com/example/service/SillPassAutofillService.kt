package com.example.service

import android.app.PendingIntent
import android.app.assist.AssistStructure
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillContext
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.data.local.PasswordEntity
import com.example.data.local.SillPassDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SillPassAutofillService : AutofillService() {

    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        val fillContexts: List<FillContext> = request.fillContexts
        val latestStructure: AssistStructure = fillContexts.lastOrNull()?.structure ?: return callback.onSuccess(null)

        val parser = ParsedStructure()
        parser.parse(latestStructure)

        if (parser.usernameId == null && parser.passwordId == null) {
            callback.onSuccess(null)
            return
        }

        val packageName = latestStructure.activityComponent?.packageName ?: ""

        scope.launch {
            try {
                val db = SillPassDatabase.getDatabase(applicationContext)
                val allPasswords = db.passwordDao().getAllPasswords().first()

                // Filter passwords matching package or website URL or fallback to top passwords
                val matchedPasswords = filterMatchingPasswords(allPasswords, packageName, parser.domainHint)

                val responseBuilder = FillResponse.Builder()

                val displayEntries = if (matchedPasswords.isNotEmpty()) matchedPasswords else allPasswords.take(3)

                for (passwordEntity in displayEntries) {
                    val datasetBuilder = Dataset.Builder()

                    val remoteViews = RemoteViews(applicationContext.packageName, android.R.layout.simple_list_item_2).apply {
                        setTextViewText(android.R.id.text1, passwordEntity.title)
                        setTextViewText(android.R.id.text2, "${passwordEntity.username} • SillPass")
                    }

                    var addedAny = false

                    parser.usernameId?.let { uId ->
                        datasetBuilder.setValue(uId, AutofillValue.forText(passwordEntity.username), remoteViews)
                        addedAny = true
                    }

                    parser.passwordId?.let { pId ->
                        datasetBuilder.setValue(pId, AutofillValue.forText(passwordEntity.password), remoteViews)
                        addedAny = true
                    }

                    if (addedAny) {
                        responseBuilder.addDataset(datasetBuilder.build())
                    }
                }

                callback.onSuccess(responseBuilder.build())
            } catch (e: Exception) {
                callback.onSuccess(null)
            }
        }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        callback.onSuccess()
    }

    private fun filterMatchingPasswords(
        passwords: List<PasswordEntity>,
        packageName: String,
        domainHint: String
    ): List<PasswordEntity> {
        val query = domainHint.ifEmpty { packageName }.lowercase()
        return passwords.filter { entry ->
            val titleMatch = entry.title.lowercase().contains(query)
            val urlMatch = entry.websiteUrl.isNotEmpty() && entry.websiteUrl.lowercase().contains(query)
            titleMatch || urlMatch
        }
    }

    private class ParsedStructure {
        var usernameId: AutofillId? = null
        var passwordId: AutofillId? = null
        var domainHint: String = ""

        fun parse(structure: AssistStructure) {
            val nodesCount = structure.windowNodeCount
            for (i in 0 until nodesCount) {
                val node = structure.getWindowNodeAt(i).rootViewNode
                traverseNode(node)
            }
        }

        private fun traverseNode(node: AssistStructure.ViewNode) {
            val hints = node.autofillHints ?: emptyArray()
            val idEntry = node.idEntry?.lowercase() ?: ""
            val hintText = node.hint?.toString()?.lowercase() ?: ""
            val classType = node.className?.lowercase() ?: ""

            if (node.webDomain != null && domainHint.isEmpty()) {
                domainHint = node.webDomain ?: ""
            }

            val isPassword = hints.contains("password") ||
                    idEntry.contains("pass") ||
                    hintText.contains("pass") ||
                    hintText.contains("пароль") ||
                    node.inputType and 0x80 != 0 || // TYPE_TEXT_VARIATION_PASSWORD
                    node.inputType and 0x90 != 0   // TYPE_TEXT_VARIATION_WEB_PASSWORD

            val isUsername = hints.contains("username") ||
                    hints.contains("email") ||
                    idEntry.contains("user") ||
                    idEntry.contains("email") ||
                    idEntry.contains("login") ||
                    hintText.contains("email") ||
                    hintText.contains("login") ||
                    hintText.contains("логин")

            if (isPassword && passwordId == null) {
                passwordId = node.autofillId
            } else if (isUsername && usernameId == null) {
                usernameId = node.autofillId
            }

            for (i in 0 until node.childCount) {
                traverseNode(node.getChildAt(i))
            }
        }
    }
}
