package com.dailyrunner.drivertracker.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UserPreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("driver_tracker_prefs", Context.MODE_PRIVATE)

    private val _ratePerKm = MutableStateFlow(getRatePerKmSync())
    val ratePerKm: StateFlow<Double> = _ratePerKm.asStateFlow()

    private val _driverName = MutableStateFlow(prefs.getString(KEY_DRIVER_NAME, "Kamal Perera") ?: "Kamal Perera")
    val driverName: StateFlow<String> = _driverName.asStateFlow()

    private val _vehicleNumber = MutableStateFlow(prefs.getString(KEY_VEHICLE_NUMBER, "WP ABC-1234") ?: "WP ABC-1234")
    val vehicleNumber: StateFlow<String> = _vehicleNumber.asStateFlow()

    private val _phoneNumber = MutableStateFlow(prefs.getString(KEY_PHONE_NUMBER, "077 1234567") ?: "077 1234567")
    val phoneNumber: StateFlow<String> = _phoneNumber.asStateFlow()

    private val _employeeType = MutableStateFlow(prefs.getString(KEY_EMPLOYEE_TYPE, "Distributor") ?: "Distributor")
    val employeeType: StateFlow<String> = _employeeType.asStateFlow()

    private val _profileImageUri = MutableStateFlow(prefs.getString(KEY_PROFILE_IMAGE_URI, null))
    val profileImageUri: StateFlow<String?> = _profileImageUri.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM)
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _fontSize = MutableStateFlow(prefs.getString(KEY_FONT_SIZE, FONT_SIZE_MEDIUM) ?: FONT_SIZE_MEDIUM)
    val fontSize: StateFlow<String> = _fontSize.asStateFlow()

    fun getRatePerKmSync(): Double {
        return prefs.getFloat(KEY_RATE_PER_KM, DEFAULT_RATE).toDouble()
    }

    fun setRatePerKm(rate: Double) {
        prefs.edit().putFloat(KEY_RATE_PER_KM, rate.toFloat()).apply()
        _ratePerKm.value = rate
    }

    fun updateDriverProfile(name: String, vehicle: String, phone: String, empType: String) {
        prefs.edit()
            .putString(KEY_DRIVER_NAME, name)
            .putString(KEY_VEHICLE_NUMBER, vehicle)
            .putString(KEY_PHONE_NUMBER, phone)
            .putString(KEY_EMPLOYEE_TYPE, empType)
            .apply()
        _driverName.value = name
        _vehicleNumber.value = vehicle
        _phoneNumber.value = phone
        _employeeType.value = empType
    }

    fun updateVehicleNumber(vehicle: String) {
        prefs.edit().putString(KEY_VEHICLE_NUMBER, vehicle).apply()
        _vehicleNumber.value = vehicle
    }

    fun updateProfileImageUri(uriString: String?) {
        prefs.edit().putString(KEY_PROFILE_IMAGE_URI, uriString).apply()
        _profileImageUri.value = uriString
    }

    fun setThemeMode(mode: String) {
        prefs.edit().putString(KEY_THEME_MODE, mode).apply()
        _themeMode.value = mode
    }

    fun setFontSize(size: String) {
        prefs.edit().putString(KEY_FONT_SIZE, size).apply()
        _fontSize.value = size
    }

    fun hasSeededDummyData(): Boolean {
        return prefs.getBoolean(KEY_DUMMY_DATA_SEEDED, false)
    }

    fun setDummyDataSeeded(seeded: Boolean) {
        prefs.edit().putBoolean(KEY_DUMMY_DATA_SEEDED, seeded).apply()
    }

    companion object {
        private const val KEY_RATE_PER_KM = "rate_per_km"
        private const val KEY_DRIVER_NAME = "driver_name"
        private const val KEY_VEHICLE_NUMBER = "vehicle_number"
        private const val KEY_PHONE_NUMBER = "phone_number"
        private const val KEY_EMPLOYEE_TYPE = "employee_type"
        private const val KEY_PROFILE_IMAGE_URI = "profile_image_uri"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_FONT_SIZE = "font_size"
        private const val KEY_DUMMY_DATA_SEEDED = "dummy_data_seeded"

        const val THEME_SYSTEM = "SYSTEM"
        const val THEME_LIGHT = "LIGHT"
        const val THEME_DARK = "DARK"

        const val FONT_SIZE_SMALL = "SMALL"
        const val FONT_SIZE_MEDIUM = "MEDIUM"
        const val FONT_SIZE_LARGE = "LARGE"

        const val DEFAULT_RATE = 104.0f
    }
}
