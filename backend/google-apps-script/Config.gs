/**
 * Notification Saver — Google Apps Script Backend Configuration
 * Store optional configuration in Script Properties (Project Settings -> Script Properties):
 *   - SPREADSHEET_ID  : Optional (defaults to SpreadsheetApp.getActiveSpreadsheet())
 */
const CONFIG = {
  SHEETS: {
    NOTIFICATIONS: 'Notifications',
    APPS: 'Apps',
    SETTINGS: 'Settings',
    SYNC_LOGS: 'SyncLogs',
    CLEANUP_LOGS: 'CleanupLogs',
    MEDIA: 'Media',
  },
  MANAGED_BY_KEY: 'managedBy',
  MANAGED_BY_VALUE: 'NotificationSaver',
  HEADERS: {
    Notifications: [
      'notification_id', 'package_name', 'app_name', 'notification_title',
      'notification_text', 'big_text', 'sub_text', 'summary_text',
      'notification_category', 'received_at', 'received_date', 'received_time',
      'media_available', 'media_count', 'sync_status', 'delete_at',
      'device_id', 'created_at',
    ],
    Apps: [
      'package_name', 'app_name', 'enabled_status',
      'total_notifications', 'first_received_at', 'last_received_at',
    ],
    Settings: ['setting_key', 'setting_value', 'updated_at'],
    SyncLogs: ['sync_id', 'notification_id', 'operation', 'status', 'error_message', 'timestamp'],
    CleanupLogs: [
      'cleanup_id', 'deleted_notification_count', 'deleted_media_count',
      'cleanup_status', 'cleanup_timestamp', 'error_message',
    ],
    Media: [
      'media_id', 'notification_id', 'app_name', 'original_filename',
      'mime_type', 'file_size',
      'upload_timestamp', 'delete_timestamp', 'upload_status',
    ],
  },
};

function getSpreadsheet_() {
  const props = PropertiesService.getScriptProperties();
  const id = props.getProperty('SPREADSHEET_ID');
  return id ? SpreadsheetApp.openById(id) : SpreadsheetApp.getActiveSpreadsheet();
}
