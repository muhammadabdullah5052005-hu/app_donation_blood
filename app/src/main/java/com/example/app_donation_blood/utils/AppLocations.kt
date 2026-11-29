package com.example.app_donation_blood.utils

import android.content.Context
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import androidx.core.widget.doAfterTextChanged
import com.example.app_donation_blood.R

/**
 * Real-world location catalog for Pakistani cities and prominent hospitals.
 * Powers the interactive dropdown spinners across the app with dynamic city-to-hospital linking.
 */
object AppLocations {

    val CITIES = listOf(
        "Lahore",
        "Karachi",
        "Islamabad",
        "Rawalpindi",
        "Faisalabad",
        "Multan",
        "Peshawar",
        "Quetta",
        "Gujranwala",
        "Sialkot",
        "Bahawalpur",
        "Sargodha",
        "Sukkur",
        "Hyderabad",
        "Abbottabad",
        "Sheikhupura",
        "Jhang",
        "Rahim Yar Khan",
        "Gujrat",
        "Kasur",
        "Sahiwal",
        "Okara",
        "Wah Cantonment",
        "Dera Ghazi Khan",
        "Mirpur",
        "Muzaffarabad",
        "Other"
    )

    val HOSPITALS_BY_CITY: Map<String, List<String>> = mapOf(
        "Lahore" to listOf(
            "Services Hospital, Lahore",
            "Mayo Hospital, Lahore",
            "Jinnah Hospital, Lahore",
            "Lahore General Hospital",
            "Shaikh Zayed Hospital, Lahore",
            "Children's Hospital, Lahore",
            "Sir Ganga Ram Hospital, Lahore",
            "Shaukat Khanum Memorial Hospital",
            "Punjab Institute of Cardiology (PIC)",
            "Doctors Hospital, Lahore",
            "Fatima Memorial Hospital, Lahore",
            "Combined Military Hospital (CMH), Lahore",
            "Ittefaq Hospital, Lahore",
            "National Hospital, DHA Lahore",
            "Other Hospital / Clinic"
        ),
        "Karachi" to listOf(
            "Aga Khan University Hospital, Karachi",
            "Civil Hospital, Karachi",
            "Jinnah Postgraduate Medical Centre (JPMC)",
            "Indus Hospital, Karachi",
            "Liaquat National Hospital, Karachi",
            "National Institute of Cardiovascular Diseases (NICVD)",
            "Ziauddin Hospital, Karachi",
            "Patel Hospital, Karachi",
            "Dow University Hospital, Karachi",
            "Combined Military Hospital (CMH), Malir",
            "Other Hospital / Clinic"
        ),
        "Islamabad" to listOf(
            "Pakistan Institute of Medical Sciences (PIMS)",
            "Shifa International Hospital, Islamabad",
            "Federal Government Poly Clinic Hospital",
            "Maroof International Hospital, Islamabad",
            "Kulsum International Hospital, Islamabad",
            "KRL Hospital, Islamabad",
            "Ali Medical Centre, Islamabad",
            "Other Hospital / Clinic"
        ),
        "Rawalpindi" to listOf(
            "Holy Family Hospital, Rawalpindi",
            "Benazir Bhutto Hospital, Rawalpindi",
            "Rawalpindi Institute of Cardiology (RIC)",
            "Combined Military Hospital (CMH), Rawalpindi",
            "District Headquarter Hospital (DHQ), Rawalpindi",
            "Military Hospital (MH), Rawalpindi",
            "Other Hospital / Clinic"
        ),
        "Faisalabad" to listOf(
            "Allied Hospital, Faisalabad",
            "DHQ Hospital, Faisalabad",
            "Faisalabad Institute of Cardiology (FIC)",
            "Children Hospital, Faisalabad",
            "Combined Military Hospital (CMH), Faisalabad",
            "Other Hospital / Clinic"
        ),
        "Multan" to listOf(
            "Nishtar Hospital, Multan",
            "Multan Institute of Cardiology (MIC)",
            "Fatima Jinnah Women Hospital, Multan",
            "Children's Hospital, Multan",
            "Combined Military Hospital (CMH), Multan",
            "Other Hospital / Clinic"
        ),
        "Peshawar" to listOf(
            "Lady Reading Hospital (LRH), Peshawar",
            "Hayatabad Medical Complex (HMC), Peshawar",
            "Khyber Teaching Hospital (KTH), Peshawar",
            "Northwest General Hospital, Peshawar",
            "Combined Military Hospital (CMH), Peshawar",
            "Other Hospital / Clinic"
        ),
        "Quetta" to listOf(
            "Sandeman Provincial Hospital (Civil Hospital), Quetta",
            "Bolan Medical Complex Hospital, Quetta",
            "Combined Military Hospital (CMH), Quetta",
            "Fatima Jinnah Chest Hospital, Quetta",
            "Other Hospital / Clinic"
        ),
        "Gujranwala" to listOf(
            "DHQ Teaching Hospital, Gujranwala",
            "Combined Military Hospital (CMH), Gujranwala",
            "Gondal Medical Complex, Gujranwala",
            "Other Hospital / Clinic"
        ),
        "Sialkot" to listOf(
            "Allama Iqbal Memorial Teaching Hospital, Sialkot",
            "Sardar Begum Teaching Hospital, Sialkot",
            "Combined Military Hospital (CMH), Sialkot",
            "Other Hospital / Clinic"
        )
    )

    val DEFAULT_HOSPITALS = listOf(
        "District Headquarter Hospital (DHQ)",
        "Tehsil Headquarter Hospital (THQ)",
        "Combined Military Hospital (CMH)",
        "Red Crescent Blood Center",
        "Al-Khidmat Hospital & Blood Bank",
        "Fatimid Foundation Blood Bank",
        "Sundas Foundation Blood Center",
        "Civil Hospital",
        "Other Hospital / Clinic"
    )

    fun getHospitalsForCity(city: String): List<String> {
        val trimmed = city.trim()
        val matchedKey = HOSPITALS_BY_CITY.keys.find { it.equals(trimmed, ignoreCase = true) }
        return if (matchedKey != null) {
            HOSPITALS_BY_CITY[matchedKey] ?: DEFAULT_HOSPITALS
        } else {
            DEFAULT_HOSPITALS
        }
    }

    /**
     * Resolves realistic geographic coordinates (Latitude, Longitude) for Pakistani cities.
     * Used for distance calculation and map camera centering.
     */
    fun getCoordinatesForCity(city: String): Pair<Double, Double> {
        return when (city.trim().lowercase()) {
            "lahore" -> Pair(31.5204, 74.3587)
            "karachi" -> Pair(24.8607, 67.0011)
            "islamabad" -> Pair(33.6844, 73.0479)
            "rawalpindi" -> Pair(33.5651, 73.0169)
            "faisalabad" -> Pair(31.4504, 73.1350)
            "multan" -> Pair(30.1575, 71.5249)
            "peshawar" -> Pair(34.0151, 71.5249)
            "quetta" -> Pair(30.1798, 66.9750)
            "gujranwala" -> Pair(32.1877, 74.1945)
            "sialkot" -> Pair(32.4945, 74.5229)
            "bahawalpur" -> Pair(29.3544, 71.6911)
            "sargodha" -> Pair(32.0836, 72.6711)
            "sukkur" -> Pair(27.7136, 68.8486)
            "hyderabad" -> Pair(25.3960, 68.3578)
            "abbottabad" -> Pair(34.1688, 73.2215)
            "sheikhupura" -> Pair(31.7167, 73.9850)
            "jhang" -> Pair(31.2681, 72.3181)
            "rahim yar khan" -> Pair(28.4212, 70.2989)
            "gujrat" -> Pair(32.5742, 74.0754)
            "kasur" -> Pair(31.1179, 74.4460)
            "sahiwal" -> Pair(30.6682, 73.1114)
            "okara" -> Pair(30.8081, 73.4458)
            "wah cantonment" -> Pair(33.7715, 72.7511)
            "dera ghazi khan" -> Pair(30.0561, 70.6348)
            "mirpur" -> Pair(33.1484, 73.7519)
            "muzaffarabad" -> Pair(34.3597, 73.4714)
            else -> Pair(31.5204, 74.3587) // Default central coordinates
        }
    }

    /**
     * Binds AutoCompleteTextViews to act as interactive spinners with dropdown menus.
     * When a city is picked, the hospital spinner dynamically updates its options to that city's medical centers.
     */
    fun setupCityAndHospitalSpinners(
        context: Context,
        actvCity: AutoCompleteTextView,
        actvHospital: AutoCompleteTextView? = null,
        isAdmin: Boolean = false
    ) {
        val itemLayout = if (isAdmin) R.layout.item_dropdown_spinner_admin else R.layout.item_dropdown_spinner

        // 1. Setup City Spinner
        val cityAdapter = ArrayAdapter(context, itemLayout, CITIES)
        actvCity.setAdapter(cityAdapter)
        actvCity.threshold = 0

        actvCity.setOnClickListener {
            actvCity.showDropDown()
        }
        actvCity.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) actvCity.showDropDown()
        }

        // 2. Setup Hospital Spinner if present
        if (actvHospital != null) {
            val initialHospitals = getHospitalsForCity(actvCity.text.toString())
            var hospitalAdapter = ArrayAdapter(context, itemLayout, initialHospitals)
            actvHospital.setAdapter(hospitalAdapter)
            actvHospital.threshold = 0

            actvHospital.setOnClickListener {
                actvHospital.showDropDown()
            }
            actvHospital.setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) actvHospital.showDropDown()
            }

            // When city selection changes, dynamically reload hospitals for that city
            actvCity.setOnItemClickListener { _, _, position, _ ->
                val selectedCity = cityAdapter.getItem(position) ?: ""
                val updatedHospitals = getHospitalsForCity(selectedCity)
                hospitalAdapter = ArrayAdapter(context, itemLayout, updatedHospitals)
                actvHospital.setAdapter(hospitalAdapter)
            }

            actvCity.doAfterTextChanged { text ->
                val typedCity = text?.toString().orEmpty()
                if (typedCity.isNotBlank()) {
                    val updatedHospitals = getHospitalsForCity(typedCity)
                    hospitalAdapter = ArrayAdapter(context, itemLayout, updatedHospitals)
                    actvHospital.setAdapter(hospitalAdapter)
                }
            }
        }
    }

    fun setupCitySpinner(
        context: Context,
        actvCity: AutoCompleteTextView,
        isAdmin: Boolean = false
    ) {
        val itemLayout = if (isAdmin) R.layout.item_dropdown_spinner_admin else R.layout.item_dropdown_spinner
        val cityAdapter = ArrayAdapter(context, itemLayout, CITIES)
        actvCity.setAdapter(cityAdapter)
        actvCity.threshold = 0

        actvCity.setOnClickListener {
            actvCity.showDropDown()
        }
        actvCity.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) actvCity.showDropDown()
        }
    }

    fun setupHospitalSpinner(
        context: Context,
        actvHospital: AutoCompleteTextView,
        city: String = "",
        isAdmin: Boolean = false
    ) {
        val itemLayout = if (isAdmin) R.layout.item_dropdown_spinner_admin else R.layout.item_dropdown_spinner
        val hospitalList = getHospitalsForCity(city)
        val hospitalAdapter = ArrayAdapter(context, itemLayout, hospitalList)
        actvHospital.setAdapter(hospitalAdapter)
        actvHospital.threshold = 0

        actvHospital.setOnClickListener {
            actvHospital.showDropDown()
        }
        actvHospital.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) actvHospital.showDropDown()
        }
    }
}

