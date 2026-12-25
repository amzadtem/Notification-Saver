/**
 * Notification Saver — Google Apps Script Web App Entry Point.
 * Deploy as Web App: Execute as "Me", Who has access "Anyone".
 */
function doPost(e) {
  try {
    const body = JSON.parse((e && e.postData && e.postData.contents) || '{}');
    const action = String(body.action || '');
    switch (action) {
      case 'healthCheck':
        return jsonResponse_({ ok: true, status: 'OK', timestamp: new Date().toISOString() });
      case 'initializeSheets':
        return jsonResponse_(initializeAllSheets());
      case 'saveNotification':
      case 'updateNotification':
        return jsonResponse_(saveNotificationRecord(body.data));
      case 'getNotifications':
        return jsonResponse_(getNotificationsList(body.limit));
      case 'getNotificationById': {
        const list = getNotificationsList(500).data;
        const found = list.filter(function (n) { return n.notification_id === body.notification_id; })[0] || null;
        return jsonResponse_({ ok: true, data: found });
      }
      case 'deleteNotification': {
        const sheet = getOrCreateSheet_(CONFIG.SHEETS.NOTIFICATIONS);
        const row = findRowByColumnValue_(sheet, 1, body.notification_id);
        if (row > 0) sheet.deleteRow(row);
        return jsonResponse_({ ok: true, deleted: row > 0 });
      }
      case 'saveMediaMetadata':
      case 'updateMediaLink':
        return jsonResponse_(saveMediaMetadataRecord(body.data));
      case 'getMediaRecords': {
        const sheet = getOrCreateSheet_(CONFIG.SHEETS.MEDIA);
        const rows = sheet.getLastRow() > 1 ? sheet.getRange(2, 1, sheet.getLastRow() - 1, 9).getValues() : [];
        return jsonResponse_({ ok: true, data: rows });
      }
      case 'saveSetting':
        return jsonResponse_(saveSettingRecord(body.setting_key, body.setting_value));
      case 'deleteExpiredRecords':
        return jsonResponse_(deleteExpiredRecords());
      case 'getStatistics':
      case 'getSyncStatus':
        return jsonResponse_(getNotificationStatistics());
      default:
        return jsonResponse_({ ok: false, error: 'Unknown action: ' + action });
    }
  } catch (err) {
    return jsonResponse_({ ok: false, error: err.message || String(err) });
  }
}

function jsonResponse_(payload) {
  return ContentService
    .createTextOutput(JSON.stringify(payload))
    .setMimeType(ContentService.MimeType.JSON);
}
