package com.example.jaasremote.ui.screens.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.model.DiscoveredDevice
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.TvDevice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SetupUiState(
    val discoveredDevices: List<DiscoveredDevice> = emptyList(),
    val isScanning: Boolean = false,
    val deviceName: String = "Xiaomi Mi Box 4K",
    val ipAddress: String = "",
    val model: String = "MIBOX4",
    val selectedProtocol: ProtocolType = ProtocolType.AUTO,
    val ipError: String? = null,
    val isTesting: Boolean = false,
    val testResultMessage: String? = null,
    val testSuccess: Boolean? = null,
)

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val repository: TvRepository,
) : ViewModel() {

    private val formState = MutableStateFlow(SetupUiState())

    val uiState: StateFlow<SetupUiState> = combine(
        formState,
        repository.discoveredDevices,
        repository.isScanning,
    ) { form, discovered, scanning ->
        form.copy(discoveredDevices = discovered, isScanning = scanning)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SetupUiState(),
    )

    fun startScan() {
        repository.startDiscovery()
    }

    fun stopScan() {
        repository.stopDiscovery()
    }

    fun onNameChanged(name: String) {
        formState.update { it.copy(deviceName = name) }
    }

    fun onIpChanged(ip: String) {
        formState.update {
            it.copy(
                ipAddress = ip.filter { ch -> ch.isDigit() || ch == '.' }.take(15),
                ipError = null,
                testResultMessage = null,
                testSuccess = null,
            )
        }
    }

    fun onProtocolSelected(protocol: ProtocolType) {
        formState.update { it.copy(selectedProtocol = protocol) }
    }

    fun pickDiscoveredDevice(device: DiscoveredDevice) {
        val preferred = when {
            device.supportsMiLink -> ProtocolType.AUTO
            device.supportsAndroidTvRemoteV2 -> ProtocolType.ANDROID_TV_REMOTE_V2
            else -> ProtocolType.AUTO
        }
        formState.update {
            it.copy(
                deviceName = device.name,
                ipAddress = device.host,
                model = device.model,
                selectedProtocol = preferred,
                ipError = null,
                testResultMessage = buildString {
                    append("Detected ports: ")
                    val list = buildList {
                        if (device.supportsMiLink) add("MiLink :6091")
                        if (device.supportsAndroidTvRemoteV2) add("ATV v2 :6466/6467")
                    }
                    append(list.joinToString(" · "))
                },
                testSuccess = true,
            )
        }
    }

    fun testConnection() {
        val host = formState.value.ipAddress.trim()
        if (!isValidIpv4(host)) {
            formState.update { it.copy(ipError = "Enter a valid local IPv4 address (e.g. 192.168.1.50).") }
            return
        }
        viewModelScope.launch {
            formState.update { it.copy(isTesting = true, testResultMessage = null, testSuccess = null) }
            val result = repository.probeHost(host)
            formState.update {
                it.copy(
                    isTesting = false,
                    testSuccess = result.isAnyOpen,
                    testResultMessage = if (result.isAnyOpen) {
                        "Reachable: ${result.summary()}"
                    } else {
                        "No MiLink (6091) or Android TV Remote (6466/6467) ports responded at $host."
                    },
                )
            }
        }
    }

    fun saveAndSelect(onDone: () -> Unit) {
        val state = formState.value
        val host = state.ipAddress.trim()
        if (!isValidIpv4(host)) {
            formState.update { it.copy(ipError = "Enter a valid local IPv4 address (e.g. 192.168.1.50).") }
            return
        }
        val cleanName = state.deviceName.trim().ifEmpty { "Xiaomi Mi Box 4K" }
        val device = TvDevice(
            id = "tv_$host",
            name = cleanName,
            host = host,
            model = state.model,
            preferredProtocol = state.selectedProtocol,
        )
        repository.stopDiscovery()
        viewModelScope.launch {
            repository.saveAndSelectDevice(device, connectNow = true)
            onDone()
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.stopDiscovery()
    }

    companion object {
        fun isValidIpv4(ip: String): Boolean {
            val parts = ip.split('.')
            if (parts.size != 4) return false
            return parts.all { part ->
                part.isNotEmpty() &&
                    part.length <= 3 &&
                    part.all { it.isDigit() } &&
                    part.toIntOrNull() in 0..255
            }
        }
    }
}
