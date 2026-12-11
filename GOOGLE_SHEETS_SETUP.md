# Google Sheets Integration Guide (Zero-Cost / ₹0)

SmartExpense provides seamless backup and analysis integration with **Google Sheets** using standard Android Intent interoperability and structured RFC-4180 CSV datasets.

---

## 1. Overview & Zero-Cost Architecture

Many expense trackers charge monthly subscription fees for proprietary Google Sheets synchronization by routing user financial data through third-party servers.

SmartExpense operates on a 100% private, zero-cost (₹0) architecture:
1. **Direct On-Device Generation**: `GoogleSheetsBackupHelper.java` exports your entire financial ledger into a clean, formatted CSV document.
2. **Native Android Intent Integration**: The app creates a secure content URI using `FileProvider` and dispatches an Intent with `text/csv` and package hints for the official Google Sheets app.
3. **User Ownership**: Data moves directly from your local phone storage into your personal Google Drive / Sheets account. No external servers or API keys are required.

---

## 2. Export Schema

The generated spreadsheet file uses the naming pattern `SmartExpense_Sheets_Backup_YYYYMMDD_HHMMSS.csv` and contains the following standardized columns:

| Column Header | Data Type | Description |
|---------------|-----------|-------------|
| `Transaction ID` | Integer | Stable local database identifier |
| `Date` | String | Formatted date (`yyyy-MM-dd`) |
| `Time` | String | Formatted time (`HH:mm`) |
| `Type` | String | Transaction category: `EXPENSE` or `INCOME` |
| `Category` | String | Financial category (e.g., Food, Transport, Salary) |
| `Amount` | Number | Financial value formatted with 2 decimal places |
| `Currency` | String | Selected currency code (e.g., `INR`, `USD`) |
| `Payment Method` | String | Method used (UPI, Cash, Debit Card, Credit Card) |
| `Notes` | String | Optional transaction remarks, sanitized and escaped |

---

## 3. How to Back Up to Google Sheets

1. Open **SmartExpense** on your Android device.
2. Tap the **Settings** tab in the bottom navigation.
3. Scroll to the **Data Management** section.
4. Tap **Backup to Google Sheets**.
5. When the Android share sheet appears:
   - Select **Google Sheets** (or **Save to Google Drive**).
6. Google Sheets will automatically parse the headers and format numeric values into spreadsheet cells.
7. Tap **Save** to store the spreadsheet in your Google Drive.

---

## 4. Analyzing Data in Google Sheets

Once opened in Google Sheets, you can immediately create:
- **Pivot Tables**: Summarize spending by category or payment method.
- **Formulas**:
  - Net Balance: `=SUMIF(D:D, "INCOME", F:F) - SUMIF(D:D, "EXPENSE", F:F)`
  - Total Monthly Expenses: `=SUMIFS(F:F, D:D, "EXPENSE", B:B, ">=2026-11-01")`
- **Charts**: Insert native Pie Charts and Bar Charts directly within Google Sheets.
