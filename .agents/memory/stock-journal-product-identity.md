---
name: Stock journal product identity
description: The invariant for serialized-product changes made through Stock Journal.
---

Stock Journal edits and deletes must preserve existing product master rows and their original serial/IMEI product numbers. They may create or soft-delete transaction movement rows only; an edit must not recreate, rename, replace, or mutate a product master.

**Why:** Existing product codes are inventory identity and may be referenced by other transactions.

**How to apply:** Resolve selected products to already-existing active masters by item and product number. Use the product-detail active flag for movement-row deletion, and leave the product master untouched.