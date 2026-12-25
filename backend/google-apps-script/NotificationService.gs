/**
 * CRUD operations for Notifications, Media metadata, Apps stats, and Settings.
 */
function saveNotificationRecord(data) {
  if (!data || !data.notification_id || !data.package_name) {
    return { ok: false, error: 'Missing required fields: notification_id, package_name' };
  }
  const sheet = getOrCreateSheet_(CONFIG.SHEETS.NOTIFICATIONS);
  const existingRow = findRowByColumnValue_(sheet, 1, data.notification_id);
  const rowValues = [
    data.notification_id,
    data.package_name,
    data.app_name || '',
    data.notification_title || '',
    data.notification_text || '',
    data.big_text || '',
    data.sub_text || '',
    data.summary_text || '',
    data.notification_category || 'General',
    data.received_at || new Date().toISOString(),
    data.received_date || '',
    data.received_time || '',
    Boolean(data.media_available),
    Number(data.media_count || 0),
    'SYNCED',
    data.delete_at || '',
    data.device_id || '',
    data.created_at || new Date().toISOString(),
  ];

  if (existingRow > 0) {
    sheet.getRange(existingRow, 1, 1, rowValues.length).setValues([rowValues]);
    logSyncEntry_(data.notification_id, 'UPDATE_TEXT', 'SUCCESS', '');
  } else {
    sheet.appendRow(rowValues);
    upsertAppSummary_(data.package_name, data.app_name || '', data.received_at || new Date().toISOString());
    logSyncEntry_(data.notification_id, 'SAVE_TEXT', 'SUCCESS', '');
  }
  return { ok: true, notification_id: data.notification_id };
}

function upsertAppSummary_(pkg, appName, receivedAt) {
  const sheet = getOrCreateSheet_(CONFIG.SHEETS.APPS);
  const row = findRowByColumnValue_(sheet, 1, pkg);
  if (row > 0) {
    const existing = sheet.getRange(row, 1, 1, 6).getValues()[0];
    const nextCount = Number(existing[3] || 0) + 1;
    sheet.getRange(row, 2, 1, 5).setValues([[appName || existing[1], true, nextCount, existing[4] || receivedAt, receivedAt]]);
  } else {
    sheet.appendRow([pkg, appName, true, 1, receivedAt, receivedAt]);
  }
}

function saveMediaMetadataRecord(data) {
  if (!data || !data.media_id || !data.notification_id) {
    return { ok: false, error: 'Missing required fields: media_id, notification_id' };
  }
  const sheet = getOrCreateSheet_(CONFIG.SHEETS.MEDIA);
  const rowValues = [
    data.media_id, data.notification_id, data.app_name || '',
    data.original_filename || '', data.mime_type || '', Number(data.file_size || 0),
    data.upload_timestamp || new Date().toISOString(), data.delete_timestamp || '',
    data.upload_status || 'LOCAL',
  ];
  const existing = findRowByColumnValue_(sheet, 1, data.media_id);
  if (existing > 0) {
    sheet.getRange(existing, 1, 1, rowValues.length).setValues([rowValues]);
  } else {
    sheet.appendRow(rowValues);
  }
  return { ok: true, media_id: data.media_id };
}

function saveSettingRecord(key, value) {
  if (!key) return { ok: false, error: 'Missing setting_key' };
  const sheet = getOrCreateSheet_(CONFIG.SHEETS.SETTINGS);
  const row = findRowByColumnValue_(sheet, 1, key);
  const now = new Date().toISOString();
  if (row > 0) {
    sheet.getRange(row, 2, 1, 2).setValues([[String(value), now]]);
  } else {
    sheet.appendRow([key, String(value), now]);
  }
  return { ok: true, status: 'UPDATED' };
}

function getNotificationsList(limit) {
  const sheet = getOrCreateSheet_(CONFIG.SHEETS.NOTIFICATIONS);
  const lastRow = sheet.getLastRow();
  if (lastRow <= 1) return { ok: true, data: [] };
  const headers = CONFIG.HEADERS.Notifications;
  const maxRows = Math.min(lastRow - 1, Number(limit || 100));
  const startRow = Math.max(2, lastRow - maxRows + 1);
  const values = sheet.getRange(startRow, 1, maxRows, headers.length).getValues().reverse();
  const data = values.map(function (r) {
    const obj = {};
    headers.forEach(function (h, i) { obj[h] = r[i]; });
    return obj;
  });
  return { ok: true, data: data };
}

function getNotificationStatistics() {
  const sheet = getOrCreateSheet_(CONFIG.SHEETS.NOTIFICATIONS);
  const appsSheet = getOrCreateSheet_(CONFIG.SHEETS.APPS);
  const mediaSheet = getOrCreateSheet_(CONFIG.SHEETS.MEDIA);
  return {
    ok: true,
    data: {
      total_notifications: Math.max(0, sheet.getLastRow() - 1),
      total_apps: Math.max(0, appsSheet.getLastRow() - 1),
      total_media: Math.max(0, mediaSheet.getLastRow() - 1),
    },
  };
}
