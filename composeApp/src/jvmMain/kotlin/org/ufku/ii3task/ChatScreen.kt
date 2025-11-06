package org.ufku.ii3task

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    modifier: Modifier = Modifier,
    maxChars: Int = 2000,
    onSend: (String, (String) -> Unit) -> Unit = { _, _ -> }
) {
    val focus = LocalFocusManager.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var responseText by rememberSaveable { mutableStateOf("") }
    val canSend = inputText.isNotBlank()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Чат с сервером") }) },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Поле для вывода ответа
            OutlinedTextField(
                value = responseText,
                onValueChange = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                label = { Text("Ответ сервера") },
                readOnly = true,
                enabled = false,
                minLines = 6,
                maxLines = Int.MAX_VALUE
            )

            // Поле ввода сообщения
            OutlinedTextField(
                value = inputText,
                onValueChange = { new ->
                    inputText = if (new.length <= maxChars) new else new.take(maxChars)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                placeholder = { Text("Введите сообщение...") },
                label = { Text("Сообщение") },
                singleLine = false,
                minLines = 4,
                maxLines = 10,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    autoCorrect = true,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (canSend) {
                            onSend(inputText.trim()) { resp ->
                                responseText = resp
                            }
                            inputText = ""
                            focus.clearFocus()
                        }
                    }
                ),
                supportingText = {
                    Text("${inputText.length} / $maxChars")
                },
                trailingIcon = {
                    if (inputText.isNotEmpty()) {
                        IconButton(onClick = { inputText = "" }) {
//                            Icon(Icons.Filled.Clear, contentDescription = "Очистить")
                        }
                    }
                }
            )

            // Кнопка отправки
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        onSend(inputText.trim()) { resp ->
                            responseText = resp
                        }
                        inputText = ""
                        focus.clearFocus()
                    },
                    enabled = canSend
                ) {
//                    Icon(Icons.Filled.Send, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Отправить")
                }
            }
        }
    }
}