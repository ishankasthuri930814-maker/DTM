package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.VehicleInfoRecord
import org.json.JSONObject

@Entity(tableName = "vehicle_history")
data class VehicleHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val registrationNumber: String,
    val chassisNumber: String,
    val engineNumber: String,
    val vehicleClass: String,
    val make: String,
    val model: String,
    val yearOfManufacture: String,
    val fuelType: String,
    val ownershipStatus: String,
    val conditionsAndNotes: String,
    val reportDate: String,
    val extraFieldsJson: String,
    val lookedUpAtMillis: Long
) {
    fun toDomain(): VehicleInfoRecord {
        val extras = mutableMapOf<String, String>()
        if (extraFieldsJson.isNotBlank()) {
            runCatching {
                val obj = JSONObject(extraFieldsJson)
                obj.keys().forEach { key ->
                    extras[key] = obj.optString(key, "")
                }
            }
        }
        return VehicleInfoRecord(
            id = id,
            registrationNumber = registrationNumber,
            chassisNumber = chassisNumber,
            engineNumber = engineNumber,
            vehicleClass = vehicleClass,
            make = make,
            model = model,
            yearOfManufacture = yearOfManufacture,
            fuelType = fuelType,
            ownershipStatus = ownershipStatus,
            conditionsAndNotes = conditionsAndNotes,
            reportDate = reportDate,
            extraFields = extras,
            lookedUpAtMillis = lookedUpAtMillis
        )
    }

    companion object {
        fun fromDomain(record: VehicleInfoRecord): VehicleHistoryEntity {
            val json = JSONObject().apply {
                record.extraFields.forEach { (k, v) -> put(k, v) }
            }.toString()
            return VehicleHistoryEntity(
                id = record.id,
                registrationNumber = record.registrationNumber,
                chassisNumber = record.chassisNumber,
                engineNumber = record.engineNumber,
                vehicleClass = record.vehicleClass,
                make = record.make,
                model = record.model,
                yearOfManufacture = record.yearOfManufacture,
                fuelType = record.fuelType,
                ownershipStatus = record.ownershipStatus,
                conditionsAndNotes = record.conditionsAndNotes,
                reportDate = record.reportDate,
                extraFieldsJson = json,
                lookedUpAtMillis = record.lookedUpAtMillis
            )
        }
    }
}
