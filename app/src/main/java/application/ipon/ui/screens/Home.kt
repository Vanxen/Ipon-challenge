package application.ipon.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import application.ipon.ui.components.*
import application.ipon.utils.*
import application.ipon.viewmodel.State
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun Home(s: State, go: (Int) -> Unit) {
    val today = LocalDate.now()
    val ratio = if (s.target > 0) s.total.toFloat() / s.target else 0f
    val progress by animateFloatAsState(ratio.coerceIn(0f, 1f), tween(1000), label = "hero")
    val run = streak(s.txs.filter { it.amount > 0 }.map { it.day }.toSet(), today.toEpochDay())
    val badges = listOfNotNull("First deposit".takeIf { s.txs.any { it.amount > 0 } }, "First ₱1,000".takeIf { s.total >= 100000 },
        "First ₱5,000".takeIf { s.total >= 500000 }, "7-day streak".takeIf { run >= 7 }, "30-day streak".takeIf { run >= 30 },
        "Halfway there".takeIf { s.goals.any { s.saved(it.id) * 2 >= it.target } }, "Goal completed".takeIf { s.goals.any { s.saved(it.id) >= it.target } })
    Page {
        item { Column {
            Text(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")), color = MaterialTheme.colorScheme.primary)
            Title("Kumusta, ipon tayo!")
        } }
        item { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0B6B4B), Color(0xFF10352B), Color(0xFF17212B))))
            .padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Total savings", color = Color(0xFFB7E4D2))
            Text(money(s.total), color = Color.White, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(10.dp), color = Color(0xFF5CF2B8), trackColor = Color(0x33FFFFFF))
            Text("%.1f%% of %s".format(ratio * 100, money(s.target)), color = Color.White)
            Text("${money((s.target - s.total).coerceAtLeast(0))} remaining", color = Color(0xFFB7E4D2))
        } }
        item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(listOf("Add money" to 1, "Withdraw" to 1), listOf("New challenge" to 1, "View history" to 2)).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, tab) -> FilledTonalButton({ go(tab) }, Modifier.weight(1f).height(52.dp)) { Text(label) } }
                }
            }
        } }
        item { Panel {
            Text("Overview", style = MaterialTheme.typography.titleMedium)
            Text("🎯 Active challenges: ${s.goals.count { !it.paused }}")
            Text("🔥 Streak: $run days")
            Text("💰 Total deposits: ${money(s.txs.filter { it.amount > 0 }.sumOf { it.amount })}")
            Text(if (badges.isEmpty()) "Make your first deposit to earn a badge." else badges.joinToString("\n") { "🏅 $it" })
        } }
        item { Text("Recent activity", style = MaterialTheme.typography.titleLarge) }
        if (s.txs.isEmpty()) item { Text("No transactions yet. Tap Add money to start.") }
        items(s.txs.take(5).size) { i ->
            val t = s.txs[i]
            Panel { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(if (t.amount > 0) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, if (t.amount > 0) "Deposit" else "Withdrawal",
                    tint = if (t.amount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                Column(Modifier.weight(1f)) {
                    Text(t.note.ifEmpty { s.goals.find { it.id == t.goalId }?.name ?: "" })
                    Text(LocalDate.ofEpochDay(t.day).toString(), style = MaterialTheme.typography.labelSmall)
                }
                Text(money(t.amount), fontWeight = FontWeight.Bold)
            } }
        }
    }
}
