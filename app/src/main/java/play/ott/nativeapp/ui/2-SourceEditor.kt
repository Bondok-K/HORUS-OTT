package play.ott.nativeapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import play.ott.nativeapp.AppTransportPolicy
import play.ott.nativeapp.R
import play.ott.nativeapp.core.SourceConfig
import play.ott.nativeapp.core.SourceKind
import java.net.URI
import java.util.UUID

/**
 * Add or edit a provider account as a full-screen, login-style page.
 *
 * The form keeps the original fields, order, validation and save contract; only the
 * presentation changes: a Horus OTT branded header, a single card, and a primary
 * full-width action at the bottom of the card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SourceEditor(
    original: SourceConfig?,
    onDismiss: () -> Unit,
    onSave: (SourceConfig) -> Unit,
) {
    val id = rememberSaveable(original?.id) { original?.id ?: UUID.randomUUID().toString() }
    val localSource = original != null && !isHttpUrl(original.url)
    var enteredName by rememberSaveable(id) { mutableStateOf(original?.name.orEmpty()) }
    var nameWasEdited by rememberSaveable(id) { mutableStateOf(false) }
    // An untouched generated label follows locale changes, including Activity recreation.
    // Explicit input remains saveable even when it exactly matches an older translation.
    val name = if (!nameWasEdited && original?.nameMessage != null && !original.nameIsUserDefined) original.name else enteredName
    var kind by rememberSaveable(id) { mutableStateOf(original?.kind ?: SourceKind.M3U) }
    var url by rememberSaveable(id) { mutableStateOf(original?.url.orEmpty()) }
    var username by rememberSaveable(id) { mutableStateOf(original?.username.orEmpty()) }
    var password by rememberSaveable(id) { mutableStateOf(original?.password.orEmpty()) }
    var mac by rememberSaveable(id) { mutableStateOf(original?.mac.orEmpty()) }
    var epgUrl by rememberSaveable(id) { mutableStateOf(original?.epgUrl.orEmpty()) }
    var catchupHours by rememberSaveable(id) {
        mutableStateOf(original?.catchupDaysFallback?.takeIf { it > 0 }?.times(24)?.toString().orEmpty())
    }
    var headers by rememberSaveable(id) { mutableStateOf(original?.headers?.entries?.joinToString("\n") { "${it.key}: ${it.value}" }.orEmpty()) }
    var showPassword by rememberSaveable(id) { mutableStateOf(false) }
    var validation by rememberSaveable(id) { mutableStateOf<Int?>(null) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().tvRemoteInput(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    BrandHeader()
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = if (original == null) stringResource(R.string.dialog_source_add_title) else stringResource(R.string.dialog_source_edit_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.dialog_source_intro),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SourceKind.entries.filter { it != SourceKind.LOCAL }.forEach { option ->
                                    FilterChip(
                                        selected = kind == option,
                                        onClick = { kind = option },
                                        enabled = !localSource,
                                        label = { Text(option.label(), fontWeight = if (kind == option) FontWeight.Bold else FontWeight.Medium) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                    )
                                }
                            }
                            HorusField(
                                value = name,
                                onValueChange = { enteredName = it; nameWasEdited = true },
                                label = stringResource(R.string.dialog_source_name),
                            )
                            HorusField(
                                value = if (localSource) {
                                    if (original.url.startsWith("content://")) stringResource(R.string.dialog_source_local_file) else stringResource(R.string.dialog_source_demo)
                                } else {
                                    url
                                },
                                onValueChange = { url = it },
                                readOnly = localSource,
                                label = if (kind == SourceKind.M3U) stringResource(R.string.dialog_source_playlist_url) else stringResource(R.string.dialog_source_server_url),
                                placeholder = stringResource(R.string.dialog_source_url_example),
                                keyboardType = KeyboardType.Uri,
                            )
                            if (kind == SourceKind.XTREAM) {
                                HorusField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = stringResource(R.string.dialog_source_username),
                                )
                                HorusField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = stringResource(R.string.dialog_source_password),
                                    keyboardType = KeyboardType.Password,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailing = {
                                        TextButton(onClick = { showPassword = !showPassword }) {
                                            Text(
                                                text = if (showPassword) stringResource(R.string.dialog_hide) else stringResource(R.string.dialog_show),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    },
                                )
                            }
                            if (kind == SourceKind.STALKER) {
                                HorusField(
                                    value = mac,
                                    onValueChange = { mac = it },
                                    label = stringResource(R.string.dialog_source_mac),
                                    placeholder = stringResource(R.string.dialog_source_mac_example),
                                    supporting = stringResource(R.string.dialog_source_mac_hint),
                                )
                            }
                            HorusField(
                                value = epgUrl,
                                onValueChange = { epgUrl = it },
                                label = stringResource(R.string.dialog_source_epg),
                                keyboardType = KeyboardType.Uri,
                            )
                            if (kind == SourceKind.M3U) {
                                HorusField(
                                    value = catchupHours,
                                    onValueChange = { catchupHours = it },
                                    label = stringResource(R.string.dialog_source_archive_hours),
                                    supporting = stringResource(R.string.dialog_source_archive_hint),
                                    keyboardType = KeyboardType.Decimal,
                                )
                            }
                            HorusField(
                                value = headers,
                                onValueChange = { headers = it },
                                label = stringResource(R.string.dialog_source_headers),
                                placeholder = stringResource(R.string.dialog_source_headers_example),
                                supporting = stringResource(R.string.dialog_source_headers_hint),
                                minLines = 2,
                                maxLines = 4,
                            )
                            validation?.let {
                                Text(
                                    text = stringResource(it),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 50.dp)) {
                                    Text(stringResource(R.string.dialog_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                                }
                                ActionButton(
                                    text = if (original == null) stringResource(R.string.dialog_add) else stringResource(R.string.dialog_save),
                                    selected = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val cleanUrl = url.trim()
                                        val parsedHeaders = parseHeaders(headers)
                                        val hours = if (catchupHours.isBlank()) 0.0 else catchupHours.trim().replace(',', '.').toDoubleOrNull()
                                        validation = when {
                                            name.isBlank() -> R.string.dialog_validation_name
                                            !isAllowedNetworkUrl(cleanUrl) && !(localSource && cleanUrl == original.url) ->
                                                if (AppTransportPolicy.current.allowInsecureHttp) R.string.dialog_validation_source_http
                                                else R.string.dialog_validation_source_https
                                            kind == SourceKind.XTREAM && (username.isBlank() || password.isBlank()) -> R.string.dialog_validation_credentials
                                            kind == SourceKind.STALKER && !Regex("(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}").matches(mac.trim()) -> R.string.dialog_validation_mac
                                            epgUrl.isNotBlank() && !isAllowedNetworkUrl(epgUrl.trim()) ->
                                                if (AppTransportPolicy.current.allowInsecureHttp) R.string.dialog_validation_epg_http
                                                else R.string.dialog_validation_epg_https
                                            parsedHeaders == null -> R.string.dialog_validation_headers
                                            kind == SourceKind.M3U && (hours == null || !hours.isFinite() || hours < 0) -> R.string.dialog_validation_archive
                                            else -> null
                                        }
                                        if (validation == null) {
                                            val source = original ?: SourceConfig(id, name.trim(), kind, cleanUrl)
                                            onSave(source.copy(id = id, name = name.trim(), kind = kind, url = cleanUrl,
                                                nameMessage = if (nameWasEdited) null else source.nameMessage,
                                                nameIsUserDefined = source.nameIsUserDefined || nameWasEdited,
                                                username = username.trim(), password = password, mac = mac.trim(), epgUrl = epgUrl.trim(),
                                                headers = parsedHeaders.orEmpty(), catchupDaysFallback = if (kind == SourceKind.M3U) requireNotNull(hours) / 24.0 else source.catchupDaysFallback))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Horus OTT wordmark built from text and shapes: no third-party logo or artwork. */
@Composable
private fun BrandHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(52.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "H",
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                style = MaterialTheme.typography.titleLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BrandDash(MaterialTheme.colorScheme.primary)
                BrandDash(MaterialTheme.colorScheme.secondary)
                BrandDash(MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun BrandDash(color: Color) {
    Box(modifier = Modifier.width(22.dp).height(3.dp).background(color, RoundedCornerShape(2.dp)))
}

@Composable
private fun horusFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedContainerColor = MaterialTheme.colorScheme.background,
    unfocusedContainerColor = MaterialTheme.colorScheme.background,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun HorusField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    supporting: String? = null,
    readOnly: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = 1,
) {
    val placeholderText = placeholder
    val supportingText = supporting
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholderText == null) null else ({ Text(placeholderText) }),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        trailingIcon = trailing,
        supportingText = if (supportingText == null) null else ({ Text(supportingText) }),
        readOnly = readOnly,
        singleLine = maxLines == 1,
        minLines = minLines,
        maxLines = maxLines,
        shape = RoundedCornerShape(14.dp),
        colors = horusFieldColors(),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun SourceKind.label(): String = when (this) {
    SourceKind.M3U -> stringResource(R.string.dialog_source_kind_m3u)
    SourceKind.XTREAM -> stringResource(R.string.dialog_source_kind_xtream)
    SourceKind.STALKER -> stringResource(R.string.dialog_source_kind_stalker)
    SourceKind.LOCAL -> stringResource(R.string.local_videos)
}

private fun isHttpUrl(value: String): Boolean = runCatching {
    val uri = URI(value)
    uri.scheme in listOf("http", "https") && !uri.host.isNullOrBlank()
}.getOrDefault(false)

private fun isAllowedNetworkUrl(value: String): Boolean = isHttpUrl(value) &&
    runCatching { AppTransportPolicy.current.requireHttpUrl(value) }.isSuccess

private fun parseHeaders(text: String): Map<String, String>? {
    val result = linkedMapOf<String, String>()
    for (line in text.lines().filter { it.isNotBlank() }) {
        val delimiter = line.indexOf(':')
        if (delimiter <= 0) return null
        val key = line.substring(0, delimiter).trim()
        val value = line.substring(delimiter + 1).trim()
        if (!Regex("[!#$%&'*+.^_`|~0-9A-Za-z-]+").matches(key) || value.contains('\r') || value.contains('\n')) return null
        result[key] = value
    }
    return result
}
