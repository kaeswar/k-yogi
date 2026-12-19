package com.kyogi

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Donation {
    const val UPI_ID = "kaeswar@okicici"
    private const val PAYEE = "K-Yogi"

    fun openUpiApp(context: Context) {
        val uri = Uri.parse("upi://pay?pa=$UPI_ID&pn=${Uri.encode(PAYEE)}&cu=INR&tn=${Uri.encode("Support K-Yogi")}")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No UPI app found. Copy the UPI ID instead.", Toast.LENGTH_LONG).show()
        }
    }

    fun copyId(context: Context) {
        context.getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("UPI ID", UPI_ID))
        Toast.makeText(context, "UPI ID copied", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun DonationDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Support K-Yogi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("If K-Yogi helps your practice, you can support it with any amount through UPI.")
                Text(Donation.UPI_ID, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = { TextButton(onClick = { Donation.openUpiApp(context) }) { Text("Pay with UPI app") } },
        dismissButton = { TextButton(onClick = { Donation.copyId(context) }) { Text("Copy") } },
    )
}
