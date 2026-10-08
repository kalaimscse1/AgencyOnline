---
name: Serialized product identity
description: Preserve existing product masters and serial/IMEI codes in sales and Stock Journal movements.
---

Sales and Stock Journal movements must preserve existing product master rows and their original serial/IMEI product numbers. Sales may create movement rows only after resolving each code to an existing active product master; Stock Journal edits and deletes may create or soft-delete movement rows only. Neither flow may recreate, rename, replace, or mutate a product master.

**Why:** Existing product codes are inventory identity and may be referenced by other transactions.

**How to apply:** Resolve selected products to already-existing active masters by item and product number. Use the product-detail active flag for movement-row deletion, and leave the product master untouched.