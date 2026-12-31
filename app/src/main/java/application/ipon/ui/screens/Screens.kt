package application.ipon.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import application.ipon.data.*
import application.ipon.ui.components.*
import application.ipon.utils.*
import application.ipon.viewmodel.*
import application.ipon.viewmodel.State
import java.time.LocalDate

@Composable
private fun Page(content: LazyListScope.() -> Unit) = LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)

@Composable
fun Home(s: State, start: () -> Unit) = Page {
    val today = LocalDate.now().toEpochDay()
    item { Title("Kumusta, ipon tayo!") }
    item { Ring(if (s.target > 0) s.total.toFloat() / s.target else 0f) }
    item { Panel {
        Text("Total savings"); Title(money(s.total))
        Text("Goal: ${money(s.target)}")
        Text("Streak: ${streak(s.txs.filter { it.amount > 0 }.map { it.day }.toSet(), today)} days")
        Text("Active challenges: ${s.goals.count { !it.paused }}")
        Button(start) { Text("Add savings") }
    } }
    val badges = listOfNotNull("First deposit".takeIf { s.txs.any { it.amount > 0 } }, "First ₱1,000".takeIf { s.total >= 100000 },
        "Halfway there".takeIf { s.target > 0 && s.total * 2 >= s.target }, "Goal completed".takeIf { s.goals.any { s.saved(it.id) >= it.target } })
    if (badges.isNotEmpty()) item { Panel { Text("Badges"); badges.forEach { Text("🏅 $it") } } }
    if (s.txs.isNotEmpty()) item { Title("Recent") }
    items(s.txs.take(5)) { t -> Panel { Text(money(t.amount)); Text(s.goals.find { it.id == t.goalId }?.name ?: "") } }
}

@Composable
private fun AmountDialog(title: String, label: String, initialText: String, initialAmount: String, dismiss: () -> Unit, ok: (String, Long) -> Boolean) {
    var text by remember { mutableStateOf(initialText) }
    var amount by remember { mutableStateOf(initialAmount) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = dismiss, title = { Text(title) }, text = { Column {
        OutlinedTextField(text, { text = it }, label = { Text(label) })
        OutlinedTextField(amount, { amount = it; error = false }, label = { Text("Amount (₱)") }, isError = error,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        if (error) Text("Enter a valid amount, within the balance and with a name for new challenges.", color = MaterialTheme.colorScheme.error)
    } }, confirmButton = { TextButton({
        val c = toCents(amount)
        if (c != null && ok(text.trim(), c)) dismiss() else error = true
    }) { Text("Save") } }, dismissButton = { TextButton(dismiss) { Text("Cancel") } })
}

@Composable
private fun Confirm(text: String, dismiss: () -> Unit, ok: () -> Unit) = AlertDialog(onDismissRequest = dismiss, text = { Text(text) },
    confirmButton = { TextButton({ ok(); dismiss() }) { Text("Delete") } }, dismissButton = { TextButton(dismiss) { Text("Cancel") } })

@Composable
fun Challenges(s: State, vm: IponViewModel) {
    var create by remember { mutableStateOf<Pair<String, String>?>(null) }
    var entry by remember { mutableStateOf<Pair<Goal, Int>?>(null) }
    var remove by remember { mutableStateOf<Goal?>(null) }
    Page {
        item { Title("Challenges") }
        item { Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Custom" to "", "30-Day" to "3000", "52-Week" to "13780", "Daily" to "1500", "Emergency Fund" to "10000", "New Phone" to "15000", "Travel" to "20000")
                .forEach { (n, a) -> AssistChip({ create = (if (n == "Custom") "" else n) to a }, { Text(n) }) }
        } }
        if (s.goals.isEmpty()) item { Text("Tap a preset above to start your first challenge.") }
        items(s.goals, key = { it.id }) { g ->
            val saved = s.saved(g.id)
            Panel {
                Text(g.name + if (g.paused) " (paused)" else if (saved >= g.target) " ✅" else "", style = MaterialTheme.typography.titleLarge)
                Text("${money(saved)} of ${money(g.target)}")
                LinearProgressIndicator(progress = { (saved.toFloat() / g.target).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Row {
                    TextButton({ entry = g to 1 }, enabled = !g.paused) { Text("Deposit") }
                    TextButton({ entry = g to -1 }, enabled = !g.paused && saved > 0) { Text("Withdraw") }
                }
                Row {
                    TextButton({ vm.toggle(g) }) { Text(if (g.paused) "Resume" else "Pause") }
                    TextButton({ remove = g }) { Text("Delete") }
                }
            }
        }
    }
    create?.let { (n, a) -> AmountDialog("New challenge", "Name", n, a, { create = null }) { name, c ->
        if (name.isNotEmpty()) vm.create(name, c)
        name.isNotEmpty()
    } }
    entry?.let { (g, sign) -> AmountDialog(if (sign > 0) "Deposit" else "Withdraw", "Note", "", "", { entry = null }) { note, c ->
        val valid = sign > 0 || c <= s.saved(g.id)
        if (valid) vm.record(g, c * sign, note)
        valid
    } }
    remove?.let { g -> Confirm("Delete ${g.name} and its transactions?", { remove = null }) { vm.delete(g) } }
}

@Composable
fun Activity(s: State, vm: IponViewModel) {
    var remove by remember { mutableStateOf<Tx?>(null) }
    Page {
        item { Title("Activity") }
        if (s.txs.isEmpty()) item { Text("Deposits and withdrawals will appear here.") }
        items(s.txs, key = { it.id }) { t -> Panel {
            Text(money(t.amount), style = MaterialTheme.typography.titleLarge)
            Text("${s.goals.find { it.id == t.goalId }?.name ?: ""}, ${LocalDate.ofEpochDay(t.day)}")
            if (t.note.isNotEmpty()) Text(t.note)
            TextButton({ remove = t }, enabled = s.saved(t.goalId) >= t.amount) { Text("Delete") }
        } }
    }
    remove?.let { t -> Confirm("Delete this transaction?", { remove = null }) { vm.delete(t) } }
}

@Composable
fun Analytics(s: State) = Page {
    val today = LocalDate.now().toEpochDay()
    val week = (today - 6..today).map { d -> d to s.txs.filter { it.day == d }.sumOf { it.amount } }
    val max = week.maxOf { kotlin.math.abs(it.second) }.coerceAtLeast(1)
    item { Title("Analytics") }
    item { Panel {
        Text("Deposits: ${money(s.txs.filter { it.amount > 0 }.sumOf { it.amount })}")
        Text("Withdrawals: ${money(-s.txs.filter { it.amount < 0 }.sumOf { it.amount })}")
        Text("Net savings: ${money(s.total)}")
        Text("This month: ${money(s.txs.filter { LocalDate.ofEpochDay(it.day).withDayOfMonth(1) == LocalDate.now().withDayOfMonth(1) }.sumOf { it.amount })}")
        Text("Challenges completed: ${s.goals.count { s.saved(it.id) >= it.target }} of ${s.goals.size}")
    } }
    item { Panel {
        Text("Last 7 days (net)")
        Row(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            week.forEach { (d, v) -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(24.dp).height((130f * kotlin.math.abs(v) / max).dp)
                    .background(if (v < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary))
                Text(LocalDate.ofEpochDay(d).dayOfWeek.name.take(3), style = MaterialTheme.typography.labelSmall)
            } }
        }
    } }
}

@Composable
fun Settings(vm: IponViewModel, mode: String, setMode: (String) -> Unit) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    Page {
        item { Title("Settings") }
        item { Panel {
            Text("Theme")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("System", "Light", "Dark").forEach { m -> FilterChip(mode == m, { setMode(m) }, { Text(m) }) }
            }
        } }
        item { Panel {
            Button({
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, vm.export())
                context.startActivity(Intent.createChooser(send, "Export data"))
            }) { Text("Export data as JSON") }
            OutlinedButton({ confirm = true }) { Text("Clear all data") }
        } }
        item { Text("Privacy: your records stay on this phone. They leave it only if you export them.") }
    }
    if (confirm) Confirm("Delete all challenges and transactions?", { confirm = false }) { vm.clear() }
}
