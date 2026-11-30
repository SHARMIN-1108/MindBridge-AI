package com.example.mindbridge.data.repository

import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.AddPersonRequest
import com.example.mindbridge.data.network.model.DeletePersonRequest
import com.example.mindbridge.data.network.model.EditPersonRequest
import com.example.mindbridge.ui.importantpeople.PersonItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository syncing Important People with PHP/MySQL family_members table.
 */
object ImportantPeopleRepository {

    private val _people = MutableStateFlow<List<PersonItem>>(emptyList())
    val people: StateFlow<List<PersonItem>> = _people.asStateFlow()

    fun resetState() {
        _people.value = emptyList()
    }

    suspend fun getPeople(patientId: Int? = null): List<PersonItem> = withContext(Dispatchers.IO) {
        val targetId = patientId ?: if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        try {
            val res = ApiClient.apiService.getImportantPeople(targetId)
            if (res.isSuccessful && res.body()?.success == true) {
                val list = res.body()?.people?.map { dto ->
                    PersonItem(
                        id = dto.id,
                        name = dto.name,
                        relationship = dto.relationship,
                        notes = dto.notes,
                        phoneNumber = dto.phoneNumber
                    )
                } ?: emptyList()
                _people.value = list
                return@withContext list
            }
        } catch (_: Throwable) {}
        _people.value
    }

    suspend fun addPerson(name: String, relationship: String, notes: String, phoneNumber: String? = null, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        val targetId = patientId ?: if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        try {
            val req = AddPersonRequest(name = name, relationship = relationship, notes = notes, phoneNumber = phoneNumber, patientId = targetId)
            val res = ApiClient.apiService.addImportantPerson(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getPeople(targetId)
                return@withContext true
            }
        } catch (_: Throwable) {}
        false
    }

    suspend fun editPerson(id: String, name: String, relationship: String, notes: String, phoneNumber: String? = null, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        val targetId = patientId ?: if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        try {
            val req = EditPersonRequest(id = id, name = name, relationship = relationship, notes = notes, phoneNumber = phoneNumber, patientId = targetId)
            val res = ApiClient.apiService.editImportantPerson(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getPeople(targetId)
                return@withContext true
            }
        } catch (_: Throwable) {}
        false
    }

    suspend fun deletePerson(id: String, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        val targetId = patientId ?: if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        val updated = _people.value.filter { it.id != id }
        _people.value = updated
        try {
            val req = DeletePersonRequest(id = id, patientId = targetId)
            val res = ApiClient.apiService.deleteImportantPerson(req)
            res.isSuccessful
        } catch (_: Throwable) {
            true
        }
    }
}

