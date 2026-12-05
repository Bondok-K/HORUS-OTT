package play.ott.nativeapp.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.security.SecureRandom
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import play.ott.nativeapp.R

/**
 * Local-only device identity for the future web portal. Nothing here talks to a server.
 * The ID looks like a MAC address but is not one: Android hides the hardware MAC, so it is
 * derived from the per-device ANDROID_ID (stable across reinstalls, changes on factory reset),
 * with a random fallback. The first byte marks it as locally administered.
 */
internal data class DeviceIdentity(val id: String, val key: String) {
    companion object {
        private const val FILE = "raplay_device"
        fun get(context: Context): DeviceIdentity {
            val app = context.applicationContext
            val prefs = app.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            val id = prefs.getString("mac_id", null)
            val key = prefs.getString("key10", null)
            if (id != null && key != null) return DeviceIdentity(id, key)
            val random = SecureRandom()
            val androidId = runCatching { android.provider.Settings.Secure.getString(app.contentResolver, android.provider.Settings.Secure.ANDROID_ID) }.getOrNull()
            val bytes = if (androidId.isNullOrBlank() || androidId == "9774d56d682e549c") ByteArray(6).also { random.nextBytes(it) }
            else java.security.MessageDigest.getInstance("SHA-256").digest(("raplay:" + androidId).toByteArray()).copyOf(6)
            bytes[0] = ((bytes[0].toInt() and 0xFC) or 0x02).toByte()
            val newId = bytes.joinToString(":") { "%02X".format(it.toInt() and 0xFF) }
            val newKey = (1L + random.nextInt(9)).toString() + (1..9).joinToString("") { random.nextInt(10).toString() }
            prefs.edit().putString("mac_id", newId).putString("key10", newKey).apply()
            return DeviceIdentity(newId, newKey)
        }
    }
}

@Composable
internal fun rememberClockText(): String {
    var text by remember { mutableStateOf(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            text = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
            delay(15_000)
        }
    }
    return text
}

@Composable
internal fun HomeStatusStrip(modifier: Modifier = Modifier) {
    val dash = "-"
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween) {
        val style = MaterialTheme.typography.labelMedium
        Text(stringResource(R.string.activation_status) + ": " + stringResource(R.string.activation_not_activated), style = style)
        Text(stringResource(R.string.activation_expires) + ": " + dash, style = style)
        Text(stringResource(R.string.activation_remaining) + ": " + dash, style = style)
    }
}

@Composable
internal fun KeyBar(
    onAdd: () -> Unit, onFavorites: () -> Unit, onSettings: () -> Unit, onRefresh: () -> Unit, onActivation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = listOf(
        Triple(R.string.key_add_playlist, Color(0xFFE05A5A), onAdd),
        Triple(R.string.key_favorites_manager, Color(0xFF4FC27A), onFavorites),
        Triple(R.string.library_settings, Color(0xFFE6C84A), onSettings),
        Triple(R.string.library_refresh, Color(0xFF5B8CF0), onRefresh),
        Triple(R.string.key_activation, Color(0xFFD0D4D8), onActivation),
    )
    LazyRow(modifier.fillMaxWidth().background(Color(0xFF0A0D24)).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        run {
            items(entries.size) { i ->
                val (label, color, action) = entries[i]
                Card(
                    onClick = action,
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.testTag("key-bar-$i"),
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).background(color, RoundedCornerShape(3.dp)))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(label), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ActivationDialog(onDismiss: () -> Unit, onManage: () -> Unit) {
    val identity = DeviceIdentity.get(LocalContext.current)
    AlertDialog(
        modifier = Modifier.tvRemoteInput(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.key_activation)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.activation_device_id), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(identity.id, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.activation_status) + ": " + stringResource(R.string.activation_not_activated))
                Text(stringResource(R.string.activation_expires) + ": -")
                Text(stringResource(R.string.activation_remaining) + ": -")
                Text(stringResource(R.string.activation_coming_soon), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { ActionButton(stringResource(R.string.dialog_close), onDismiss, Modifier.testTag("activation-close"), selected = true) },
        dismissButton = { ActionButton(stringResource(R.string.manage_title), onManage, Modifier.testTag("activation-manage"), compact = true) },
    )
}

@Composable
internal fun ManagePlaylistsDialog(onDismiss: () -> Unit) {
    val identity = DeviceIdentity.get(LocalContext.current)
    AlertDialog(
        modifier = Modifier.tvRemoteInput(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.manage_title)) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.manage_coming_soon), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.activation_device_id), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(identity.id, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.activation_device_key), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(identity.key, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = { ActionButton(stringResource(R.string.dialog_back), onDismiss, Modifier.testTag("manage-back"), selected = true) },
    )
}
