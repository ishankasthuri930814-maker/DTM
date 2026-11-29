package com.example.model

enum class AppLanguage {
    EN,
    SI
}

enum class AppScreen {
    LoginGate,
    WebGoogleLogin,
    HomeLookup,
    VehicleDetails
}

data class VehicleInfoRecord(
    val id: Long = 0L,
    val registrationNumber: String,
    val chassisNumber: String,
    val engineNumber: String = "",
    val vehicleClass: String = "",
    val make: String = "",
    val model: String = "",
    val yearOfManufacture: String = "",
    val fuelType: String = "",
    val ownershipStatus: String = "",
    val conditionsAndNotes: String = "",
    val reportDate: String = "",
    val extraFields: Map<String, String> = emptyMap(),
    val lookedUpAtMillis: Long = System.currentTimeMillis()
) {
    val hasMortgageOrAbsoluteOwner: Boolean
        get() {
            val lower = ownershipStatus.lowercase().trim()
            if (lower.isBlank() ||
                lower == "no" ||
                lower == "nil" ||
                lower == "none" ||
                lower.contains("no mortgage") ||
                lower.contains("no absolute") ||
                lower.contains("not applicable") ||
                lower.contains("clear")
            ) {
                return false
            }
            return lower.contains("mortgage") ||
                lower.contains("absolute") ||
                lower.contains("lease") ||
                lower.contains("finance") ||
                lower.contains("yes")
        }

    fun formatShareText(): String = buildString {
        appendLine("Sri Lanka DMT - Limited Vehicle Information")
        appendLine("==========================================")
        appendLine("Registration No: $registrationNumber")
        if (make.isNotBlank() || model.isNotBlank()) {
            appendLine("Make & Model: ${listOf(make, model).filter { it.isNotBlank() }.joinToString(" ")}")
        }
        if (yearOfManufacture.isNotBlank()) appendLine("Year of Manufacture: $yearOfManufacture")
        if (vehicleClass.isNotBlank()) appendLine("Vehicle Class: $vehicleClass")
        if (engineNumber.isNotBlank()) appendLine("Engine Number: $engineNumber")
        if (chassisNumber.isNotBlank()) appendLine("Chassis Number: $chassisNumber")
        if (fuelType.isNotBlank()) appendLine("Fuel Type: $fuelType")
        if (ownershipStatus.isNotBlank()) appendLine("Absolute Ownership / Mortgage: $ownershipStatus")
        if (conditionsAndNotes.isNotBlank()) appendLine("Conditions / Notes: $conditionsAndNotes")
        if (reportDate.isNotBlank()) appendLine("Report Date: $reportDate")
        extraFields.forEach { (k, v) ->
            if (v.isNotBlank()) appendLine("$k: $v")
        }
    }
}

sealed interface PortalFormState {
    data object Loading : PortalFormState
    data class Ready(
        val hasImageCaptcha: Boolean = false,
        val captchaBase64: String? = null,
        val hasRecaptcha: Boolean = false,
        val hasProvinceField: Boolean = false,
        val provinceOptions: List<String> = emptyList(),
        val statusMessage: String = ""
    ) : PortalFormState

    data class RequiresPortalLogin(
        val loginUrl: String
    ) : PortalFormState

    data class Error(
        val message: String
    ) : PortalFormState
}

sealed interface LookupResultState {
    data object Idle : LookupResultState
    data object Submitting : LookupResultState
    data class Error(val message: String) : LookupResultState
}

object AppStrings {
    fun appTitle(lang: AppLanguage) = if (lang == AppLanguage.SI) "ලංකා වාහන තොරතුරු" else "LankaAuto Info"
    fun subtitleDmt(lang: AppLanguage) = if (lang == AppLanguage.SI) "මෝටර් රථ ප්‍රවාහන දෙපාර්තමේන්තුව (DMT)" else "Dept. of Motor Traffic • Sri Lanka"
    fun loginHeadline(lang: AppLanguage) = if (lang == AppLanguage.SI) "ඔබගේ Google ගිණුමෙන් Web හරහා පිවිසෙන්න" else "Verify with Google on Web"
    fun loginDesc(lang: AppLanguage) = if (lang == AppLanguage.SI) {
        "වාහනවල Limited තොරතුරු ලබාගැනීමට පෙර ඔබගේ Google ගිණුම හරහා Web පිටුවට පිවිස තහවුරු කළ යුතුය. ඉන්පසු සියලු විස්තර App එක තුළම අලංකාරව දිස්වේ."
    } else {
        "Sign in with your Google Account via the web portal first. Once authenticated, you can look up and view all DMT Limited Vehicle Information directly inside this app."
    }
    fun signInGoogleWebBtn(lang: AppLanguage) = if (lang == AppLanguage.SI) "Google ගිණුමෙන් Web හරහා පිවිසෙන්න" else "Sign in with Google on Web"
    fun step1Title(lang: AppLanguage) = if (lang == AppLanguage.SI) "1. Google Web පිවිසීම" else "1. Google Web Sign-In"
    fun step1Desc(lang: AppLanguage) = if (lang == AppLanguage.SI) "ආරක්ෂිත Web සැසියක් හරහා Google ගිණුමට පිවිසෙන්න" else "Authenticate securely with your Google account in web view"
    fun step2Title(lang: AppLanguage) = if (lang == AppLanguage.SI) "2. DMT සෘජු සම්බන්ධතාවය" else "2. DMT eServices Bridge"
    fun step2Desc(lang: AppLanguage) = if (lang == AppLanguage.SI) "motortraffic.gov.lk වෙතින් සෘජුවම දත්ත ලබාගනී" else "Direct session with eservices.motortraffic.gov.lk"
    fun step3Title(lang: AppLanguage) = if (lang == AppLanguage.SI) "3. පැහැදිලි Native UI දසුන" else "3. Native Vehicle Report"
    fun step3Desc(lang: AppLanguage) = if (lang == AppLanguage.SI) "සියලු වාහන විස්තර අලංකාර කාඩ්පත් මගින් පෙන්වයි" else "All limited specs displayed cleanly inside the app"
    fun lookupTitle(lang: AppLanguage) = if (lang == AppLanguage.SI) "වාහන තොරතුරු පරීක්ෂාව" else "Vehicle Limited Lookup"
    fun regNumberLabel(lang: AppLanguage) = if (lang == AppLanguage.SI) "වාහන අංකය (Registration No.)" else "Vehicle Registration Number"
    fun chassisLabel(lang: AppLanguage) = if (lang == AppLanguage.SI) "චැසි අංකය (Chassis No.)" else "Chassis Number"
    fun captchaLabel(lang: AppLanguage) = if (lang == AppLanguage.SI) "ආරක්ෂක කේතය (Captcha)" else "Security Code (Captcha)"
    fun searchBtn(lang: AppLanguage) = if (lang == AppLanguage.SI) "වාහන විස්තර පෙන්වන්න" else "Fetch Limited Vehicle Info"
    fun openLivePortalBtn(lang: AppLanguage) = if (lang == AppLanguage.SI) "සජීවී DMT වෙබ් පෝරමය විවෘත කරන්න" else "Open Interactive DMT Form"
    fun recentLookups(lang: AppLanguage) = if (lang == AppLanguage.SI) "මෑතකදී පරීක්ෂා කළ වාහන" else "Recent Lookups"
    fun noRecentLookups(lang: AppLanguage) = if (lang == AppLanguage.SI) "තවමත් වාහන පරීක්ෂා කර නොමැත. ඉහත අංක ඇතුළත් කර ආරම්භ කරන්න." else "No vehicle lookups yet. Enter a registration and chassis number above to inspect."
    fun vehicleDetailsTitle(lang: AppLanguage) = if (lang == AppLanguage.SI) "වාහන Limited තොරතුරු" else "Limited Vehicle Report"
    fun engineNo(lang: AppLanguage) = if (lang == AppLanguage.SI) "එන්ජින් අංකය" else "Engine Number"
    fun chassisNo(lang: AppLanguage) = if (lang == AppLanguage.SI) "චැසි අංකය" else "Chassis Number"
    fun vehicleClass(lang: AppLanguage) = if (lang == AppLanguage.SI) "වාහන පන්තිය" else "Vehicle Class"
    fun make(lang: AppLanguage) = if (lang == AppLanguage.SI) "නිෂ්පාදකයා (Make)" else "Make"
    fun model(lang: AppLanguage) = if (lang == AppLanguage.SI) "මාදිලිය (Model)" else "Model"
    fun year(lang: AppLanguage) = if (lang == AppLanguage.SI) "නිෂ්පාදිත වර්ෂය" else "Year of Manufacture"
    fun fuelType(lang: AppLanguage) = if (lang == AppLanguage.SI) "ඉන්ධන වර්ගය" else "Fuel Type"
    fun ownership(lang: AppLanguage) = if (lang == AppLanguage.SI) "පරම අයිතිය / උකස් තත්ත්වය" else "Absolute Ownership / Mortgage"
    fun conditions(lang: AppLanguage) = if (lang == AppLanguage.SI) "කොන්දේසි සහ සටහන්" else "Conditions & Notes"
    fun reportDate(lang: AppLanguage) = if (lang == AppLanguage.SI) "වාර්තා දිනය" else "Report Date"
    fun additionalInfo(lang: AppLanguage) = if (lang == AppLanguage.SI) "අමතර DMT විස්තර" else "Additional DMT Fields"
    fun shareReport(lang: AppLanguage) = if (lang == AppLanguage.SI) "බෙදාගන්න" else "Share"
    fun copyAll(lang: AppLanguage) = if (lang == AppLanguage.SI) "පිටපත් කරන්න" else "Copy All"
    fun signOut(lang: AppLanguage) = if (lang == AppLanguage.SI) "ඉවත් වන්න" else "Sign Out"
}
