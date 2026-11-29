package com.example.web

import com.example.model.PortalFormState
import com.example.model.VehicleInfoRecord
import org.json.JSONObject

sealed interface DmtInspectionOutcome {
    data class ResultsFound(val record: VehicleInfoRecord) : DmtInspectionOutcome
    data class FormReady(val formState: PortalFormState.Ready) : DmtInspectionOutcome
    data class LoginRequired(val loginUrl: String) : DmtInspectionOutcome
    data class ErrorMessage(val message: String) : DmtInspectionOutcome
    data object Unknown : DmtInspectionOutcome
}

object DmtResultParser {

    fun parseInspectionJson(
        rawJson: String,
        fallbackRegNo: String = "",
        fallbackChassisNo: String = ""
    ): DmtInspectionOutcome {
        val cleaned = unquoteJsResult(rawJson)
        val json = runCatching { JSONObject(cleaned) }.getOrNull() ?: return DmtInspectionOutcome.Unknown

        return when (json.optString("status")) {
            "login_required" -> {
                DmtInspectionOutcome.LoginRequired(
                    json.optString("url", WebViewCookieConfig.DMT_LIMITED_INFO_URL)
                )
            }

            "results" -> {
                val fieldsObj = json.optJSONObject("fields") ?: JSONObject()
                val record = mapFieldsToRecord(fieldsObj, fallbackRegNo, fallbackChassisNo)
                DmtInspectionOutcome.ResultsFound(record)
            }

            "form_ready" -> {
                val errorMessage = json.optString("errorMessage").trim()
                val provincesList = mutableListOf<String>()
                val provArr = json.optJSONArray("provinces")
                if (provArr != null) {
                    for (i in 0 until provArr.length()) {
                        val item = provArr.optString(i).trim()
                        if (item.isNotBlank()) provincesList.add(item)
                    }
                }
                val captchaData = json.optString("captchaBase64").trim().takeIf { it.startsWith("data:image") }
                DmtInspectionOutcome.FormReady(
                    PortalFormState.Ready(
                        hasImageCaptcha = json.optBoolean("hasImageCaptcha", false),
                        captchaBase64 = captchaData,
                        hasRecaptcha = json.optBoolean("hasRecaptcha", false),
                        hasProvinceField = provincesList.isNotEmpty(),
                        provinceOptions = provincesList,
                        statusMessage = errorMessage
                    )
                )
            }

            "error" -> {
                DmtInspectionOutcome.ErrorMessage(
                    json.optString("errorMessage", "Unable to read DMT portal page.")
                )
            }

            else -> {
                val err = json.optString("errorMessage").trim()
                if (err.isNotBlank()) DmtInspectionOutcome.ErrorMessage(err) else DmtInspectionOutcome.Unknown
            }
        }
    }

    private fun mapFieldsToRecord(
        fieldsObj: JSONObject,
        fallbackRegNo: String,
        fallbackChassisNo: String
    ): VehicleInfoRecord {
        var regNo = fallbackRegNo
        var chassisNo = fallbackChassisNo
        var engineNo = ""
        var vehicleClass = ""
        var make = ""
        var model = ""
        var year = ""
        var fuelType = ""
        var ownership = ""
        var conditions = ""
        var reportDate = ""
        val extras = linkedMapOf<String, String>()

        val keys = fieldsObj.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val value = fieldsObj.optString(rawKey, "").trim()
            if (value.isBlank()) continue
            val k = rawKey.lowercase()

            when {
                k.contains("registration") || k.contains("vehicle no") || k.contains("plate") -> regNo = value
                k.contains("chassis") || k.contains("vin") -> chassisNo = value
                k.contains("engine no") || k.contains("engine number") -> engineNo = value
                k.contains("class") -> vehicleClass = value
                k == "make" || k.contains("vehicle make") -> make = value
                k == "model" || k.contains("vehicle model") -> model = value
                k.contains("year") || k.contains("manufacture") -> year = value
                k.contains("fuel") -> fuelType = value
                k.contains("absolute") || k.contains("mortgage") || k.contains("ownership") -> ownership = value
                k.contains("condition") || k.contains("note") || k.contains("remark") -> conditions = value
                k.contains("date") || k.contains("report") -> reportDate = value
                else -> extras[rawKey] = value
            }
        }

        return VehicleInfoRecord(
            registrationNumber = regNo.ifBlank { "UNKNOWN" },
            chassisNumber = chassisNo,
            engineNumber = engineNo,
            vehicleClass = vehicleClass,
            make = make,
            model = model,
            yearOfManufacture = year,
            fuelType = fuelType,
            ownershipStatus = ownership,
            conditionsAndNotes = conditions,
            reportDate = reportDate,
            extraFields = extras
        )
    }

    fun unquoteJsResult(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return ""
        val trimmed = raw.trim()
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return runCatching {
                JSONObject("{\"v\":$trimmed}").getString("v")
            }.getOrDefault(trimmed.removeSurrounding("\""))
        }
        return trimmed
    }
}
