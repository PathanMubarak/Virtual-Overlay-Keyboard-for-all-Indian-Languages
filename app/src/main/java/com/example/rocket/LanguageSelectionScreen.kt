package com.example.rocket.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LanguageSelectionScreen(onLanguageSelected: (String) -> Unit) {

    //  helper button now correctly marked as @Composable
    @Composable
    fun LangButton(label: String) {
        Button(
            onClick = { onLanguageSelected(label) },
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(55.dp)
        ) {
            Text(label, fontSize = 20.sp)
        }
        Spacer(Modifier.height(16.dp))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text("Choose Language", fontSize = 28.sp)
        Spacer(Modifier.height(40.dp))

        LangButton("English")
        LangButton("Hindi")
        LangButton("Telugu")
        LangButton("Marathi")
        LangButton("Assamese")
        LangButton("Gujarati")
        LangButton("Sanskrit")
        LangButton("Odia")
        LangButton("Kannada")
        LangButton("Malayalam")
        LangButton("Tamil")
        LangButton("Bangla")
        LangButton("Urdu")
        LangButton("Punjabi")
    }
}
