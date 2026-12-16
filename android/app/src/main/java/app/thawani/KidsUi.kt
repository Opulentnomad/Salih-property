package app.thawani

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.random.Random

/** ألوان واجهة الأطفال: دافئة ومبهجة، دائماً فاتحة. */
object KC {
    val bg = Color(0xFFFFF5E1); val card = Color.White; val ink = Color(0xFF2B2140); val ink2 = Color(0xFF6B5E80)
    val sky = Color(0xFFDFF1FF); val good = Color(0xFF2FB97D); val goodSoft = Color(0xFFD9F5E8); val bad = Color(0xFFE0523F); val badSoft = Color(0xFFFFE1DC)
    val sun = Color(0xFFFFC53D); val purple = Color(0xFF7B61D6); val line = Color(0xFFF0DDB8)
}

/** يُبقي الحروف والأرقام وعلامات الترقيم فقط، ليقرأها المحوّل الصوتي بلا رموز. */
fun spoken(t: String): String = t.filter { it.isLetterOrDigit() || it.isWhitespace() || it in "،.؟!:؛" || it.code in 0x064B..0x0652 }
    .replace(Regex("\\s+"), " ").trim()

@Composable
fun KBtn(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = KC.purple, fg: Color = Color.White, enabled: Boolean = true, size: Int = 22) {
    Box(
        modifier.heightIn(min = 64.dp).clip(RoundedCornerShape(20.dp)).background(if (enabled) color else Color(0xFFD8D2E3))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = fg, fontSize = size.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, lineHeight = (size + 8).sp) }
}

@Composable
fun KCard(modifier: Modifier = Modifier, color: Color = KC.card, border: Color = KC.line, content: @Composable () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(color).border(BorderStroke(2.dp, border), RoundedCornerShape(24.dp))) { content() }
}

/** فقاعة كلام القطة + زر قراءة بالصوت. */
@Composable
fun Bubble(text: String, bullets: List<String> = emptyList(), onSpeak: () -> Unit) {
    KCard(Modifier.fillMaxWidth(), border = Color(0xFFE5D3F5)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(text, color = KC.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp, modifier = Modifier.weight(1f))
                Box(Modifier.padding(start = 8.dp).size(52.dp).clip(CircleShape).background(KC.sky).clickable(onClick = onSpeak), contentAlignment = Alignment.Center) { Text("🔊", fontSize = 24.sp) }
            }
            bullets.forEach { b ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KC.bg).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(b, color = KC.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, lineHeight = 30.sp)
                }
            }
        }
    }
}

@Composable
fun BigEmoji(e: String, size: Int = 72) { if (e.isNotEmpty()) Text(e, fontSize = size.sp, textAlign = TextAlign.Center) }

@Composable
fun Stars(n: Int, size: Int = 22) {
    Row { (1..3).forEach { Text(if (it <= n) "⭐" else "☆", fontSize = size.sp, color = if (it <= n) KC.sun else Color(0xFFBDB3CC)) } }
}

/** بوابة الأهل: سؤال ضرب بسيط يحتاج إدخال رقم. */
@Composable
fun ParentGate(onPass: () -> Unit, onClose: () -> Unit) {
    val q = remember { val a = Random.nextInt(6, 10); val b = Random.nextInt(6, 10); a to b }
    var typed by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onClose) {
        KCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🔒 للكِبار فَقَط", color = KC.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("اكتُب ناتِجَ: ${q.first} × ${q.second}", color = KC.ink2, fontSize = 20.sp)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (wrong) KC.badSoft else KC.bg).padding(14.dp), contentAlignment = Alignment.Center) {
                    Text(typed.ifEmpty { "؟" }, color = KC.ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "✓")).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { k ->
                            KBtn(k, {
                                wrong = false
                                when (k) {
                                    "⌫" -> typed = typed.dropLast(1)
                                    "✓" -> if (typed == (q.first * q.second).toString()) onPass() else { wrong = true; typed = "" }
                                    else -> if (typed.length < 3) typed += k
                                }
                            }, Modifier.weight(1f), color = if (k == "✓") KC.good else Color(0xFF8C7BB5), size = 24)
                        }
                    }
                }
                KBtn("إلغاء", onClose, Modifier.fillMaxWidth(), color = Color(0xFFEFE8F7), fg = KC.ink)
            }
        }
    }
}

/** زر «أحتاج مساعدة»: لا يتّصل تلقائياً؛ يفتح شاشة الاتصال ليضغط الكبير أو الطفل زر الاتصال بنفسه. */
@Composable
fun KidHelp(onClose: () -> Unit) {
    val ctx = LocalContext.current
    Dialog(onDismissRequest = onClose) {
        KCard(Modifier.fillMaxWidth(), color = Color(0xFFFFF0EC), border = KC.bad) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Cat(Mood.Worry, Modifier.size(110.dp))
                Text("هَل هُناكَ خَطَرٌ حَقيقِيٌّ الآن؟", color = KC.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text("نادِ كَبيراً بِصَوتٍ عالٍ أَوَّلاً! وإِذا لَم يَكُن مَعَكَ كَبير:", color = KC.ink2, fontSize = 19.sp, textAlign = TextAlign.Center, lineHeight = 30.sp)
                KBtn("🚑 الإِسعاف 997", { ctx.dial("997") }, Modifier.fillMaxWidth(), color = KC.bad)
                KBtn("🚒 الحَريق 998", { ctx.dial("998") }, Modifier.fillMaxWidth(), color = Color(0xFFE07A1F))
                KBtn("لا، كُنتُ أَلعَب", onClose, Modifier.fillMaxWidth(), color = Color(0xFFEFE8F7), fg = KC.ink)
            }
        }
    }
}

@Composable
fun KSpacer(h: Int = 12) = Spacer(Modifier.height(h.dp))
