package com.neighborly.thinkfirst.service

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Exports compressed diagnostic logs into a `.zip` file and opens the user's email
 * client pre-filled with the support recipient, device subject, and `.zip` attachment.
 */
object DiagnosticLogSharer {

    const val SUPPORT_EMAIL = "kabadwalvaibhav@gmail.com"

    suspend fun shareLogsViaEmail(
        context: Context,
        monitoredModes: Map<String, MonitoringMode>,
        lightCooldownSeconds: Long,
    ) {
        val zipFile = withContext(Dispatchers.IO) {
            runCatching {
                DiagnosticLogger.exportCompressedLogs(
                    context = context,
                    monitoredModes = monitoredModes,
                    lightCooldownSeconds = lightCooldownSeconds,
                )
            }.getOrNull()
        }

        if (zipFile == null || !zipFile.exists()) {
            Toast.makeText(
                context,
                context.getString(R.string.diag_export_failed),
                Toast.LENGTH_LONG,
            ).show()
            return
        }

        val authority = "${context.packageName}.fileprovider"
        val uri = runCatching {
            FileProvider.getUriForFile(context, authority, zipFile)
        }.getOrNull()

        if (uri == null) {
            Toast.makeText(
                context,
                context.getString(R.string.diag_export_failed),
                Toast.LENGTH_LONG,
            ).show()
            return
        }

        val subject = context.getString(
            R.string.diag_email_subject,
            "${Build.MANUFACTURER} ${Build.MODEL}",
            Build.VERSION.RELEASE,
        )
        val body = context.getString(R.string.diag_email_body)

        val emailIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, zipFile.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(
            emailIntent,
            context.getString(R.string.diag_email_chooser_title),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val launched = runCatching {
            context.startActivity(chooser)
        }.isSuccess

        if (!launched) {
            Toast.makeText(
                context,
                context.getString(R.string.diag_no_email_app),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}
