package org.ufku.ii3task

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import java.text.SimpleDateFormat
import java.util.*

@Composable
@Preview
fun App() {
    MaterialTheme {
        val scope = rememberCoroutineScope()
        val server = Server()
        ChatScreen(
            onSend = { userInput, setResponse ->
                scope.launch {
                    val response = server.setRequest(userInput)
                    val text = response?.content ?: "Что то ничего не получили"
                    setResponse(text)
                }
            },
            onModelOneClick = { server.setGlm45Model() },
            onModelTwoClick = { server.setGlm46Model() },
        )
    }
}