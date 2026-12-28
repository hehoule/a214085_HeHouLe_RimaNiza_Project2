package com.example.a214085_hehoule_rimaniza_project2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.a214085_hehoule_rimaniza_project2.data.DevicePosition
import com.example.a214085_hehoule_rimaniza_project2.data.RefillPoint
import com.example.a214085_hehoule_rimaniza_project2.data.GoalSettings
import com.example.a214085_hehoule_rimaniza_project2.data.HydrationUiState
import com.example.a214085_hehoule_rimaniza_project2.data.WaterEntry
import com.example.a214085_hehoule_rimaniza_project2.data.repository.HydrationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.example.a214085_hehoule_rimaniza_project2.data.ConnectedUiState
import com.example.a214085_hehoule_rimaniza_project2.data.repository.WeatherRepository
import com.example.a214085_hehoule_rimaniza_project2.data.repository.CommunityRepository
import com.example.a214085_hehoule_rimaniza_project2.sensors.LocationSource
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.util.UUID
import kotlin.math.*

// 保存成功通知只负责告诉界面结果，不把导航控制器放进状态管理类。
enum class SaveResult { RECORD_SAVED, RECORD_DELETED, GOAL_SAVED }

class HydrationViewModel(
    private val repository: HydrationRepository,
    private val weatherRepository: WeatherRepository? = null,
    private val locationSource: LocationSource? = null,
    private val communityRepository: CommunityRepository? = null
) : ViewModel() {
    private val connectedState = MutableStateFlow(ConnectedUiState(cloudConfigured = communityRepository?.isConfigured == true))
    val connectedUiState: StateFlow<ConnectedUiState> = connectedState.asStateFlow()
    private var locationJob: Job? = null
    private var locationRequestId = 0
    private var cloudJob: Job? = null
    private var draftId = UUID.randomUUID().toString()

    // 对最新的五十个点计算直线距离，按距离排列，不向云端发送查询者的坐标。
    private fun nearby(points: List<RefillPoint>, position: DevicePosition?): List<RefillPoint> {
        if (position == null) return points.map { it.copy(distanceKm = null) }
        val lat = Math.toRadians(position.latitude)
        return points.map { point ->
            val destination = Math.toRadians(point.latitude)
            val dLon = Math.toRadians(point.longitude - position.longitude)
            val a = sin((destination - lat) / 2).pow(2) +
                cos(lat) * cos(destination) * sin(dLon / 2).pow(2)
            point.copy(distanceKm = 12742.0 * asin(sqrt(a.coerceIn(0.0, 1.0))))
        }.sortedBy { it.distanceKm }
    }

    fun locationPermissionDenied() {
        stopLocationRequest()
        connectedState.update { it.copy(position = null, points = nearby(it.points, null), weather = null, weatherError = "Location permission was not granted. You can still use your local drink log.") }
    }

    fun locateAndLoadWeather() {
        val requestId = ++locationRequestId
        locationJob?.cancel()
        connectedState.update { it.copy(isLocating = true, isWeatherLoading = false, weatherError = null,
            weather = null, position = null, points = nearby(it.points, null)) }
        locationJob = viewModelScope.launch {
            try {
                val position = requireNotNull(locationSource).currentPosition()
                connectedState.update { it.copy(position = position, isLocating = false, isWeatherLoading = true,
                    points = nearby(it.points, position)) }
                val weather = requireNotNull(weatherRepository).fetch(position)
                connectedState.update { it.copy(weather = weather, isWeatherLoading = false) }
            } catch (timeout: TimeoutCancellationException) {
                connectedState.update { it.copy(weatherError = "No location received. Check Location settings or set a location in the emulator, then retry.") }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: SecurityException) {
                locationPermissionDenied()
            } catch (error: Exception) {
                connectedState.update { it.copy(weatherError = if (it.position == null)
                    "Could not get location. Turn on device location and try again."
                    else "Could not load live weather. Check your internet connection and retry.") }
            } finally {
                if (requestId == locationRequestId) connectedState.update { it.copy(isLocating = false, isWeatherLoading = false) }
            }
        }
    }

    // 页面离开前台时停止本次传感器和网络请求，不申请后台定位。
    fun stopLocationRequest() {
        ++locationRequestId
        locationJob?.cancel()
        connectedState.update { it.copy(isLocating = false, isWeatherLoading = false) }
    }

    fun connectCommunity() {
        if (communityRepository?.isConfigured != true) return
        cloudJob?.cancel()
        connectedState.update { it.copy(cloudLoading = true, cloudError = null, cloudFromCache = true) }
        cloudJob = viewModelScope.launch {
            try {
                val uid = withTimeout(20000) { communityRepository.signIn() }
                connectedState.update { it.copy(cloudUserId = uid) }
                communityRepository.observePoints().collect { snapshot ->
                    connectedState.update { it.copy(points = nearby(snapshot.points, it.position), cloudFromCache = snapshot.fromCache,
                        cloudLoading = false, cloudError = null) }
                }
            } catch (timeout: TimeoutCancellationException) {
                connectedState.update { it.copy(cloudLoading = false, cloudFromCache = true, cloudError = "Sign-in timed out. Check your connection and retry.") }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                connectedState.update { it.copy(cloudLoading = false, cloudFromCache = true,
                    cloudError = "Cloud unavailable. Check internet, Firebase Anonymous sign-in and Firestore rules, then retry.") }
            }
        }
    }

    fun disconnectCommunity() { cloudJob?.cancel(); cloudJob = null }

    fun publishPoint(name: String, note: String, consent: Boolean): String? {
        val title = name.trim()
        if (communityRepository?.isConfigured != true) return "Firebase setup is required."
        if (title.length !in 2..60) return "Enter a place name (2-60 characters)."
        if (note.trim().length > 160) return "Keep the note within 160 characters."
        if (!consent) return "Confirm that this is a public refill point you want to share."
        val position = connectedState.value.position ?: return "Get your device location on the Weather screen first."
        if (!position.accuracyMeters.isFinite() || position.accuracyMeters !in 0f..100f) return "Location is too approximate for sharing a refill point. Enable precise location and try again."
        if (System.currentTimeMillis() - position.capturedAtMillis !in 0L..(10 * 60 * 1000L)) return "Refresh your location before sharing."
        if (connectedState.value.deletingId != null) return "Wait for the current deletion to finish."
        if (connectedState.value.isPublishing) return "An upload is already waiting for server confirmation."
        connectedState.update { it.copy(isPublishing = true, cloudError = null,
            cloudMessage = "Uploading... Waiting for server confirmation. Stay online; do not submit again.") }
        val id = draftId
        viewModelScope.launch {
            try {
                withTimeout(20000) { communityRepository.signIn() }
                communityRepository.publish(id, title, note.trim(), position)
                draftId = UUID.randomUUID().toString()
                connectedState.update { it.copy(lastPublishedId = id, cloudMessage = "Saved to Firestore. The server confirmed this upload.") }
            } catch (timeout: TimeoutCancellationException) {
                connectedState.update { it.copy(cloudError = "Sign-in timed out. Please retry when online.", cloudMessage = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                connectedState.update { it.copy(cloudError = "Upload failed. Check the connection and Firestore setup, then retry.", cloudMessage = null) }
            } finally { connectedState.update { it.copy(isPublishing = false) } }
        }
        return null
    }

    fun deletePoint(id: String) {
        val point = connectedState.value.points.find { it.id == id } ?: return
        if (point.pending || connectedState.value.isPublishing || point.ownerId != connectedState.value.cloudUserId || connectedState.value.deletingId != null) return
        connectedState.update { it.copy(deletingId = id, cloudError = null, cloudMessage = "Deleting... Waiting for server confirmation.") }
        viewModelScope.launch {
            try {
                requireNotNull(communityRepository).delete(id)
                connectedState.update { it.copy(cloudMessage = "Your refill point was deleted from Firestore.") }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { connectedState.update { it.copy(cloudError = "Could not delete this point. Try again when online.", cloudMessage = null) } }
            finally { connectedState.update { it.copy(deletingId = null) } }
        }
    }

    private val mutableUiState = MutableStateFlow(HydrationUiState())
    val uiState: StateFlow<HydrationUiState> = mutableUiState.asStateFlow()
    private val results = Channel<SaveResult>(Channel.BUFFERED)
    val saveResults = results.receiveAsFlow()
    private var observation: Job? = null

    init { loadData() }

    // 先保证默认设置存在，再持续观察数据库；不是读取一次就停止。
    fun loadData() {
        observation?.cancel()
        mutableUiState.update { it.copy(isLoading = true, loadError = null) }
        observation = viewModelScope.launch {
            try {
                repository.initialize()
                combine(repository.getAll(), repository.observeSettings()) { entries, settings ->
                    entries to (settings ?: GoalSettings())
                }.collect { (entries, settings) ->
                    mutableUiState.update { current ->
                        recalculate(current.copy(entries = entries,
                            dailyGoalOz = settings.dailyGoalOz,
                            cupSizeOz = settings.cupSizeOz,
                            isLoading = false, loadError = null))
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                mutableUiState.update { it.copy(isLoading = false,
                    loadError = "Could not load saved data. Please try again.") }
            }
        }
    }

    // 统一验证：容量必须是有限正数，并限制误输入的极端值。
    private fun amount(text: String): Double? = text.trim().toDoubleOrNull()
        ?.takeIf { it.isFinite() && it >= 0.1 && it <= 10000.0 }

    // 返回文字表示验证失败；返回空值表示已开始保存，跳转要等成功通知。
    fun saveEntry(name: String, amountText: String, id: Long? = null): String? {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || cleanName.length > 40) return "Enter a drink name (1-40 characters)."
        val value = amount(amountText) ?: return "Enter an amount from 0.1 to 10,000 oz."
        if (id != null && uiState.value.entries.none { it.id == id }) return "This record is no longer available."
        return write(SaveResult.RECORD_SAVED) {
            val record = WaterEntry(id = id ?: 0, drinkName = cleanName, amountOz = value)
            if (id == null) repository.insert(record) else repository.update(record)
        }
    }

    fun deleteEntry(id: Long): String? = write(SaveResult.RECORD_DELETED) { repository.delete(id) }

    fun updateGoal(goalText: String, cupText: String): String? {
        val goal = amount(goalText) ?: return "Enter a goal from 0.1 to 10,000 oz."
        val cup = amount(cupText) ?: return "Enter a cup size from 0.1 to 10,000 oz."
        return write(SaveResult.GOAL_SAVED) { repository.saveSettings(GoalSettings(dailyGoalOz = goal, cupSizeOz = cup)) }
    }

    // 用户确认后才清空数据库中的饮品记录，个人设置表保持不变。
    fun startNewDay(): String? = write { repository.clearRecords() }
    fun dismissError() { mutableUiState.update { it.copy(operationError = null) } }

    // 写入运行在协程中；成功后通知页面，失败时保留表单并显示错误。
    private fun write(result: SaveResult? = null, operation: suspend () -> Unit): String? {
        if (uiState.value.isLoading || uiState.value.loadError != null) return "Wait for saved data to load."
        if (uiState.value.isSaving) return "A save is already in progress."
        mutableUiState.update { it.copy(isSaving = true, operationError = null) }
        viewModelScope.launch {
            try {
                operation()
                if (result != null) results.send(result)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                mutableUiState.update { it.copy(operationError = "Could not save the change. Your form is kept; please try again.") }
            } finally {
                mutableUiState.update { it.copy(isSaving = false) }
            }
        }
        return null
    }

    // 问答重点：所有统计在这里计算，页面和数据实体都不做这些业务计算。
    private fun recalculate(state: HydrationUiState): HydrationUiState {
        val total = state.entries.sumOf { it.amountOz }
        val remaining = (state.dailyGoalOz - total).coerceAtLeast(0.0)
        val ratio = (total / state.dailyGoalOz).coerceIn(0.0, 1.0)
        return state.copy(totalOz = total, remainingOz = remaining, progress = ratio.toFloat(),
            percent = (ratio * 100).roundToInt(),
            cupsRemaining = ceil(remaining / state.cupSizeOz).toInt(),
            goalReached = total >= state.dailyGoalOz)
    }

    companion object {
        // 把应用级仓库传给状态管理类，方便测试时替换仓库。
        fun factory(repository: HydrationRepository, weatherRepository: WeatherRepository? = null,
            locationSource: LocationSource? = null, communityRepository: CommunityRepository? = null): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(HydrationViewModel::class.java))
                return HydrationViewModel(repository, weatherRepository, locationSource, communityRepository) as T
            }
        }
    }
}
