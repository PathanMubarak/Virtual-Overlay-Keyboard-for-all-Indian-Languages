package com.example.rocket.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query


/* =========================================================
   GOOGLE SUGGEST API (client=firefox)
========================================================= */
interface GoogleSuggestApi {
    @GET("complete/search")
    suspend fun getSuggestions(
        @Query("client") client: String = "firefox",
        @Query("hl") language: String,
        @Query("q") query: String
    ): String   // <<< IMPORTANT! RETURN STRING
}


private object SuggestRetrofit {
    val api: GoogleSuggestApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://suggestqueries.google.com/") // correct
            .addConverterFactory(ScalarsConverterFactory.create()) // <<< FIXED
            .build()
            .create(GoogleSuggestApi::class.java)
    }
}

private fun parseSuggestions(json: String): List<String> {
    return try {
        val arr = JSONArray(json)
        val sugArr = arr.getJSONArray(1)
        List(sugArr.length()) { i ->
            sugArr.getString(i)
        }
    } catch (e: Exception) {
        emptyList()
    }
}


/* =========================================================
   LANGUAGE CODE FOR GOOGLE hl=
========================================================= */

private fun languageCode(lang: String): String = when (lang) {
    "Hindi" -> "hi"
    "Telugu" -> "te"
    "Marathi" -> "mr"
    "Tamil" -> "ta"
    "Kannada" -> "kn"
    "Odia" -> "or"
    "Bangla" -> "bn"
    "Urdu" -> "ur"
    "Gujarati" -> "gu"
    "Punjabi" -> "pa"
    "Malayalam" -> "ml"
    "Assamese" -> "as"
    "Sanskrit" -> "sa"
    else -> "en"
}

/* =========================================================
   MAIN CUSTOM KEYBOARD ENTRY POINT
========================================================= */

@Composable
fun CustomKeyboard(
    language: String,
    currentText: String,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
    var loading by remember { mutableStateOf(false) }

    // fetch suggestions
    LaunchedEffect(currentText, language) {
        val lastWord = currentText.split(" ").lastOrNull()?.trim() ?: ""

        if (lastWord.length < 2) {
            suggestions = emptyList()
            return@LaunchedEffect
        }

        loading = true
        try {
            val response = withContext(Dispatchers.IO) {
                SuggestRetrofit.api.getSuggestions(
                    language = languageCode(language),
                    query = lastWord
                )
            }
            suggestions = parseSuggestions(response)
        } catch (_: Exception) {
            suggestions = emptyList()
        }
        loading = false
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6))
    ) {

        // ------- SUGGESTION BAR -------
        SuggestBar(
            suggestions = suggestions,
            loading = loading,
            currentText = currentText,
            onKeyPress = onKeyPress
        )

        Spacer(Modifier.height(4.dp))

        // ------- ROUTE TO LANGUAGE KEYBOARD -------
        when (language) {
            "English" -> EnglishKeyboard(onKeyPress)
            "Hindi" -> HindiKeyboard(onKeyPress)
            "Telugu" -> TeluguKeyboard(onKeyPress)
            "Marathi" -> MarathiKeyboard(onKeyPress)
            "Gujarati" -> GujaratiKeyboard(onKeyPress)
            "Assamese" -> AssameseKeyboard(onKeyPress)
            "Punjabi" -> PunjabiKeyboard(onKeyPress)
            "Bangla" -> BanglaKeyboard(onKeyPress)
            "Odia" -> OdiaKeyboard(onKeyPress)
            "Kannada" -> KannadaKeyboard(onKeyPress)
            "Malayalam" -> MalayalamKeyboard(onKeyPress)
            "Tamil" -> TamilKeyboard(onKeyPress)
            "Urdu" -> UrduKeyboard(onKeyPress)
            "Sanskrit" -> SanskritKeyboard(onKeyPress)
            else -> EnglishKeyboard(onKeyPress)
        }
    }
}

/* =========================================================
   SUGGESTION CHIP BAR
========================================================= */

@Composable
private fun SuggestBar(
    suggestions: List<String>,
    loading: Boolean,
    currentText: String,
    onKeyPress: (String) -> Unit
) {
    val barHeight = 42.dp   // FIXED HEIGHT — prevents keyboard shaking

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)     // <<< IMPORTANT!
            .background(Color(0xFFE8EAED))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {

        when {
            loading -> Text(
                "Loading...",
                color = Color.Gray,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.CenterStart)
            )

            suggestions.isEmpty() -> {
                // Keep area EMPTY but same height (no shaking)
            }

            else -> LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(suggestions) { sug ->
                    SuggestChip(sug) {
                        val parts = currentText.split(" ").toMutableList()
                        parts[parts.size - 1] = sug
                        onKeyPress("REPLACE|" + parts.joinToString(" "))
                    }
                }
            }
        }
    }
}


@Composable
private fun SuggestChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF1976D2))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
/* =========================================================
   LONG-PRESS CONTINUOUS DELETE KEY
========================================================= */
@Composable
private fun LongPressDeleteKey(
    modifier: Modifier,
    background: Color = Color(0xFFE0E2E5),
    textColor: Color = Color.Black,
    onDelete: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            // Small delay before auto-repeat
            delay(400)
            while (isPressed) {
                onDelete()
                delay(60)
            }
        }
    }

    Box(
        modifier = modifier
            .height(54.dp)
            .padding(4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = {
                        // Single tap = single delete
                        onDelete()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "⌫",
            color = textColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

/* =========================================================
   KEY TYPES (Normal / Action / Space)
========================================================= */

@Composable
private fun NormalKey(
    label: String,
    modifier: Modifier,
    background: Color = Color.White,
    onClick: () -> Unit
) {
    KeyTileRoundedSquare(label, modifier, background, Color.Black, onClick)
}

@Composable
private fun ActionKey(
    label: String,
    modifier: Modifier,
    background: Color = Color(0xFFE0E2E5),
    textColor: Color = Color.Black,
    onClick: () -> Unit
) {
    KeyTile(label, modifier, background, textColor, onClick)
}

@Composable
private fun SpaceKey(
    label: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    KeyTile(label, modifier, Color.White, Color.Black, onClick)
}

/* =========================================================
   VISUAL IMPLEMENTATION OF KEYS
========================================================= */

@Composable
private fun KeyTileRoundedSquare(
    label: String,
    modifier: Modifier,
    background: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .padding(1.5.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun KeyTile(
    label: String,
    modifier: Modifier,
    background: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(54.dp)
            .padding(4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

/* =========================================================
   GENERIC ROW OF KEYS (for "qwertyuiop" etc.)
========================================================= */

@Composable
private fun RowOfKeys(
    keys: String,
    shift: Boolean,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
    startPadding: Dp = 0.dp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startPadding),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        keys.forEach { ch ->
            val label = if (shift) ch.uppercase() else ch.toString()
            NormalKey(label, Modifier.weight(1f)) { onKeyPress(label) }
        }
    }
}

/* =========================================================
   HINDI PAGE RENDERER (used by all Indic layouts)
========================================================= */

@Composable
private fun HindiPage(rows: List<List<String>>, onKeyPress: (String) -> Unit) {
    Column {
        rows.forEachIndexed { index, row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row.forEach { ch ->
                    NormalKey(ch, Modifier.weight(1f)) { onKeyPress(ch) }
                }

                // Backspace at the end of last row
                if (index == rows.lastIndex) {
                    LongPressDeleteKey(
                        modifier = Modifier.weight(1.5f)
                    ) {
                        onKeyPress("Backspace")
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/* =========================================================
   ENGLISH KEYBOARD (letters / numbers / symbols)
========================================================= */

private enum class KeyboardMode { ALPHA, NUMERIC, SYMBOL }

@Composable
private fun EnglishKeyboard(onKeyPress: (String) -> Unit) {
    var mode by remember { mutableStateOf(KeyboardMode.ALPHA) }
    var shiftEnabled by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6))
            .padding(8.dp)
    ) {

        when (mode) {
            KeyboardMode.ALPHA -> {
                RowOfKeys("qwertyuiop", shiftEnabled, onKeyPress)
                Spacer(Modifier.height(8.dp))
                RowOfKeys("asdfghjkl", shiftEnabled, onKeyPress, startPadding = 20.dp)
                Spacer(Modifier.height(8.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Shift
                    ActionKey(
                        label = "⇧",
                        modifier = Modifier.weight(1.2f),
                        background = Color(0xFF1976D2),
                        textColor = Color.White
                    ) {
                        shiftEnabled = !shiftEnabled
                    }

                    RowOfKeys("zxcvbnm", shiftEnabled, onKeyPress, Modifier.weight(7f))

                    // Long-press delete
                    LongPressDeleteKey(
                        modifier = Modifier.weight(1.2f),
                        background = Color(0xFFD9DCE0)
                    ) {
                        onKeyPress("Backspace")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(Modifier.fillMaxWidth()) {
                    ActionKey("123", Modifier.weight(1.2f)) { mode = KeyboardMode.NUMERIC }
                    NormalKey(",", Modifier.weight(1f), Color(0xFFD9DCE0)) { onKeyPress(",") }
                    SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
                    NormalKey(".", Modifier.weight(1f)) { onKeyPress(".") }
                    ActionKey(
                        label = "⏎",
                        modifier = Modifier.weight(1.2f),
                        background = Color(0xFF1976D2),
                        textColor = Color.White
                    ) {
                        onKeyPress("Enter")
                    }
                }
            }

            KeyboardMode.NUMERIC -> {
                RowOfKeys("1234567890", false, onKeyPress)
                Spacer(Modifier.height(8.dp))
                RowOfKeys("@#₹/_&-+()", false, onKeyPress)
                Spacer(Modifier.height(8.dp))

                Row(Modifier.fillMaxWidth()) {
                    ActionKey("=<", Modifier.weight(1.2f)) { mode = KeyboardMode.SYMBOL }
                    RowOfKeys("*\"'`:;!?", false, onKeyPress, Modifier.weight(7f))

                    LongPressDeleteKey(
                        modifier = Modifier.weight(1.2f)
                    ) {
                        onKeyPress("Backspace")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(Modifier.fillMaxWidth()) {
                    ActionKey("AB", Modifier.weight(1.2f)) { mode = KeyboardMode.ALPHA }
                    NormalKey(",", Modifier.weight(1f), Color(0xFFD9DCE0)) { onKeyPress(",") }
                    SpaceKey("English", Modifier.weight(6f)) { onKeyPress(" ") }
                    NormalKey(".", Modifier.weight(1f)) { onKeyPress(".") }
                    ActionKey(
                        label = "⏎",
                        modifier = Modifier.weight(1.2f),
                        background = Color(0xFF1976D2),
                        textColor = Color.White
                    ) {
                        onKeyPress("Enter")
                    }
                }
            }

            KeyboardMode.SYMBOL -> {
                RowOfKeys("~`|\\{}[]<>", false, onKeyPress)
                Spacer(Modifier.height(8.dp))
                RowOfKeys("%^*/=€$£±_:-", false, onKeyPress)
                Spacer(Modifier.height(8.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    ActionKey("AB", Modifier.weight(3f)) { mode = KeyboardMode.ALPHA }
                    Spacer(Modifier.width(32.dp))

                    LongPressDeleteKey(
                        modifier = Modifier.weight(3f)
                    ) {
                        onKeyPress("Backspace")
                    }
                }
            }
        }
    }
}
/* =========================================================
   HINDI / MARATHI / SANSKRIT KEYBOARDS
========================================================= */

@Composable
private fun HindiKeyboard(onKeyPress: (String) -> Unit) {
    var page by remember { mutableStateOf(1) }

    val pages = listOf(hindiPage1, hindiPage2, hindiPage3, hindiPage4)

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6))
            .padding(8.dp)
    ) {
        HindiPage(pages[page - 1], onKeyPress)
        Spacer(Modifier.height(10.dp))

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionKey("←", Modifier.weight(1.5f)) {
                page = if (page == 1) 4 else page - 1
            }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) {
                page = if (page == 4) 1 else page + 1
            }
            ActionKey(
                "⏎",
                Modifier.weight(1.2f),
                background = Color(0xFF1976D2),
                textColor = Color.White
            ) {
                onKeyPress("Enter")
            }
        }
    }
}

private val hindiPage1 = listOf(
    listOf("अ","आ","इ","ई","उ","ऊ","ए","ऐ","ओ","औ"),
    listOf("क","ख","ग","घ","ङ","च","छ","ज","झ","ञ"),
    listOf("ट","ठ","ड","ढ","ण","त","थ","द","ध","न")
)
private val hindiPage2 = listOf(
    listOf("प","फ","ब","भ","म","य","र","ल","व","श"),
    listOf("ष","स","ह","क्ष","त्र","ज्ञ","अं","अः","ा","ि"),
    listOf("ि","ु","ू","ृ","े","ै","ो","ौ","ऋ","ॠ")
)
private val hindiPage3 = listOf(
    listOf("@","#","_","॰","•","&","(",")","\"","?"),
    listOf("!","[","]","{","}","|","^","'","'","~"),
    listOf("<",">","्","़","ॅ","ऽ","ॕ","ॗ","₹")
)
private val hindiPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("१","२","३","४","५","६","७","८","९","०"),
    listOf("+","-","=","/",".",",",":",";","%","*")
)

@Composable
private fun MarathiKeyboard(onKeyPress: (String) -> Unit) = HindiKeyboard(onKeyPress)

@Composable
private fun SanskritKeyboard(onKeyPress: (String) -> Unit) = HindiKeyboard(onKeyPress)

/* =========================================================
   TELUGU KEYBOARD
========================================================= */

@Composable
private fun TeluguKeyboard(onKeyPress: (String) -> Unit) {
    var page by remember { mutableStateOf(1) }
    val pages = listOf(teluguPage1, teluguPage2, teluguPage3, teluguPage4)

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6))
            .padding(8.dp)
    ) {
        HindiPage(pages[page - 1], onKeyPress)
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) {
                page = if (page == 1) 4 else page - 1
            }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) {
                page = if (page == 4) 1 else page + 1
            }
            ActionKey(
                "⏎",
                Modifier.weight(1.2f),
                background = Color(0xFF1976D2),
                textColor = Color.White
            ) {
                onKeyPress("Enter")
            }
        }
    }
}

private val teluguPage1 = listOf(
    listOf("అ","ఆ","ఇ","ఈ","ఉ","ఊ","ఋ","ౠ","ఎ","ఏ"),
    listOf("ఐ","ఒ","ఓ","ఔ","ం","ః","ఁ","ా","ి","ీ"),
    listOf("ు","ూ","ృ","ె","ే","ై","ొ","ో","ౌ","్")
)
private val teluguPage2 = listOf(
    listOf("క","ఖ","గ","ఘ","ఙ","చ","ఛ","జ","ఝ","ఞ"),
    listOf("ట","ఠ","డ","ఢ","ణ","త","థ","ద","ధ","న"),
    listOf("ప","ఫ","బ","భ","మ","య","ర","ల","వ","ళ")
)
private val teluguPage3 = listOf(
    listOf("శ","ష","స","హ","క్ష","ఱ","ఴ","ౘ","ౙ","ౚ"),
    listOf("@","#","&","(",")","/","-","_","\"",":"),
    listOf("!","?","%",".",",","'","[","]","{","}")
)
private val teluguPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("౧","౨","౩","౪","౫","౬","౭","౮","౯","౦"),
    listOf("+","=","*",":",";","/","\\","~","₹","|")
)

/* =========================================================
   GUJARATI KEYBOARD
========================================================= */

@Composable
private fun GujaratiKeyboard(onKeyPress: (String) -> Unit) {
    var page by remember { mutableStateOf(1) }
    val pages = listOf(gujaratiPage1, gujaratiPage2, gujaratiPage3, gujaratiPage4)

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6))
            .padding(8.dp)
    ) {
        HindiPage(pages[page - 1], onKeyPress)
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) {
                page = if (page == 1) 4 else page - 1
            }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) {
                page = if (page == 4) 1 else page + 1
            }
            ActionKey(
                "⏎",
                Modifier.weight(1.2f),
                background = Color(0xFF1976D2),
                textColor = Color.White
            ) {
                onKeyPress("Enter")
            }
        }
    }
}

private val gujaratiPage1 = listOf(
    listOf("અ","આ","ઇ","ઈ","ઉ","ઊ","ઋ","એ","ઐ","ઓ"),
    listOf("ઔ","ઍ","ઑ","ં","ઃ","ઁ","ા","િ","ી","ુ"),
    listOf("ૂ","ૃ","ે","ૈ","ો","ૌ","ૅ","ૉ","્","ૐ")
)
private val gujaratiPage2 = listOf(
    listOf("ક","ખ","ગ","ઘ","ઙ","ચ","છ","જ","ઝ","ઞ"),
    listOf("ટ","ઠ","ડ","ઢ","ણ","ત","થ","દ","ધ","ન"),
    listOf("પ","ફ","બ","ભ","મ","ય","ર","લ","વ","ળ")
)
private val gujaratiPage3 = listOf(
    listOf("શ","ષ","સ","હ"," ક્ષ","જ્ઞ","॥","।","ૠ","ૡ"),
    listOf("@","#","&","(",")","/","-","_","\"",":"),
    listOf("!","?","%",".",",","'","[","]","{","}")
)
private val gujaratiPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("૧","૨","૩","૪","૫","૬","૭","૮","૯","૦"),
    listOf("+","=","*",":",";","/","\\","~","₹","|")
)
/* =========================================================
   ODIA KEYBOARD
========================================================= */

@Composable
private fun OdiaKeyboard(onKeyPress: (String) -> Unit) {
    var p by remember { mutableStateOf(1) }
    val pages = listOf(odiaPage1, odiaPage2, odiaPage3, odiaPage4)

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6))
            .padding(8.dp)
    ) {
        HindiPage(pages[p - 1], onKeyPress)
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) { p = if (p == 1) 4 else p - 1 }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) { p = if (p == 4) 1 else p + 1 }
            ActionKey(
                "⏎",
                Modifier.weight(1.2f),
                Color(0xFF1976D2),
                Color.White
            ) { onKeyPress("Enter") }
        }
    }
}

private val odiaPage1 = listOf(
    listOf("ଅ","ଆ","ଇ","ଈ","ଉ","ଊ","ଋ","ୠ","ଏ","ଐ"),
    listOf("ଓ","ଔ","ଁ","ଂ","ଃ","ା","ି","ୀ","ୁ","ୂ"),
    listOf("ୃ","େ","ୈ","ୋ","ୌ","୍","୕","ୖ","ୗ","ଡ଼")
)
private val odiaPage2 = listOf(
    listOf("କ","ଖ","ଗ","ଘ","ଙ","ଚ","ଛ","ଜ","ଝ","ଞ"),
    listOf("ଟ","ଠ","ଡ","ଢ","ଣ","ତ","ଥ","ଦ","ଧ","ନ"),
    listOf("ପ","ଫ","ବ","ଭ","ମ","ଯ","ର","ଲ","ଵ","ଳ")
)
private val odiaPage3 = listOf(
    listOf("ଶ","ଷ","ସ","ହ","କ୍ଷ","ଜ୍ଞ","॥","।","ୱ","ୟ"),
    listOf("@","#","&","(",")","/","-","_","\"",":"),
    listOf("!","?","%",".",",","'","[","]","{","}")
)
private val odiaPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("୧","୨","୩","୪","୫","୬","୭","୮","୯","୦"),
    listOf("+","=","*",":",";","/","\\","~","₹","|")
)
/* =========================================================
   KANNADA KEYBOARD
========================================================= */

@Composable
private fun KannadaKeyboard(onKeyPress: (String) -> Unit) {
    var p by remember { mutableStateOf(1) }
    val pages = listOf(kannadaPage1, kannadaPage2, kannadaPage3, kannadaPage4)

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6))
            .padding(8.dp)
    ) {
        HindiPage(pages[p - 1], onKeyPress)
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) { p = if (p == 1) 4 else p - 1 }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) { p = if (p == 4) 1 else p + 1 }
            ActionKey(
                "⏎",
                Modifier.weight(1.2f),
                Color(0xFF1976D2),
                Color.White
            ) { onKeyPress("Enter") }
        }
    }
}

private val kannadaPage1 = listOf(
    listOf("ಅ","ಆ","ಇ","ಈ","ಉ","ಊ","ಋ","ೠ","ಎ","ಏ"),
    listOf("ಐ","ಒ","ಓ","ಔ","ಂ","ಃ","ಾ","ಿ","ೀ","ು"),
    listOf("ೂ","ೃ","ೆ","ೇ","ೈ","ೊ","ೋ","ೌ","್","ೄ")
)
private val kannadaPage2 = listOf(
    listOf("ಕ","ಖ","ಗ","ಘ","ಙ","ಚ","ಛ","ಜ","ಝ","ಞ"),
    listOf("ಟ","ಠ","ಡ","ಢ","ಣ","ತ","ಥ","ದ","ಧ","ನ"),
    listOf("ಪ","ಫ","ಬ","ಭ","ಮ","ಯ","ರ","ಲ","ವ","ಳ")
)
private val kannadaPage3 = listOf(
    listOf("ಶ","ಷ","ಸ","ಹ","ಕ್ಷ","ಜ್ಞ","॥","।","ಱ","ೞ"),
    listOf("@","#","&","(",")","/","-","_","\"",":"),
    listOf("!","?","%",".",",","'","[","]","{","}")
)
private val kannadaPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("೧","೨","೩","೪","೫","೬","೭","೮","೯","೦"),
    listOf("+","=","*",":",";","/","\\","~","₹","|")
)
/* =========================================================
   MALAYALAM KEYBOARD
========================================================= */

@Composable
private fun MalayalamKeyboard(onKeyPress: (String) -> Unit) {
    var p by remember { mutableStateOf(1) }
    val pages = listOf(malayalamPage1, malayalamPage2, malayalamPage3, malayalamPage4)

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6))
            .padding(8.dp)
    ) {
        HindiPage(pages[p - 1], onKeyPress)
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) { p = if (p == 1) 4 else p - 1 }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) { p = if (p == 4) 1 else p + 1 }
            ActionKey(
                "⏎",
                Modifier.weight(1.2f),
                Color(0xFF1976D2),
                Color.White
            ) { onKeyPress("Enter") }
        }
    }
}

private val malayalamPage1 = listOf(
    listOf("അ","ആ","ഇ","ഈ","ഉ","ഊ","ഋ","എ","ഏ","ഐ"),
    listOf("ഒ","ഓ","ഔ","ം","ഃ","ാ","ി","ീ","ു","ൂ"),
    listOf("ൃ","െ","േ","ൈ","ൊ","ോ","ൗ","്","ൠ","ൡ")
)
private val malayalamPage2 = listOf(
    listOf("ക","ഖ","ഗ","ഘ","ങ","ച","ഛ","ജ","ഝ","ഞ"),
    listOf("ട","ഠ","ഡ","ഢ","ണ","ത","ഥ","ദ","ധ","ന"),
    listOf("പ","ഫ","ബ","ഭ","മ","യ","ര","ല","വ","ള")
)
private val malayalamPage3 = listOf(
    listOf("ശ","ഷ","സ","ഹ","ക്ഷ","ജ്ഞ","॥","।","ഴ","റ"),
    listOf("@","#","&","(",")","/","-","_","\"",":"),
    listOf("!","?","%",".",",","'","[","]","{","}")
)
private val malayalamPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("൧","൨","൩","൪","൫","൬","൭","൮","൯","൦"),
    listOf("+","=","*",":",";","/","\\","~","₹","|")
)
/* =========================================================
   TAMIL KEYBOARD
========================================================= */

@Composable
private fun TamilKeyboard(onKeyPress: (String) -> Unit) {
    var p by remember { mutableStateOf(1) }
    val pages = listOf(tamilPage1, tamilPage2, tamilPage3, tamilPage4)

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6))
            .padding(8.dp)
    ) {
        HindiPage(pages[p - 1], onKeyPress)
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) { p = if (p == 1) 4 else p - 1 }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) { p = if (p == 4) 1 else p + 1 }
            ActionKey(
                "⏎",
                Modifier.weight(1.2f),
                Color(0xFF1976D2),
                Color.White
            ) { onKeyPress("Enter") }
        }
    }
}

private val tamilPage1 = listOf(
    listOf("அ","ஆ","இ","ஈ","உ","ஊ","எ","ஏ","ஐ","ஐ"),
    listOf("ஒ","ஓ","ஔ","ஂ","ா","ி","ீ","ு","ூ","ெ"),
    listOf("ே","ை","ொ","ோ","ௌ","்","ஃ","ௗ","ௐ","ஶ")
)
private val tamilPage2 = listOf(
    listOf("க","ங","ச","ஞ","ட","ண","த","ந","ப","ம"),
    listOf("ய","ர","ல","வ","ழ","ள","ற","ன","ஸ","ஜ"),
    listOf("ஷ","ஹ","க்ஷ","ஶ்ரீ","஺","஻","஼","஽","௳","௴")
)
private val tamilPage3 = listOf(
    listOf("@","#","_","&","(",")","/","-","\"",":"),
    listOf("!","[","]","{","}","|","^","'","'","~"),
    listOf("<",">","?",".",",","%;","௵","௶","௷","₹")
)
private val tamilPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("௧","௨","௩","௪","௫","௬","௭","௮","௯","௦"),
    listOf("+","=","*",":",";","/","\\","~","₹","|")
)
/* =========================================================
   BANGLA KEYBOARD
========================================================= */

@Composable
private fun BanglaKeyboard(onKeyPress: (String) -> Unit) {
    var p by remember { mutableStateOf(1) }
    val pages = listOf(banglaPage1, banglaPage2, banglaPage3, banglaPage4)

    Column(
        Modifier.fillMaxWidth().background(Color(0xFFF3F4F6)).padding(8.dp)
    ) {

        HindiPage(pages[p - 1], onKeyPress)

        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) { p = if (p == 1) 4 else p - 1 }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) { p = if (p == 4) 1 else p + 1 }
            ActionKey("⏎", Modifier.weight(1.2f), Color(0xFF1976D2), Color.White) {
                onKeyPress("Enter")
            }
        }
    }
}

private val banglaPage1 = listOf(
    listOf("অ","আ","ই","ঈ","উ","ঊ","ঋ","এ","ঐ","ও"),
    listOf("ঔ","ঁ","ং","ঃ","া","ি","ী","ু","ূ","ৃ"),
    listOf("ে","ৈ","ো","ৌ","্","ৎ","ড়","ঢ়","য়","ৗ")
)
private val banglaPage2 = listOf(
    listOf("ক","খ","গ","ঘ","ঙ","চ","ছ","জ","ঝ","ঞ"),
    listOf("ট","ঠ","ড","ঢ","ণ","ত","থ","দ","ধ","ন"),
    listOf("প","ফ","ব","ভ","ম","য","র","ল","শ","ষ")
)
private val banglaPage3 = listOf(
    listOf("স","হ","ক্ষ","জ্ঞ","৺","৳","।","॥","ৠ","ৡ"),
    listOf("@","#","&","(",")","/","-","_","\"",":"),
    listOf("!","?","%",".",",","'","[","]","{","}")
)
private val banglaPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("১","২","৩","৪","৫","৬","৭","৮","৯","০"),
    listOf("+","=","*",":",";","/","\\","~","৳","|")
)
/* =========================================================
   ASSAMESE KEYBOARD
========================================================= */

@Composable
private fun AssameseKeyboard(onKeyPress: (String) -> Unit) {
    var p by remember { mutableStateOf(1) }
    val pages = listOf(assamesePage1, assamesePage2, assamesePage3, assamesePage4)

    Column(
        Modifier.fillMaxWidth().background(Color(0xFFF3F4F6)).padding(8.dp)
    ) {

        HindiPage(pages[p - 1], onKeyPress)

        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) { p = if (p == 1) 4 else p - 1 }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) { p = if (p == 4) 1 else p + 1 }
            ActionKey("⏎", Modifier.weight(1.2f), Color(0xFF1976D2), Color.White) {
                onKeyPress("Enter")
            }
        }
    }
}

private val assamesePage1 = listOf(
    listOf("অ","আ","ই","ঈ","উ","ঊ","ঋ","ৠ","এ","ঐ"),
    listOf("ও","ঔ","ঁ","ং","ঃ","া","ি","ী","ু","ূ"),
    listOf("ৃ","ে","ৈ","ো","ৌ","্","ৎ","ৰ","ৱ","য়")
)
private val assamesePage2 = listOf(
    listOf("ক","খ","গ","ঘ","ঙ","চ","ছ","জ","ঝ","ঞ"),
    listOf("ট","ঠ","ড","ঢ","ণ","ত","থ","দ","ধ","ন"),
    listOf("প","ফ","ব","ভ","ম","য","র","ল","শ","ষ")
)
private val assamesePage3 = listOf(
    listOf("স","হ","ক্ষ","জ্ঞ","ঃ","।","॥","ৰ","ৱ","ৠ"),
    listOf("@","#","&","(",")","/","-","_","\"",":"),
    listOf("!","?","%",".",",","'","[","]","{","}")
)
private val assamesePage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("১","২","৩","৪","৫","৬","৭","৮","৯","০"),
    listOf("+","=","*",":",";","/","\\","~","৳","|")
)
/* =========================================================
   URDU KEYBOARD
========================================================= */

@Composable
private fun UrduKeyboard(onKeyPress: (String) -> Unit) {
    var p by remember { mutableStateOf(1) }
    val pages = listOf(urduPage1, urduPage2, urduPage3, urduPage4)

    Column(
        Modifier.fillMaxWidth().background(Color(0xFFF3F4F6)).padding(8.dp)
    ) {

        HindiPage(pages[p - 1], onKeyPress)

        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) { p = if (p == 1) 4 else p - 1 }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) { p = if (p == 4) 1 else p + 1 }
            ActionKey("⏎", Modifier.weight(1.2f), Color(0xFF1976D2), Color.White) {
                onKeyPress("Enter")
            }
        }
    }
}

private val urduPage1 = listOf(
    listOf("ا","آ","ب","پ","ت","ٹ","ث","ج","چ","ح"),
    listOf("خ","د","ڈ","ذ","ر","ڑ","ز","ژ","س","ش"),
    listOf("ص","ض","ط","ظ","ع","غ","ف","ق","ک","گ")
)
private val urduPage2 = listOf(
    listOf("ل","م","ن","و","ہ","ء","ی","ے","ۀ","ؤ"),
    listOf("ئ","ۃ","،","۔","؟","ٓ","ٰ","ٖ","ٗ","٘"),
    listOf("ً","ٌ","ٍ","َ","ُ","ِ","ّ","ْ","ٓ","ٔ")
)
private val urduPage3 = listOf(
    listOf("@","#","&","(",")","/","-","_","\"",":"),
    listOf("!","?","%",".",",","'","[","]","{","}"),
    listOf("«","»","؛","٬","٫","٪","؍","؎","؏","ؐ")
)
private val urduPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("۱","۲","۳","۴","۵","۶","۷","۸","۹","۰"),
    listOf("+","=","*",":",";","/","\\","~","₨","|")
)
/* =========================================================
   PUNJABI KEYBOARD
========================================================= */

@Composable
private fun PunjabiKeyboard(onKeyPress: (String) -> Unit) {
    var p by remember { mutableStateOf(1) }
    val pages = listOf(punjabiPage1, punjabiPage2, punjabiPage3, punjabiPage4)

    Column(
        Modifier.fillMaxWidth().background(Color(0xFFF3F4F6)).padding(8.dp)
    ) {

        HindiPage(pages[p - 1], onKeyPress)

        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth()) {
            ActionKey("←", Modifier.weight(1.5f)) { p = if (p == 1) 4 else p - 1 }
            SpaceKey("SPACE", Modifier.weight(6f)) { onKeyPress(" ") }
            ActionKey("→", Modifier.weight(1.5f)) { p = if (p == 4) 1 else p + 1 }
            ActionKey("⏎", Modifier.weight(1.2f), Color(0xFF1976D2), Color.White) {
                onKeyPress("Enter")
            }
        }
    }
}

private val punjabiPage1 = listOf(
    listOf("ਅ","ਆ","ਇ","ਈ","ਉ","ਊ","ਏ","ਐ","ਓ","ਔ"),
    listOf("ਂ","ੰ","ਃ","ਾ","ਿ","ੀ","ੁ","ੂ","ੇ","ੈ"),
    listOf("ੋ","ੌ","੍","ੜ","ੲ","ੳ","ੴ","ੑ","ਖ਼","ਗ਼")
)
private val punjabiPage2 = listOf(
    listOf("ਕ","ਖ","ਗ","ਘ","ਙ","ਚ","ਛ","ਜ","ਝ","ਞ"),
    listOf("ਟ","ਠ","ਡ","ਢ","ਣ","ਤ","ਥ","ਦ","ਧ","ਨ"),
    listOf("ਪ","ਫ","ਬ","ਭ","ਮ","ਯ","ਰ","ਲ","ਵ","ਸ਼")
)
private val punjabiPage3 = listOf(
    listOf("ਸ","ਹ","ਖ਼","ਗ਼","ਜ਼","ਫ਼","ਲ਼","।","॥","੦"),
    listOf("@","#","&","(",")","/","-","_","\"",":"),
    listOf("!","?","%",".",",","'","[","]","{","}")
)
private val punjabiPage4 = listOf(
    listOf("1","2","3","4","5","6","7","8","9","0"),
    listOf("੧","੨","੩","੪","੫","੬","੭","੮","੯","੦"),
    listOf("+","=","*",":",";","/","\\","~","₹","|")
)

