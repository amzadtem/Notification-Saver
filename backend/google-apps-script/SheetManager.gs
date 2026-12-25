/**
 * Automatically creates and maintains all required Google Sheets tabs and headers.
 */
function initializeAllSheets() {
  const ss = getSpreadsheet_();
  Object.keys(CONFIG.HEADERS).forEach(function (sheetName) {
    let sheet = ss.getSheetByName(sheetName);
    if (!sheet) {
      sheet = ss.insertSheet(sheetName);
    }
    if (sheet.getLastRow() === 0) {
      const headers = CONFIG.HEADERS[sheetName];
      sheet.getRange(1, 1, 1, headers.length).setValues([headers]);
      sheet.getRange(1, 1, 1, headers.length).setFontWeight('bold');
      sheet.setFrozenRows(1);
    }
  });
  return { ok: true, message: 'All Notification Saver sheets initialized.' };
}

function getOrCreateSheet_(name) {
  const ss = getSpreadsheet_();
  let sheet = ss.getSheetByName(name);
  if (!sheet) {
    initializeAllSheets();
    sheet = ss.getSheetByName(name);
  }
  return sheet;
}

function findRowByColumnValue_(sheet, colIndexOneBased, value) {
  const lastRow = sheet.getLastRow();
  if (lastRow <= 1) return -1;
  const values = sheet.getRange(2, colIndexOneBased, lastRow - 1, 1).getValues();
  for (let i = 0; i < values.length; i++) {
    if (String(values[i][0]) === String(value)) return i + 2;
  }
  return -1;
}

function logSyncEntry_(notificationId, operation, status, errorMessage) {
  const sheet = getOrCreateSheet_(CONFIG.SHEETS.SYNC_LOGS);
  sheet.appendRow([
    'sync_' + Utilities.getUuid().slice(0, 12),
    notificationId || '',
    operation,
    status,
    errorMessage || '',
    new Date().toISOString(),
  ]);
}
