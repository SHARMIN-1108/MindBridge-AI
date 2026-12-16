import { ApiResponse } from '../types/api';
import { apiGet, apiPostJson } from './apiClient';

export const scheduleService = {
  getSchedule(params?: { patientId?: number | null; date?: string }) {
    return apiGet<ApiResponse>('/schedule/get_schedule.php', {
      ...(params?.patientId ? { patient_id: params.patientId } : {}),
      ...(params?.date ? { date: params.date } : {}),
    });
  },

  addScheduleItem(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/schedule/add_item.php', payload);
  },

  toggleScheduleItem(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/schedule/toggle_item.php', payload);
  },

  deleteScheduleItem(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/schedule/delete_item.php', payload);
  },

  getReminders(patientId?: number | null) {
    return apiGet<ApiResponse>(
      '/reminders/get_reminders.php',
      patientId ? { patient_id: patientId } : undefined,
    );
  },

  addReminder(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/reminders/add_reminder.php', payload);
  },

  toggleReminder(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/reminders/toggle_reminder.php', payload);
  },

  editReminder(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/reminders/edit_reminder.php', payload);
  },

  deleteReminder(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/reminders/delete_reminder.php', payload);
  },
};
