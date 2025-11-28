package com.example.rocket.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalTextInputService
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rocket.ui.keyboard.CustomKeyboard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyboardScreen(language: String, onBack: () -> Unit) {

    var textFieldValue by remember { mutableStateOf(TextFieldValue("")) }
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$language Keyboard") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            // ===== TEXT BOX (SYSTEM KEYBOARD DISABLED) =====
            CompositionLocalProvider(LocalTextInputService provides null) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(300.dp)
                        .background(Color.White, RoundedCornerShape(12.dp))
                ) {

                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { textFieldValue = it },
                        cursorBrush = SolidColor(Color.Black),
                        textStyle = TextStyle(fontSize = 20.sp, color = Color.Black),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { offset: Offset ->
                                    layoutResult?.let { layout ->
                                        val pos = layout.getOffsetForPosition(offset)
                                        textFieldValue = textFieldValue.copy(
                                            selection = TextRange(pos)
                                        )
                                    }
                                }
                            },
                        onTextLayout = { layoutResult = it },
                        decorationBox = { inner ->
                            if (textFieldValue.text.isEmpty()) {
                                Text("Enter text…", color = Color.Gray)
                            }
                            inner()
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // =========== CUSTOM KEYBOARD ====================
            CustomKeyboard(
                language = language,
                currentText = textFieldValue.text,
                onKeyPress = { key ->

                    val text = textFieldValue.text
                    val sel = textFieldValue.selection

                    when {

                        //  Google Suggestion replace handler
                        key.startsWith("REPLACE|") -> {
                            val newText = key.removePrefix("REPLACE|")
                            textFieldValue = TextFieldValue(
                                text = newText,
                                selection = TextRange(newText.length)
                            )
                        }

                        key == "Backspace" -> {
                            if (sel.start > 0) {
                                val newText = text.removeRange(sel.start - 1, sel.start)
                                textFieldValue = TextFieldValue(
                                    text = newText,
                                    selection = TextRange(sel.start - 1)
                                )
                            }
                        }

                        key == "Enter" -> {
                            val newText = text.substring(0, sel.start) +
                                    "\n" +
                                    text.substring(sel.end)

                            textFieldValue = TextFieldValue(
                                text = newText,
                                selection = TextRange(sel.start + 1)
                            )
                        }

                        else -> {
                            val newText = text.substring(0, sel.start) +
                                    key +
                                    text.substring(sel.end)

                            textFieldValue = TextFieldValue(
                                text = newText,
                                selection = TextRange(sel.start + key.length)
                            )
                        }
                    }
                }
            )
        }
    }
}
