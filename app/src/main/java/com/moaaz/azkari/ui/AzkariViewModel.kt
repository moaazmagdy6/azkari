package com.moaaz.azkari.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moaaz.azkari.data.AppDatabase
import com.moaaz.azkari.data.AzkariSettings
import com.moaaz.azkari.data.CustomZikrEntity
import com.moaaz.azkari.data.DailyStatEntity
import com.moaaz.azkari.data.SettingsStore
import com.moaaz.azkari.reminders.ReminderWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AzkariUiState(
    val settings: AzkariSettings = AzkariSettings(),
    val todayStat: DailyStatEntity = DailyStatEntity(dateKey = todayKey()),
    val recentStats: List<DailyStatEntity> = emptyList(),
    val customAzkar: List<CustomZikrEntity> = emptyList(),
    val totalTasbeehAllTime: Int = 0
)

fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

class AzkariViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    private val settingsFlow = MutableStateFlow(settingsStore.load())

    init {
        ReminderWorker.scheduleAll(application, settingsFlow.value)
    }

    val uiState: StateFlow<AzkariUiState> = combine(
        settingsFlow,
        db.dailyStatDao().observeByDate(todayKey()),
        db.dailyStatDao().observeRecent(),
        db.customZikrDao().observeAll()
    ) { settings, today, recent, custom ->
        val safeToday = today ?: DailyStatEntity(dateKey = todayKey())
        AzkariUiState(
            settings = settings,
            todayStat = safeToday,
            recentStats = recent,
            customAzkar = custom,
            totalTasbeehAllTime = recent.sumOf { it.tasbeehCount }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AzkariUiState(settings = settingsFlow.value)
    )

    fun toggleDarkMode() {
        val next = settingsFlow.value.copy(darkMode = !settingsFlow.value.darkMode)
        updateSettings(next)
    }

    fun adjustFontSize(delta: Int) {
        val next = settingsFlow.value.copy(
            fontSizeSp = (settingsFlow.value.fontSizeSp + delta).coerceIn(16, 30)
        )
        updateSettings(next)
    }

    fun updateSettings(newSettings: AzkariSettings) {
        settingsStore.save(newSettings)
        settingsFlow.value = newSettings
        ReminderWorker.scheduleAll(getApplication(), newSettings)
    }

    fun incrementTasbeeh(amount: Int = 1) {
        viewModelScope.launch {
            val key = todayKey()
            val cur = db.dailyStatDao().getByDate(key) ?: DailyStatEntity(dateKey = key)
            db.dailyStatDao().upsert(cur.copy(tasbeehCount = cur.tasbeehCount + amount))
        }
    }

    fun markZikrCompleted(categoryId: String? = null) {
        viewModelScope.launch {
            val key = todayKey()
            val cur = db.dailyStatDao().getByDate(key) ?: DailyStatEntity(dateKey = key)
            val updated = cur.copy(
                azkarCompletedCount = cur.azkarCompletedCount + 1,
                morningDone = cur.morningDone || categoryId == "morning",
                eveningDone = cur.eveningDone || categoryId == "evening",
                sleepDone = cur.sleepDone || categoryId == "sleep"
            )
            db.dailyStatDao().upsert(updated)
        }
    }

    fun toggleHabit(habit: String) {
        viewModelScope.launch {
            val key = todayKey()
            val cur = db.dailyStatDao().getByDate(key) ?: DailyStatEntity(dateKey = key)
            val updated = when (habit) {
                "morning" -> cur.copy(morningDone = !cur.morningDone)
                "evening" -> cur.copy(eveningDone = !cur.eveningDone)
                "sleep" -> cur.copy(sleepDone = !cur.sleepDone)
                "witr" -> cur.copy(witrDone = !cur.witrDone)
                "quran" -> cur.copy(quranDone = !cur.quranDone)
                else -> cur
            }
            db.dailyStatDao().upsert(updated)
        }
    }

    fun addCustomZikr(title: String, text: String, count: Int, virtue: String) {
        viewModelScope.launch {
            db.customZikrDao().insert(
                CustomZikrEntity(
                    title = title.trim().ifEmpty { "ذكر خاص" },
                    text = text.trim(),
                    targetCount = count.coerceAtLeast(1),
                    virtue = virtue.trim()
                )
            )
        }
    }

    fun deleteCustomZikr(id: Long) {
        viewModelScope.launch {
            db.customZikrDao().deleteById(id)
        }
    }
}
