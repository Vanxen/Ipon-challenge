package application.ipon.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import application.ipon.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class State(val goals: List<Goal> = emptyList(), val txs: List<Tx> = emptyList()) {
    fun saved(id: Long) = txs.filter { it.goalId == id }.sumOf { it.amount }
    val total get() = txs.sumOf { it.amount }
    val target get() = goals.sumOf { it.target }
}

class IponViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = IponDb.get(app).dao()
    val state = combine(dao.goals(), dao.txs()) { g, t -> State(g, t) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), State())

    fun create(name: String, target: Long) = viewModelScope.launch { dao.add(Goal(name = name, target = target)) }
    fun toggle(g: Goal) = viewModelScope.launch { dao.update(g.copy(paused = !g.paused)) }
    fun delete(g: Goal) = viewModelScope.launch { dao.delete(g) }
    fun record(g: Goal, amount: Long, note: String) = viewModelScope.launch {
        if (state.value.saved(g.id) + amount >= 0) dao.add(Tx(goalId = g.id, amount = amount, note = note, day = LocalDate.now().toEpochDay()))
    }
    fun delete(t: Tx) = viewModelScope.launch {
        if (state.value.saved(t.goalId) - t.amount >= 0) dao.delete(t)
    }
    fun edit(g: Goal) = viewModelScope.launch { dao.update(g) }
    fun edit(t: Tx) = viewModelScope.launch { dao.update(t) }
    fun clear() = viewModelScope.launch { dao.clear() }
    fun export(): String = JSONObject()
        .put("goals", JSONArray(state.value.goals.map { JSONObject().put("id", it.id).put("name", it.name).put("targetCentavos", it.target).put("paused", it.paused) }))
        .put("transactions", JSONArray(state.value.txs.map { JSONObject().put("goalId", it.goalId).put("centavos", it.amount).put("note", it.note).put("date", LocalDate.ofEpochDay(it.day).toString()) }))
        .toString(2)
}
