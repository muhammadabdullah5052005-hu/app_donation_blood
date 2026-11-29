package com.example.app_donation_blood.data.repository

import com.example.app_donation_blood.data.model.BloodBank
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class BloodBankRepository(
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) {

    private val bloodBanksRef = database.reference.child("blood_banks")

    fun getAllBloodBanks(): Flow<List<BloodBank>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<BloodBank>()
                for (child in snapshot.children) {
                    val bank = child.getValue(BloodBank::class.java)
                    if (bank != null) {
                        list.add(bank)
                    }
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        bloodBanksRef.addValueEventListener(listener)
        awaitClose { bloodBanksRef.removeEventListener(listener) }
    }

    suspend fun seedDefaultBloodBanksIfEmpty(): Result<Unit> {
        return try {
            val snapshot = bloodBanksRef.get().await()
            val existingCount = snapshot.childrenCount

            // If empty or older small seed, seed/update major hospitals across all Pakistani cities
            if (!snapshot.exists() || existingCount < 20) {
                val defaultBanks = listOf(
                    // --- LAHORE ---
                    BloodBank(
                        id = "bank_lahore_red_crescent",
                        name = "Pakistan Red Crescent Blood Center",
                        address = "2-Shahrah-e-Fatima Jinnah, Queens Road",
                        city = "Lahore",
                        phone = "+92 42 36304702",
                        latitude = 31.5546,
                        longitude = 74.3168,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"),
                        notes = "State-of-the-art regional blood screening and component preparation."
                    ),
                    BloodBank(
                        id = "bank_lahore_services",
                        name = "Services Hospital Blood Bank",
                        address = "Ghaus-ul-Azam Road, Shadman",
                        city = "Lahore",
                        phone = "+92 42 99205517",
                        latitude = 31.5429,
                        longitude = 74.3364,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "Tertiary care hospital blood transfusion and emergency units."
                    ),
                    BloodBank(
                        id = "bank_lahore_mayo",
                        name = "Mayo Hospital Blood Transfusion Center",
                        address = "Hospital Road, Anarkali",
                        city = "Lahore",
                        phone = "+92 42 99211100",
                        latitude = 31.5722,
                        longitude = 74.3150,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "Historic central emergency blood bank with 24/7 donation facility."
                    ),
                    BloodBank(
                        id = "bank_lahore_jinnah",
                        name = "Jinnah Hospital Blood Bank",
                        address = "Allama Shabbir Ahmad Usmani Rd, Faisal Town",
                        city = "Lahore",
                        phone = "+92 42 99231400",
                        latitude = 31.4843,
                        longitude = 74.2974,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "Major trauma and emergency transfusion center in southern Lahore."
                    ),
                    BloodBank(
                        id = "bank_lahore_shaukat_khanum",
                        name = "Shaukat Khanum Hospital Blood Bank",
                        address = "7A Block R-3, Johar Town",
                        city = "Lahore",
                        phone = "+92 42 35905000",
                        latitude = 31.4682,
                        longitude = 74.2882,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"),
                        notes = "Strict quality screening and cancer patient blood transfusion support."
                    ),
                    BloodBank(
                        id = "bank_lahore_fatimid",
                        name = "Fatimid Foundation Blood Bank",
                        address = "393-Shadman 1",
                        city = "Lahore",
                        phone = "+92 42 37424601",
                        latitude = 31.5398,
                        longitude = 74.3294,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "Dedicated to Thalassemia and Hemophilia patients with free safe blood."
                    ),

                    // --- KARACHI ---
                    BloodBank(
                        id = "bank_karachi_indus",
                        name = "Indus Hospital Blood Center",
                        address = "Korangi Crossing",
                        city = "Karachi",
                        phone = "+92 21 35112709",
                        latitude = 24.8322,
                        longitude = 67.1258,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "100% voluntary non-remunerated safe blood collection."
                    ),
                    BloodBank(
                        id = "bank_karachi_aku",
                        name = "Aga Khan University Hospital Blood Bank",
                        address = "Stadium Road, Bahadurabad",
                        city = "Karachi",
                        phone = "+92 21 34930051",
                        latitude = 24.8927,
                        longitude = 67.0754,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "International standard screening and comprehensive blood components."
                    ),
                    BloodBank(
                        id = "bank_karachi_civil",
                        name = "Civil Hospital Blood Transfusion Center",
                        address = "Mission Road, Saddar",
                        city = "Karachi",
                        phone = "+92 21 99215740",
                        latitude = 24.8587,
                        longitude = 67.0102,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "Major public sector tertiary blood bank for emergency & surgical care."
                    ),
                    BloodBank(
                        id = "bank_karachi_jpmc",
                        name = "Jinnah Postgraduate Medical Centre (JPMC)",
                        address = "Rafiqui Shaheed Road, Cantonment",
                        city = "Karachi",
                        phone = "+92 21 99201300",
                        latitude = 24.8523,
                        longitude = 67.0450,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "Largest federal trauma & emergency blood bank in Karachi."
                    ),

                    // --- ISLAMABAD ---
                    BloodBank(
                        id = "bank_islamabad_pims",
                        name = "PIMS Hospital Regional Blood Bank",
                        address = "G-8/3, Sector G-8",
                        city = "Islamabad",
                        phone = "+92 51 9260450",
                        latitude = 33.7032,
                        longitude = 73.0531,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "Federal tertiary hospital blood transfusion division."
                    ),
                    BloodBank(
                        id = "bank_islamabad_shifa",
                        name = "Shifa International Hospital Blood Center",
                        address = "Pitras Bukhari Road, Sector H-8/4",
                        city = "Islamabad",
                        phone = "+92 51 8463000",
                        latitude = 33.6805,
                        longitude = 73.0673,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "Advanced apheresis and specialized platelet donor facilities."
                    ),
                    BloodBank(
                        id = "bank_islamabad_polyclinic",
                        name = "Federal Government Poly Clinic Hospital",
                        address = "Luqman Hakeem Road, Sector G-6/2",
                        city = "Islamabad",
                        phone = "+92 51 9214950",
                        latitude = 33.7208,
                        longitude = 73.0805,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+"),
                        notes = "Emergency services and government healthcare blood transfusion."
                    ),

                    // --- RAWALPINDI ---
                    BloodBank(
                        id = "bank_rawalpindi_holy_family",
                        name = "Holy Family Hospital Blood Center",
                        address = "Holy Family Road, Satellite Town",
                        city = "Rawalpindi",
                        phone = "+92 51 9290321",
                        latitude = 33.6335,
                        longitude = 73.0722,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "Teaching hospital blood bank with round-the-clock emergency support."
                    ),
                    BloodBank(
                        id = "bank_rawalpindi_benazir",
                        name = "Benazir Bhutto Hospital Blood Center",
                        address = "Murree Road, Rawalpindi",
                        city = "Rawalpindi",
                        phone = "+92 51 9290301",
                        latitude = 33.6067,
                        longitude = 73.0703,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-"),
                        notes = "Central trauma & accident emergency transfusion facilities."
                    ),
                    BloodBank(
                        id = "bank_rawalpindi_cmh",
                        name = "Combined Military Hospital (CMH) Blood Bank",
                        address = "The Mall, Rawalpindi Cantonment",
                        city = "Rawalpindi",
                        phone = "+92 51 5613000",
                        latitude = 33.5936,
                        longitude = 73.0528,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "Premier tertiary military medical center and specialized blood bank."
                    ),

                    // --- FAISALABAD ---
                    BloodBank(
                        id = "bank_faisalabad_allied",
                        name = "Allied Hospital Blood Transfusion Center",
                        address = "Jail Road, Faisalabad",
                        city = "Faisalabad",
                        phone = "+92 41 9210082",
                        latitude = 31.4394,
                        longitude = 73.0825,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "Divisional headquarters tertiary blood transfusion division."
                    ),
                    BloodBank(
                        id = "bank_faisalabad_dhq",
                        name = "DHQ Hospital Blood Bank",
                        address = "Mall Road, Faisalabad",
                        city = "Faisalabad",
                        phone = "+92 41 9200150",
                        latitude = 31.4177,
                        longitude = 73.0784,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "24/7 public blood donation center for central Faisalabad."
                    ),

                    // --- MULTAN ---
                    BloodBank(
                        id = "bank_multan_nishtar",
                        name = "Nishtar Hospital Blood Transfusion Center",
                        address = "Nishtar Road, Multan",
                        city = "Multan",
                        phone = "+92 61 9200231",
                        latitude = 30.1884,
                        longitude = 71.4429,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "South Punjab apex medical college blood bank."
                    ),

                    // --- PESHAWAR ---
                    BloodBank(
                        id = "bank_peshawar_lrh",
                        name = "Lady Reading Hospital (LRH) Blood Center",
                        address = "Soekarno Road, Peshawar",
                        city = "Peshawar",
                        phone = "+92 91 9211430",
                        latitude = 34.0118,
                        longitude = 71.5714,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "KPK primary trauma center and transfusion facility."
                    ),
                    BloodBank(
                        id = "bank_peshawar_hmc",
                        name = "Hayatabad Medical Complex (HMC) Blood Bank",
                        address = "Phase 4, Hayatabad, Peshawar",
                        city = "Peshawar",
                        phone = "+92 91 9217140",
                        latitude = 33.9922,
                        longitude = 71.4402,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "Modern clinical hematology and voluntary donation drive hub."
                    ),

                    // --- QUETTA ---
                    BloodBank(
                        id = "bank_quetta_civil",
                        name = "Sandeman Provincial Hospital (Civil) Blood Bank",
                        address = "Jinnah Road, Quetta",
                        city = "Quetta",
                        phone = "+92 81 9202018",
                        latitude = 30.1983,
                        longitude = 67.0125,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                        notes = "Balochistan apex tertiary care blood collection center."
                    ),
                    BloodBank(
                        id = "bank_quetta_bolan",
                        name = "Bolan Medical Complex Blood Center",
                        address = "Brewery Road, Quetta",
                        city = "Quetta",
                        phone = "+92 81 9213020",
                        latitude = 30.1706,
                        longitude = 66.9748,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "Equipped blood bank providing specialized cross-matching."
                    ),

                    // --- GUJRANWALA & SIALKOT ---
                    BloodBank(
                        id = "bank_gujranwala_dhq",
                        name = "DHQ Teaching Hospital Blood Bank",
                        address = "Commissioner Road, Gujranwala",
                        city = "Gujranwala",
                        phone = "+92 55 9200100",
                        latitude = 32.1617,
                        longitude = 74.1883,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "Central government blood center for Gujranwala division."
                    ),
                    BloodBank(
                        id = "bank_sialkot_allama_iqbal",
                        name = "Allama Iqbal Memorial Hospital Blood Bank",
                        address = "Commissionery Road, Sialkot",
                        city = "Sialkot",
                        phone = "+92 52 9250040",
                        latitude = 32.4945,
                        longitude = 74.5229,
                        operatingHours = "Open 24/7",
                        isVerified = true,
                        availableBloodGroups = listOf("A+", "B+", "O+", "AB+", "O-", "A-"),
                        notes = "District central hospital blood center serving Sialkot and Daska."
                    )
                )

                for (bank in defaultBanks) {
                    bloodBanksRef.child(bank.id).setValue(bank.toMap()).await()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addBloodBank(bloodBank: BloodBank): Result<String> {
        return try {
            val key = if (bloodBank.id.isNotBlank()) bloodBank.id else bloodBanksRef.push().key ?: System.currentTimeMillis().toString()
            val finalBank = bloodBank.copy(id = key)
            bloodBanksRef.child(key).setValue(finalBank.toMap()).await()
            Result.success(key)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateBloodBank(bloodBank: BloodBank): Result<Unit> {
        return try {
            bloodBanksRef.child(bloodBank.id).setValue(bloodBank.toMap()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteBloodBank(id: String): Result<Unit> {
        return try {
            bloodBanksRef.child(id).removeValue().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
