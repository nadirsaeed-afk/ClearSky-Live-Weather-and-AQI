package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PressureUnit
import com.example.data.model.TemperatureUnit
import com.example.data.model.UnitPreferences
import com.example.data.model.WindSpeedUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.unitDataStore: DataStore<Preferences> by preferencesDataStore(name = "atmosphere_units")

class UnitPreferencesStore(private val context: Context) {

    private object Keys {
        val TEMPERATURE = stringPreferencesKey("temperature_unit")
        val PRESSURE = stringPreferencesKey("pressure_unit")
        val WIND_SPEED = stringPreferencesKey("wind_speed_unit")
    }

    val preferencesFlow: Flow<UnitPreferences> = context.unitDataStore.data.map { prefs ->
        UnitPreferences(
            temperature = prefs[Keys.TEMPERATURE]?.let { name ->
                TemperatureUnit.entries.firstOrNull { it.name == name }
            } ?: TemperatureUnit.CELSIUS,
            pressure = prefs[Keys.PRESSURE]?.let { name ->
                PressureUnit.entries.firstOrNull { it.name == name }
            } ?: PressureUnit.HPA,
            windSpeed = prefs[Keys.WIND_SPEED]?.let { name ->
                WindSpeedUnit.entries.firstOrNull { it.name == name }
            } ?: WindSpeedUnit.KMH,
        )
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        context.unitDataStore.edit { it[Keys.TEMPERATURE] = unit.name }
    }

    suspend fun setPressureUnit(unit: PressureUnit) {
        context.unitDataStore.edit { it[Keys.PRESSURE] = unit.name }
    }

    suspend fun setWindSpeedUnit(unit: WindSpeedUnit) {
        context.unitDataStore.edit { it[Keys.WIND_SPEED] = unit.name }
    }
}
