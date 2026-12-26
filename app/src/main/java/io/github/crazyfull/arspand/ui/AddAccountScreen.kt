package io.github.crazyfull.arspand.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.crazyfull.arspand.R
import io.github.crazyfull.arspand.data.ImportCode
import io.github.crazyfull.arspand.data.Repository
import io.github.crazyfull.arspand.data.Repository.FailureKind
import io.github.crazyfull.arspand.data.Repository.SignInResult
import kotlinx.coroutines.launch

/**
 * The first screen while there is no account: two tabs, the fields typed by hand or an import code (Base64 of a JSON with the
 * server, the user name and the password) pasted from the clipboard. With [reauth] the account is known and only the new
 * password is asked (the server said the old one is not valid any more).
 */
@Composable
fun AddAccountScreen(reauth: Boolean) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val compact = isCompactHeight()
    val focus = LocalFocusManager.current

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var server by rememberSaveable { mutableStateOf(Repository.savedServer) }
    var username by rememberSaveable { mutableStateOf(if (reauth) Repository.savedUsername else "") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var importText by rememberSaveable { mutableStateOf("") }
    var seller by rememberSaveable { mutableStateOf("") }
    var askSeller by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // the fields of the sign-in that is in progress (an import fills them in)
    var pendingServer by remember { mutableStateOf("") }
    var pendingUser by remember { mutableStateOf("") }
    var pendingPassword by remember { mutableStateOf("") }

    val msgFields = stringResource(R.string.error_fields)
    val msgServer = stringResource(R.string.error_server)
    val msgCredentials = stringResource(R.string.error_credentials)
    val msgDisabled = stringResource(R.string.error_disabled)
    val msgTooMany = stringResource(R.string.error_too_many)
    val msgNetwork = stringResource(R.string.error_network)
    val msgServerSide = stringResource(R.string.error_server_side)
    val msgOther = stringResource(R.string.error_other)
    val msgImportInvalid = stringResource(R.string.import_invalid)
    val msgClipboardEmpty = stringResource(R.string.clipboard_empty)

    fun signIn(serverText: String, userText: String, passwordText: String, sellerText: String) {
        if (busy)
            return
        focus.clearFocus()          // the keyboard closes first: the progress and the message stay in sight
        pendingServer = serverText
        pendingUser = userText
        pendingPassword = passwordText
        error = null
        busy = true
        scope.launch {
            val result = Repository.signIn(serverText, userText, passwordText, sellerText)
            busy = false
            when (result) {
                is SignInResult.Success -> {}           // the phase changes and the main screen replaces this one
                is SignInResult.NeedSeller -> askSeller = true
                is SignInResult.Failure -> error = when (result.kind) {
                    FailureKind.InvalidServer -> msgServer
                    FailureKind.InvalidCredentials -> msgCredentials
                    FailureKind.Disabled -> msgDisabled
                    FailureKind.TooManyAttempts -> msgTooMany
                    FailureKind.Network -> msgNetwork
                    FailureKind.Server -> msgServerSide
                    FailureKind.Other -> if (serverText.isEmpty() || userText.isEmpty() || passwordText.isEmpty()) msgFields else msgOther
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(if (compact) 4.dp else 24.dp))
            AppMark(size = if (compact) 56.dp else 72.dp)
            Spacer(Modifier.height(if (compact) 12.dp else 20.dp))
            Text(
                text = stringResource(if (reauth) R.string.reauth_title else R.string.add_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (reauth) stringResource(R.string.reauth_body, username) else stringResource(R.string.add_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(if (compact) 18.dp else 28.dp))

            if (!reauth) {
                Segmented(
                    labels = listOf(stringResource(R.string.tab_manual), stringResource(R.string.tab_import)),
                    selected = tab,
                    onSelect = { tab = it; error = null },
                )
                Spacer(Modifier.height(20.dp))
            }

            if (reauth || tab == 0) {
                if (!reauth) {
                    OutlinedTextField(
                        value = server,
                        onValueChange = { server = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.field_server)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                        shape = MaterialTheme.shapes.medium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.field_username)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                        shape = MaterialTheme.shapes.medium,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.field_password)) },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { signIn(server, username, password, "") }),
                    trailingIcon = {
                        TextButton(onClick = { showPassword = !showPassword }) {
                            Text(stringResource(if (showPassword) R.string.hide_password else R.string.show_password))
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                )
                Spacer(Modifier.height(16.dp))
                // the message sits between the fields and the button, so the keyboard never covers it
                if (error != null) {
                    ErrorBanner(error ?: "")
                    Spacer(Modifier.height(12.dp))
                }
                PrimaryAction(
                    text = stringResource(R.string.action_sign_in),
                    busy = busy,
                    onClick = { signIn(server, username, password, "") },
                )
            } else {
                Text(
                    text = stringResource(R.string.import_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.field_import_code)) },
                    minLines = 4,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    shape = MaterialTheme.shapes.medium,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text ?: ""
                        if (pasted.isBlank()) {
                            error = msgClipboardEmpty
                        } else {
                            importText = pasted.trim()
                            error = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Text(stringResource(R.string.action_paste))
                }
                Spacer(Modifier.height(12.dp))
                if (error != null) {
                    ErrorBanner(error ?: "")
                    Spacer(Modifier.height(12.dp))
                }
                PrimaryAction(
                    text = stringResource(R.string.action_import_sign_in),
                    busy = busy,
                    onClick = {
                        focus.clearFocus()
                        val parsed = ImportCode.parse(importText)
                        if (parsed == null) {
                            error = msgImportInvalid
                        } else {
                            seller = parsed.seller
                            signIn(parsed.server, parsed.username, parsed.password, parsed.seller)
                        }
                    },
                )
            }

            if (reauth) {
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { Repository.signOut() }) {
                    Text(stringResource(R.string.action_use_other_account))
                }
            }
        }
    }

    if (askSeller) {
        AlertDialog(
            onDismissRequest = { askSeller = false },
            title = { Text(stringResource(R.string.seller_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.seller_body), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = seller,
                        onValueChange = { seller = it },
                        label = { Text(stringResource(R.string.field_seller)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = seller.isNotBlank(),
                    onClick = {
                        askSeller = false
                        signIn(pendingServer, pendingUser, pendingPassword, seller.trim())
                    },
                ) { Text(stringResource(R.string.action_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { askSeller = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

/**
 * An error under the fields. It scrolls itself into view when it appears: with the keyboard open the screen is short, and
 * a message below the button would be hidden behind the keyboard.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ErrorBanner(text: String) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(text) { requester.bringIntoView() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(R.drawable.ic_warning, tint = MaterialTheme.colorScheme.error, size = 20.dp)
        Spacer(Modifier.size(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun PrimaryAction(text: String, busy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text(text = text, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Two or more labels in one rounded track; the selected one is raised. */
@Composable
fun Segmented(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
