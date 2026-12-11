package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.AcousticEngine
import com.example.core.audio.AcousticTelemetryState
import com.example.core.audio.AudioInputMode
import com.example.core.audio.HarmonicToneKind
import com.example.data.db.AppDatabase
import com.example.data.db.BideLagunEvidenceEntity
import com.example.data.db.PurplePointEntity
import com.example.data.repository.BideLagunRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class BideLagunStatus { IDLE, ALERT_ACTIVE, COERCION_SILENT }

data class SafeRouteState(
    val active: Boolean = false,
    val destination: String = "Regreso a casa · Plaza Indautxu",
    val totalMinutes: Int = 15,
    val secondsRemaining: Int = 0
)

data class BideLagunUiState(
    val status: BideLagunStatus = BideLagunStatus.IDLE,
    val triggerReason: String = "",
    val lat: Double = 43.2630,
    val lng: Double = -2.9350,
    val headingLabel: String = "NE · Alameda Urquijo",
    val safeWord: String = "llámame ahora",
    val trustedContact: String = "Ane M. (Contacto Confianza 112)",
    val teamDispatched: Boolean = false,
    val dispatchedUnit: String = "",
    val etaSeconds: Int = 95,
    val stealthMode: Boolean = false,
    val fakeCallActive: Boolean = false,
    val fakeCallSeconds: Int = 0,
    val safeRoute: SafeRouteState = SafeRouteState()
)

class BideLagunViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).bideLagunDao()
    private val repository = BideLagunRepository(dao)
    private val acousticEngine = AcousticEngine(viewModelScope)

    val acousticState: StateFlow<AcousticTelemetryState> = acousticEngine.state

    val purplePoints: StateFlow<List<PurplePointEntity>> = repository.purplePoints
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val evidenceList: StateFlow<List<BideLagunEvidenceEntity>> = repository.evidencePackets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(BideLagunUiState())
    val uiState: StateFlow<BideLagunUiState> = _uiState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var etaJob: Job? = null
    private var fakeCallJob: Job? = null
    private var safeRouteJob: Job? = null

    init {
        acousticEngine.updateConfig(thresholdDb = 72, hysteresisSec = 2)
        viewModelScope.launch {
            repository.initSeed()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun postNotice(msg: String) {
        _snackbarMessage.value = msg
    }

    fun switchAcousticMode(mode: AudioInputMode, hasRecordPermission: Boolean) {
        acousticEngine.switchMode(mode, hasRecordPermission)
    }

    fun triggerSos(reason: String, stealth: Boolean = false) {
        val liveDb = maxOf(acousticState.value.currentDb.toInt(), if (reason.contains("Safe Word", ignoreCase = true)) 76 else 78)
        _uiState.update {
            it.copy(
                status = BideLagunStatus.ALERT_ACTIVE,
                triggerReason = reason,
                teamDispatched = false,
                etaSeconds = 95,
                stealthMode = stealth
            )
        }
        viewModelScope.launch {
            val st = _uiState.value
            repository.addEvidencePacket(st.lat, st.lng, reason, liveDb)
            postNotice("Alerta BideLagun E2EE activada · Paquete SHA-256 custodiado")
        }
    }

    fun toggleStealth() {
        _uiState.update { it.copy(stealthMode = !it.stealthMode) }
    }

    fun startFakeCall() {
        fakeCallJob?.cancel()
        acousticEngine.playHarmonicTone(HarmonicToneKind.FAKE_CALL_RING)
        _uiState.update { it.copy(fakeCallActive = true, fakeCallSeconds = 0) }
        fakeCallJob = viewModelScope.launch {
            while (_uiState.value.fakeCallActive && isActive) {
                delay(1000)
                _uiState.update { it.copy(fakeCallSeconds = it.fakeCallSeconds + 1) }
            }
        }
    }

    fun stopFakeCall() {
        fakeCallJob?.cancel()
        _uiState.update { it.copy(fakeCallActive = false, fakeCallSeconds = 0) }
    }

    fun submitPin(pin: String): String {
        return when (pin.trim()) {
            "9999" -> {
                _uiState.update { cur ->
                    val reason = if ("COACCIÓN" in cur.triggerReason) cur.triggerReason
                    else "${cur.triggerReason.ifBlank { "SOS" }} · [CÓDIGO COACCIÓN 9999]"
                    cur.copy(status = BideLagunStatus.COERCION_SILENT, triggerReason = reason, stealthMode = true)
                }
                viewModelScope.launch {
                    val st = _uiState.value
                    val liveDb = maxOf(acousticState.value.currentDb.toInt(), 75)
                    repository.addEvidencePacket(
                        st.lat, st.lng, "PIN DE COACCIÓN 9999 INTRODUCIDO BAJO AMENAZA", liveDb
                    )
                }
                "Alerta silenciosa escalada por Coacción (pantalla simulada en reposo)"
            }
            "1234" -> {
                etaJob?.cancel()
                safeRouteJob?.cancel()
                _uiState.update { cur ->
                    BideLagunUiState(
                        safeWord = cur.safeWord,
                        trustedContact = cur.trustedContact
                    )
                }
                viewModelScope.launch {
                    repository.clearEvidence()
                }
                "Falsa alarma confirmada · Evidencia destruida (RGPD)"
            }
            else -> "PIN incorrecto (Use 1234 para cancelar o 9999 bajo coacción)"
        }
    }

    fun dispatchPuntoMoradoTeam(unitName: String) {
        etaJob?.cancel()
        _uiState.update {
            it.copy(teamDispatched = true, dispatchedUnit = unitName, etaSeconds = 95)
        }
        etaJob = viewModelScope.launch {
            while (_uiState.value.teamDispatched && _uiState.value.etaSeconds > 5 && isActive) {
                delay(2000)
                _uiState.update {
                    it.copy(etaSeconds = (it.etaSeconds - 4).coerceAtLeast(5))
                }
            }
        }
        postNotice("Equipo $unitName despachado · ETA 95s")
    }

    fun startSafeRoute(destination: String, minutes: Int) {
        safeRouteJob?.cancel()
        val secs = minutes.coerceIn(1, 120) * 60
        _uiState.update {
            it.copy(
                safeRoute = SafeRouteState(
                    active = true,
                    destination = destination.ifBlank { "Trayecto Seguro Nocturno" },
                    totalMinutes = minutes,
                    secondsRemaining = secs
                )
            )
        }
        safeRouteJob = viewModelScope.launch {
            while (_uiState.value.safeRoute.active && _uiState.value.safeRoute.secondsRemaining > 0 && isActive) {
                delay(1000)
                val rem = _uiState.value.safeRoute.secondsRemaining - 1
                _uiState.update { it.copy(safeRoute = it.safeRoute.copy(secondsRemaining = rem)) }
                if (rem <= 0) {
                    _uiState.update { it.copy(safeRoute = it.safeRoute.copy(active = false)) }
                    triggerSos("Trayecto Seguro vencido sin confirmación en ${_uiState.value.safeRoute.destination}", false)
                }
            }
        }
        postNotice("Trayecto Seguro iniciado ($minutes min)")
    }

    fun confirmArrivedHome() {
        safeRouteJob?.cancel()
        _uiState.update {
            it.copy(safeRoute = it.safeRoute.copy(active = false, secondsRemaining = 0))
        }
        postNotice("Llegada confirmada · Trayecto Seguro finalizado")
    }

    fun simulateRouteExpired() {
        safeRouteJob?.cancel()
        val dest = _uiState.value.safeRoute.destination
        _uiState.update {
            it.copy(safeRoute = it.safeRoute.copy(active = false, secondsRemaining = 0))
        }
        triggerSos("Trayecto Seguro vencido sin check-in ($dest)", false)
    }

    fun updateSafetySettings(safeWord: String, trustedContact: String) {
        _uiState.update {
            it.copy(
                safeWord = safeWord.trim().ifBlank { "llámame ahora" },
                trustedContact = trustedContact.trim().ifBlank { "Contacto Confianza 112" }
            )
        }
        postNotice("Preferencias de seguridad actualizadas")
    }

    fun purgeEvidenceNow() {
        viewModelScope.launch {
            repository.clearEvidence()
            postNotice("Bóveda local purgada conforme al RGPD")
        }
    }

    override fun onCleared() {
        super.onCleared()
        acousticEngine.release()
    }
}
