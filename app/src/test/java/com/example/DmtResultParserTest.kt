package com.example

import com.example.model.VehicleInfoRecord
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DmtResultParserTest {

    @Test
    fun `detects mortgage or absolute ownership status`() {
        val mortgaged = VehicleInfoRecord(
            registrationNumber = "WP CAB-1234",
            chassisNumber = "NZE141-6012345",
            ownershipStatus = "Absolute Ownership Registered (Commercial Bank)"
        )
        val clear = VehicleInfoRecord(
            registrationNumber = "WP ABC-9999",
            chassisNumber = "KSP130-123456",
            ownershipStatus = "No Mortgage / Clear"
        )

        assertTrue(mortgaged.hasMortgageOrAbsoluteOwner)
        assertFalse(clear.hasMortgageOrAbsoluteOwner)
    }

    @Test
    fun `formats share text with all limited vehicle fields`() {
        val record = VehicleInfoRecord(
            registrationNumber = "WP CAB-1234",
            chassisNumber = "NZE141-6012345",
            engineNumber = "1NZ-FE123456",
            vehicleClass = "MOTOR CAR",
            make = "TOYOTA",
            model = "COROLLA AXIO",
            yearOfManufacture = "2016",
            fuelType = "PETROL",
            ownershipStatus = "No Mortgage",
            conditionsAndNotes = "NIL",
            reportDate = "2026-11-28",
            extraFields = mapOf("Provincial Council" to "Western")
        )

        val summary = record.formatShareText()
        assertTrue(summary.contains("WP CAB-1234"))
        assertTrue(summary.contains("TOYOTA COROLLA AXIO"))
        assertTrue(summary.contains("1NZ-FE123456"))
        assertTrue(summary.contains("NZE141-6012345"))
        assertTrue(summary.contains("Provincial Council: Western"))
    }
}
