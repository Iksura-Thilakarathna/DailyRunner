package com.dailyrunner.drivertracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dailyrunner.drivertracker.data.repository.TripRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.InputStream
import java.io.OutputStream

data class SettingsUiState(
    val ratePerKmText: String = "104.0",
    val currentRatePerKm: Double = 104.0,
    val driverName: String = "Kamal Perera",
    val vehicleNumber: String = "WP ABC-1234",
    val phoneNumber: String = "077 1234567",
    val employeeType: String = "Distributor",
    val profileImageUri: String? = null,
    val themeMode: String = "SYSTEM",
    val fontSize: String = "MEDIUM",
    val showEditProfileDialog: Boolean = false,
    val showVehicleDialog: Boolean = false,
    val showAppearanceDialog: Boolean = false,
    val showSecurityDialog: Boolean = false,
    val hasPinSet: Boolean = false,
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val totalLifetimeKm: Double = 0.0,
    val totalLifetimeEarnings: Double = 0.0,
    val totalDaysWorked: Int = 0,
    val isExporting: Boolean = false,
    val isImporting: Boolean = false
)

class SettingsViewModel(
    private val repository: TripRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _messageEvent = MutableSharedFlow<String>()
    val messageEvent: SharedFlow<String> = _messageEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ratePerKmFlow.collectLatest { rate ->
                _uiState.value = _uiState.value.copy(
                    currentRatePerKm = rate,
                    ratePerKmText = if (rate % 1.0 == 0.0) rate.toLong().toString() else rate.toString()
                )
            }
        }
        viewModelScope.launch {
            repository.driverNameFlow.collectLatest { name ->
                _uiState.value = _uiState.value.copy(driverName = name)
            }
        }
        viewModelScope.launch {
            repository.vehicleNumberFlow.collectLatest { vehicle ->
                _uiState.value = _uiState.value.copy(vehicleNumber = vehicle)
            }
        }
        viewModelScope.launch {
            repository.phoneNumberFlow.collectLatest { phone ->
                _uiState.value = _uiState.value.copy(phoneNumber = phone)
            }
        }
        viewModelScope.launch {
            repository.employeeTypeFlow.collectLatest { empType ->
                _uiState.value = _uiState.value.copy(employeeType = empType)
            }
        }
        viewModelScope.launch {
            repository.profileImageUriFlow.collectLatest { uri ->
                _uiState.value = _uiState.value.copy(profileImageUri = uri)
            }
        }
        viewModelScope.launch {
            repository.themeModeFlow.collectLatest { mode ->
                _uiState.value = _uiState.value.copy(themeMode = mode)
            }
        }
        viewModelScope.launch {
            repository.fontSizeFlow.collectLatest { size ->
                _uiState.value = _uiState.value.copy(fontSize = size)
            }
        }
        viewModelScope.launch {
            repository.hasPinSetFlow.collectLatest { hasPin ->
                _uiState.value = _uiState.value.copy(hasPinSet = hasPin)
            }
        }
        viewModelScope.launch {
            repository.appLockEnabledFlow.collectLatest { enabled ->
                _uiState.value = _uiState.value.copy(appLockEnabled = enabled)
            }
        }
        viewModelScope.launch {
            repository.biometricEnabledFlow.collectLatest { bioEnabled ->
                _uiState.value = _uiState.value.copy(biometricEnabled = bioEnabled)
            }
        }
        viewModelScope.launch(Dispatchers.Default) {
            repository.getAllTrips().collectLatest { trips ->
                val sumKm = trips.sumOf { it.totalKm }
                val sumEarnings = trips.sumOf { it.totalEarnings }
                val days = trips.count { !it.isNoWork }
                _uiState.value = _uiState.value.copy(
                    totalLifetimeKm = sumKm,
                    totalLifetimeEarnings = sumEarnings,
                    totalDaysWorked = days
                )
            }
        }
    }

    fun setThemeMode(mode: String) {
        repository.setThemeMode(mode)
    }

    fun setFontSize(size: String) {
        repository.setFontSize(size)
    }

    fun openAppearanceDialog() {
        _uiState.value = _uiState.value.copy(showAppearanceDialog = true)
    }

    fun closeAppearanceDialog() {
        _uiState.value = _uiState.value.copy(showAppearanceDialog = false)
    }

    fun openSecurityDialog() {
        _uiState.value = _uiState.value.copy(showSecurityDialog = true)
    }

    fun closeSecurityDialog() {
        _uiState.value = _uiState.value.copy(showSecurityDialog = false)
    }

    fun savePinSetup(pin: String, enableBiometric: Boolean) {
        repository.setPin(pin = pin, enableLock = true, enableBiometric = enableBiometric)
        _uiState.value = _uiState.value.copy(showSecurityDialog = false)
        viewModelScope.launch {
            val modeText = if (enableBiometric) "PIN & Fingerprint lock enabled" else "4-digit PIN lock enabled"
            _messageEvent.emit(modeText)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        repository.setAppLockEnabled(enabled)
        viewModelScope.launch {
            _messageEvent.emit(if (enabled) "App Lock enabled" else "App Lock paused")
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        repository.setBiometricEnabled(enabled)
        viewModelScope.launch {
            _messageEvent.emit(if (enabled) "Fingerprint unlock enabled" else "Fingerprint unlock disabled")
        }
    }

    fun verifyCurrentPin(pin: String): Boolean {
        return repository.verifyPin(pin)
    }

    fun removeAppLock() {
        repository.removePinAndDisableLock()
        _uiState.value = _uiState.value.copy(showSecurityDialog = false)
        viewModelScope.launch { _messageEvent.emit("PIN & App Lock removed") }
    }

    fun openEditProfileDialog() {
        _uiState.value = _uiState.value.copy(showEditProfileDialog = true)
    }

    fun closeEditProfileDialog() {
        _uiState.value = _uiState.value.copy(showEditProfileDialog = false)
    }

    fun openVehicleDialog() {
        _uiState.value = _uiState.value.copy(showVehicleDialog = true)
    }

    fun closeVehicleDialog() {
        _uiState.value = _uiState.value.copy(showVehicleDialog = false)
    }

    fun saveVehicleNumber(vehicle: String) {
        val trimmed = vehicle.trim()
        if (trimmed.isNotBlank()) {
            repository.updateVehicleNumber(trimmed)
            _uiState.value = _uiState.value.copy(showVehicleDialog = false)
            viewModelScope.launch { _messageEvent.emit("Vehicle number updated") }
        }
    }

    fun saveDriverProfile(name: String, vehicle: String, phone: String, empType: String) {
        repository.updateDriverProfile(name, vehicle, phone, empType)
        _uiState.value = _uiState.value.copy(showEditProfileDialog = false)
        viewModelScope.launch { _messageEvent.emit("Driver Profile updated successfully") }
    }

    fun updateProfileImageUri(uriString: String?) {
        repository.updateProfileImageUri(uriString)
        viewModelScope.launch { _messageEvent.emit("Profile image updated") }
    }

    fun onRateTextChanged(input: String) {
        _uiState.value = _uiState.value.copy(ratePerKmText = input)
    }

    fun saveRate() {
        val rate = _uiState.value.ratePerKmText.toDoubleOrNull()
        if (rate == null || rate <= 0) {
            viewModelScope.launch { _messageEvent.emit("Please enter a valid rate greater than 0") }
            return
        }
        repository.setRatePerKm(rate)
        viewModelScope.launch { _messageEvent.emit("Base Rate updated to Rs. $rate / KM") }
    }

    fun exportBackupJson(outputStream: OutputStream) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true)
            try {
                repository.exportBackupJson(outputStream)
                _messageEvent.emit("JSON Backup exported successfully!")
            } catch (e: Exception) {
                _messageEvent.emit("Backup failed: ${e.localizedMessage}")
            } finally {
                _uiState.value = _uiState.value.copy(isExporting = false)
            }
        }
    }

    fun exportBackupCsv(outputStream: OutputStream) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true)
            try {
                repository.exportBackupCsv(outputStream)
                _messageEvent.emit("CSV Trip Log exported successfully!")
            } catch (e: Exception) {
                _messageEvent.emit("CSV Export failed: ${e.localizedMessage}")
            } finally {
                _uiState.value = _uiState.value.copy(isExporting = false)
            }
        }
    }

    fun importBackupJson(inputStream: InputStream) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isImporting = true)
            try {
                val success = repository.importBackupJson(inputStream)
                if (success) {
                    _messageEvent.emit("Data restored successfully!")
                } else {
                    _messageEvent.emit("Failed to parse backup file")
                }
            } catch (e: Exception) {
                _messageEvent.emit("Restore failed: ${e.localizedMessage}")
            } finally {
                _uiState.value = _uiState.value.copy(isImporting = false)
            }
        }
    }

    fun loadSampleDummyData() {
        viewModelScope.launch {
            val count = repository.loadSampleDummyData()
            _messageEvent.emit("Loaded $count sample trips across recent weeks")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _messageEvent.emit("Cleared all trip logs and weekly cheques")
        }
    }

    class Factory(private val repository: TripRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository) as T
        }
    }
}
