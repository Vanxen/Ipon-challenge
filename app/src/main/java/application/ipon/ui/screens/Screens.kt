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
fun Page(content: LazyListScope.() -> Unit) = LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)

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
    var sort by remember { mutableStateOf("Newest") }
    var edit by remember { mutableStateOf<Goal?>(null) }
    val shown = when (sort) {
        "Most progress" -> s.goals.sortedByDescending { s.saved(it.id).toDouble() / it.target }
        "Least progress" -> s.goals.sortedBy { s.saved(it.id).toDouble() / it.target }
        "Target" -> s.goals.sortedByDescending { it.target }
        else -> s.goals
    }
    Page {
        item { Title("Challenges") }
        item { Chips(listOf("Newest", "Most progress", "Least progress", "Target"), sort) { sort = it } }
        item { Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Custom" to "", "30-Day" to "3000", "52-Week" to "13780", "Daily" to "1500", "Emergency Fund" to "10000", "New Phone" to "15000", "Travel" to "20000")
                .forEach { (n, a) -> AssistChip({ create = (if (n == "Custom") "" else n) to a }, { Text(n) }) }
        } }
        if (s.goals.isEmpty()) item { Text("Tap a preset above to start your first challenge.") }
        items(shown, key = { it.id }) { g ->
            val saved = s.saved(g.id)
            Panel {
                Text(g.name + if (g.paused) " (paused)" else if (saved >= g.target) " ✅" else "", style = MaterialTheme.typography.titleLarge)
                Text("${money(saved)} of ${money(g.target)}")
                Text("${money((g.target - saved).coerceAtLeast(0))} to go, ${saved * 100 / g.target}%")
                LinearProgressIndicator(progress = { (saved.toFloat() / g.target).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Row {
                    TextButton({ entry = g to 1 }, enabled = !g.paused) { Text("Deposit") }
                    TextButton({ entry = g to -1 }, enabled = !g.paused && saved > 0) { Text("Withdraw") }
                }
                Row {
                    TextButton({ vm.toggle(g) }) { Text(if (g.paused) "Resume" else "Pause") }
                    TextButton({ edit = g }) { Text("Edit") }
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
    edit?.let { g -> AmountDialog("Edit challenge", "Name", g.name, plain(g.target), { edit = null }) { name, c ->
        if (name.isNotEmpty()) vm.edit(g.copy(name = name, target = c))
        name.isNotEmpty()
    } }
    remove?.let { g -> Confirm("Delete ${g.name} and its transactions?", { remove = null }) { vm.delete(g) } }
}

@Composable
fun Activity(s: State, vm: IponViewModel) {
    var remove by remember { mutableStateOf<Tx?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var edit by remember { mutableStateOf<Tx?>(null) }
    val shown = s.txs.filter { t ->
        (filter == "All" || (filter == "Deposits") == (t.amount > 0)) &&
            "${t.note} ${s.goals.find { it.id == t.goalId }?.name}".contains(query, ignoreCase = true)
    }
    Page {
        item { Title("Activity") }
        item { OutlinedTextField(query, { query = it }, label = { Text("Search") }, modifier = Modifier.fillMaxWidth()) }
        item { Chips(listOf("All", "Deposits", "Withdrawals"), filter) { filter = it } }
        if (shown.isEmpty()) item { Text("No transactions to show.") }
        items(shown, key = { it.id }) { t -> Panel {
            Text(money(t.amount), style = MaterialTheme.typography.titleLarge)
            Text("${s.goals.find { it.id == t.goalId }?.name ?: ""}, ${LocalDate.ofEpochDay(t.day)}")
            if (t.note.isNotEmpty()) Text(t.note)
            TextButton({ edit = t }) { Text("Edit") }
            TextButton({ remove = t }, enabled = s.saved(t.goalId) >= t.amount) { Text("Delete") }
        } }
    }
    edit?.let { t -> AmountDialog("Edit transaction", "Note", t.note, plain(kotlin.math.abs(t.amount)), { edit = null }) { note, c ->
        val amount = if (t.amount > 0) c else -c
        val ok = balanceOk(s.saved(t.goalId), t.amount, amount)
        if (ok) vm.edit(t.copy(amount = amount, note = note))
        ok
    } }
    remove?.let { t -> Confirm("Delete this transaction?", { remove = null }) { vm.delete(t) } }
}

@Composable
fun Chips(options: List<String>, selected: String, pick: (String) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> FilterChip(selected == o, { pick(o) }, { Text(o) }) }
    }

@Composable
fun Analytics(s: State) {
    var period by remember { mutableStateOf("7 days") }
    val today = LocalDate.now().toEpochDay()
    val days = when (period) {
        "7 days" -> 7L
        "30 days" -> 30L
        "90 days" -> 90L
        "1 year" -> 365L
        else -> (today - (s.txs.minOfOrNull { it.day } ?: today) + 1).coerceAtLeast(7)
    }
    val txs = s.txs.filter { it.day > today - days }
    val size = (days + 6) / 7
    val bars = (6 downTo 0).map { i ->
        val end = today - i * size
        end to txs.filter { it.day > end - size && it.day <= end }.sumOf { it.amount }
    }
    val max = bars.maxOf { kotlin.math.abs(it.second) }.coerceAtLeast(1)
    Page {
        item { Title("Analytics") }
        item { Chips(listOf("7 days", "30 days", "90 days", "1 year", "All time"), period) { period = it } }
        if (txs.isEmpty()) item { Text("No transactions in this period yet.") }
        item { Panel {
            Text("Deposits: ${money(txs.filter { it.amount > 0 }.sumOf { it.amount })}")
            Text("Withdrawals: ${money(-txs.filter { it.amount < 0 }.sumOf { it.amount })}")
            Text("Net: ${money(txs.sumOf { it.amount })}")
            Text("Challenges completed: ${s.goals.count { s.saved(it.id) >= it.target }} of ${s.goals.size}")
        } }
        item { Panel {
            Text("Net savings, each bar up to $size day(s)")
            Row(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                bars.forEach { (d, v) -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(24.dp).height((130f * kotlin.math.abs(v) / max).dp)
                        .background(if (v < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary))
                    Text(LocalDate.ofEpochDay(d).let { "${it.monthValue}/${it.dayOfMonth}" }, style = MaterialTheme.typography.labelSmall)
                } }
            }
        } }
    }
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
