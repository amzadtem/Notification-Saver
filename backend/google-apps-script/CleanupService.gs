/**
 * Daily time-driven cleanup removing expired Notification Saver rows from Google Sheets.
 */
function deleteExpiredRecords() {
  const nowMs = Date.now();
  const notifSheet = getOrCreateSheet_(CONFIG.SHEETS.NOTIFICATIONS);
  const mediaSheet = getOrCreateSheet_(CONFIG.SHEETS.MEDIA);
  const cleanupSheet = getOrCreateSheet_(CONFIG.SHEETS.CLEANUP_LOGS);

  let deletedNotifs = 0;
  let deletedMedia = 0;
  const errors = [];

  // 1. Delete expired metadata rows from Media sheet
  const mediaLastRow = mediaSheet.getLastRow();
  if (mediaLastRow > 1) {
    const mediaRows = mediaSheet.getRange(2, 1, mediaLastRow - 1, 9).getValues();
    for (let i = mediaRows.length - 1; i >= 0; i--) {
      const deleteTs = mediaRows[i][7];
      const expiryMs = deleteTs ? new Date(deleteTs).getTime() : 0;
      if (expiryMs > 0 && expiryMs <= nowMs) {
        mediaSheet.deleteRow(i + 2);
        deletedMedia++;
      }
    }
  }

  // 2. Delete expired rows from Notifications sheet
  const notifLastRow = notifSheet.getLastRow();
  if (notifLastRow > 1) {
    const notifRows = notifSheet.getRange(2, 1, notifLastRow - 1, 18).getValues();
    for (let i = notifRows.length - 1; i >= 0; i--) {
      const deleteAt = notifRows[i][15];
      const expiryMs = deleteAt ? new Date(deleteAt).getTime() : 0;
      if (expiryMs > 0 && expiryMs <= nowMs) {
        notifSheet.deleteRow(i + 2);
        deletedNotifs++;
      }
    }
  }

  const status = errors.length === 0 ? 'SUCCESS' : 'PARTIAL_FAILURE';
  cleanupSheet.appendRow([
    'cln_' + Utilities.getUuid().slice(0, 12),
    deletedNotifs,
    deletedMedia,
    status,
    new Date().toISOString(),
    errors.join('; '),
  ]);

  return {
    ok: true,
    data: {
      deleted_notifications: deletedNotifs,
      deleted_media: deletedMedia,
      status: status,
      errors: errors,
    },
  };
}

/**
 * Helper to install the daily automatic cleanup trigger (run once from Apps Script editor).
 */
function setupDailyCleanupTrigger() {
  ScriptApp.getProjectTriggers().forEach(function (t) {
    if (t.getHandlerFunction() === 'deleteExpiredRecords') {
      ScriptApp.deleteTrigger(t);
    }
  });
  ScriptApp.newTrigger('deleteExpiredRecords')
    .timeBased()
    .everyDays(1)
    .atHour(3)
    .create();
}
