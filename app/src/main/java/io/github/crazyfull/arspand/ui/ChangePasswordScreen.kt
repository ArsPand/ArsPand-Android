package io.github.crazyfull.arspand.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.crazyfull.arspand.R
import io.github.crazyfull.arspand.data.Repository
import io.github.crazyfull.arspand.data.Repository.PasswordOutcome
import kotlinx.coroutines.launch

private const val MIN_LENGTH = 4
private const val MAX_LENGTH = 64

/**
 * Change password: the current password (checked on the phone against the saved one), the new one twice. The message sits
 * between the fields and the button, so the keyboard never covers it. After a success the VPN is stopped (its tunnels log in
 * with the password) and a dialog says so.
 */
@Composable
fun ChangePasswordScreen(onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var current by rememberSaveable { mutableStateOf("") }
    var new by rememberSaveable { mutableStateOf("") }
    var again by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var done by remember { mutableStateOf(false) }
    var unknown by remember { mutableStateOf(false) }

    BackHandler(enabled = !busy) { onClose() }

    fun submit() {
        if (busy)
            return
        focus.clearFocus()          // the keyboard closes first: the progress and the message stay in sight
        errorRes = when {
            current.isEmpty() || new.isEmpty() || again.isEmpty() -> R.string.error_fields
            new.length < MIN_LENGTH || new.length > MAX_LENGTH -> R.string.error_weak_password
            new != again -> R.string.password_mismatch
            new == current -> R.string.password_same
            else -> null
        }
        if (errorRes != null)
            return
        busy = true
        scope.launch {
            val outcome = Repository.changePassword(current, new)
            busy = false
            when (outcome) {
                PasswordOutcome.Changed -> done = true
                PasswordOutcome.Unknown -> unknown = true
                PasswordOutcome.Weak -> errorRes = R.string.error_weak_password
                PasswordOutcome.WrongSaved -> errorRes = R.string.password_current_wrong
                PasswordOutcome.TooManyAttempts -> errorRes = R.string.error_too_many
                PasswordOutcome.Disabled -> errorRes = R.string.error_disabled
                PasswordOutcome.Network -> errorRes = R.string.password_not_changed_network
                PasswordOutcome.Unsupported -> errorRes = R.string.password_unsupported
                PasswordOutcome.Server -> errorRes = R.string.error_server_side
            }
        }
    }

    @Composable
    fun Field(value: String, label: Int, last: Boolean, onChange: (String) -> Unit) {
        OutlinedTextField(
            value = value,
            onValueChange = { onChange(it.take(MAX_LENGTH)); errorRes = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(label)) },
            singleLine = true,
            enabled = !busy,
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (last) ImeAction.Done else ImeAction.Next),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            shape = MaterialTheme.shapes.medium,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.clickable(enabled = !busy, onClick = onClose).padding(end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(R.drawable.ic_arrow_back, tint = MaterialTheme.colorScheme.onBackground, size = 24.dp)
            }
            ScreenTitle(stringResource(R.string.password_change_title))
        }
        Text(
            text = stringResource(R.string.password_change_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Field(current, R.string.password_current, false) { current = it }
        Field(new, R.string.password_new, false) { new = it }
        Field(again, R.string.password_new_again, true) { again = it }
        TextButton(onClick = { show = !show }) {
            Text(stringResource(if (show) R.string.hide_password else R.string.show_password))
        }
        errorRes?.let { ErrorBanner(stringResource(it)) }
        PrimaryAction(text = stringResource(R.string.password_change_action), busy = busy, onClick = { submit() })
        Spacer(Modifier.height(16.dp))
    }

    if (done) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.password_changed_title)) },
            text = { Text(stringResource(R.string.password_changed_body)) },
            confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_ok)) } },
        )
    }
    if (unknown) {
        AlertDialog(
            onDismissRequest = { unknown = false },
            title = { Text(stringResource(R.string.password_unknown_title)) },
            text = { Text(stringResource(R.string.password_unknown_body)) },
            confirmButton = { TextButton(onClick = { unknown = false; onClose() }) { Text(stringResource(R.string.action_ok)) } },
        )
    }
}
