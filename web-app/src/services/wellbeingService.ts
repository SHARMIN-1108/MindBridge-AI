import { ApiResponse } from '../types/api';
import { apiGet, apiPostJson } from './apiClient';

export const wellbeingService = {
  getDailyCheckIn(patientId?: number | null) {
    return apiGet<ApiResponse>('/dailycheckin/get_today.php', patientId ? { patient_id: patientId } : undefined);
  },

  saveDailyCheckIn(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/dailycheckin/save_checkin.php', payload);
  },

  getPlaces(patientId?: number | null) {
    return apiGet<ApiResponse>('/places/get_places.php', patientId ? { patient_id: patientId } : undefined);
  },

  addPlace(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/places/add_place.php', payload);
  },

  deletePlace(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/places/delete_place.php', payload);
  },

  getImportantPeople(patientId?: number | null) {
    return apiGet<ApiResponse>(
      '/importantpeople/get_people.php',
      patientId ? { patient_id: patientId } : undefined,
    );
  },

  addImportantPerson(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/importantpeople/add_person.php', payload);
  },

  editImportantPerson(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/importantpeople/edit_person.php', payload);
  },

  deleteImportantPerson(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/importantpeople/delete_person.php', payload);
  },

  getPreferences(patientId?: number | null) {
    return apiGet<ApiResponse>(
      '/preferences/get_preferences.php',
      patientId ? { patient_id: patientId } : undefined,
    );
  },

  savePreferences(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/preferences/save_preferences.php', payload);
  },

  getHelpfulInfo(patientId?: number | null) {
    return apiGet<ApiResponse>(
      '/helpfulinformation/get_info.php',
      patientId ? { patient_id: patientId } : undefined,
    );
  },

  saveHelpfulInfo(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/helpfulinformation/save_info.php', payload);
  },

  getProgress(patientId?: number | null) {
    return apiGet<ApiResponse>('/progress/get_progress.php', patientId ? { patient_id: patientId } : undefined);
  },

  saveGameScore(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/progress/save_game_score.php', payload);
  },

  getPrivacySettings() {
    return apiGet<ApiResponse>('/privacy/get_settings.php');
  },

  getSupportInfo(patientId?: number | null) {
    return apiGet<ApiResponse>('/support/get_support.php', patientId ? { patient_id: patientId } : undefined);
  },

  triggerEmergency(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/support/trigger_emergency.php', payload);
  },

  getNotifications() {
    return apiGet<ApiResponse>('/notifications/get_notifications.php');
  },

  getDueAlarms() {
    return apiGet<ApiResponse>('/notifications/get_due_alarms.php');
  },

  markNotificationRead(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/notifications/mark_read.php', payload);
  },

  deleteNotification(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/notifications/delete_notification.php', payload);
  },
};
