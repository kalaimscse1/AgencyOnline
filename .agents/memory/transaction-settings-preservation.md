---
name: Transaction settings preservation
description: Project scope rule for adding transaction setting inputs across sales, purchase, return, and inventory screens.
---

Keep transaction-setting additions isolated from each screen's existing save flow and calculations. Prefer optional item-table inputs in the shared settings UI; leave numeric settings and transaction persistence behavior unchanged.

**Why:** The user has repeatedly requested that transaction-setting changes not affect existing code.

**How to apply:** When adding transaction-setting fields, pass available option lists into the UI and update only the configured table-backed field path. Avoid broad view-model or payload rewrites.
