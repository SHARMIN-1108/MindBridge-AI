import{c as r,s as d,t}from"./index-CKS8faGr.js";/**
 * @license lucide-react v0.468.0 - ISC
 *
 * This source code is licensed under the ISC license.
 * See the LICENSE file in the root directory of this source tree.
 */const n=r("Circle",[["circle",{cx:"12",cy:"12",r:"10",key:"1mglay"}]]),c={getSchedule(e){return t("/schedule/get_schedule.php",{...e!=null&&e.patientId?{patient_id:e.patientId}:{},...e!=null&&e.date?{date:e.date}:{}})},addScheduleItem(e){return d("/schedule/add_item.php",e)},toggleScheduleItem(e){return d("/schedule/toggle_item.php",e)},deleteScheduleItem(e){return d("/schedule/delete_item.php",e)},getReminders(e){return t("/reminders/get_reminders.php",e?{patient_id:e}:void 0)},addReminder(e){return d("/reminders/add_reminder.php",e)},toggleReminder(e){return d("/reminders/toggle_reminder.php",e)},editReminder(e){return d("/reminders/edit_reminder.php",e)},deleteReminder(e){return d("/reminders/delete_reminder.php",e)}};export{n as C,c as s};
