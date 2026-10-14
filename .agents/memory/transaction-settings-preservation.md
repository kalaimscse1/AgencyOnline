---
name: Transaction settings preservation
description: Project scope rule for adding transaction setting inputs across sales, purchase, return, and inventory screens.
---

Keep transaction-setting additions isolated from each screen's existing save flow and calculations. Prefer optional item-table inputs in the shared settings UI; leave numeric settings and transaction persistence behavior unchanged.

**Why:** The user has repeatedly requested that transaction-setting changes not affect existing code.

**How to apply:** When adding transaction-setting fields, pass available option lists into the UI and update only the configured table-backed field path. Avoid broad view-model or payload rewrites.

For the requested sales, purchase, return, stock-journal, and physical-stock forms, use screen-specific Form Settings to configure item columns and a CreateReceipt-style `+` picker to opt into transaction settings. Keep existing item editing and save behavior intact.

**Why:** The user explicitly chose configurable item columns and the CreateReceipt interaction across all listed screens.

**How to apply:** Match each screen to its form-settings name (including the Purchase RTU Edit name) and retain its current edit controls, calculations, and persistence path.

For transaction detail inserts, `customerid` and `empid` settings supply the IDs; `customerdetails` and `empdetails` settings trigger their corresponding detail rows; GST detail rows are derived from TAX/GST transaction rows and are required.

**Why:** The user specified this mapping for the app's transaction detail APIs.

**How to apply:** Preserve the existing transaction payload and only add the mapped detail records when saving transaction settings.
