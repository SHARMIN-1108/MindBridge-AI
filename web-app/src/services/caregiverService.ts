import { ApiResponse } from '../types/api';
import { apiGet, apiPostJson } from './apiClient';

export const caregiverService = {
  getOverview(patientId?: number | null) {
    return apiGet<ApiResponse>('/caregiver/get_overview.php', patientId ? { patient_id: patientId } : undefined);
  },

  getMedications(patientId?: number | null) {
    return apiGet<ApiResponse>(
      '/caregiver/get_medications.php',
      patientId ? { patient_id: patientId } : undefined,
    );
  },

  addMedication(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/caregiver/add_medication.php', payload);
  },

  deleteMedication(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/caregiver/delete_medication.php', payload);
  },

  recordDose(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/medications/record_dose.php', payload);
  },

  getAppointments(patientId?: number | null) {
    return apiGet<ApiResponse>(
      '/caregiver/get_appointments.php',
      patientId ? { patient_id: patientId } : undefined,
    );
  },

  requestLink(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/caregiver/request_link.php', payload);
  },

  getConnections() {
    return apiGet<ApiResponse>('/family/get_connections.php');
  },

  updateConnectionStatus(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/family/update_connection_status.php', payload);
  },

  getFamilyUpdates(patientId?: number | null) {
    return apiGet<ApiResponse>(
      '/familyupdates/get_updates.php',
      patientId ? { patient_id: patientId } : undefined,
    );
  },
};
