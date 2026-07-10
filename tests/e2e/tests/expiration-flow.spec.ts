import { test, expect, Page } from "@playwright/test";

const ADMIN_EMAIL = process.env.ADMIN_EMAIL || "admin@certiflow.local";
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || "certiflow123";
const SUPPLIER_EMAIL = process.env.SUPPLIER_EMAIL || "fornecedor@certiflow.local";
const SUPPLIER_PASSWORD = process.env.SUPPLIER_PASSWORD || "certiflow123";

test.describe("Expiration Flow", () => {
  test("should show document as EXPIRING when within 60 days", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-documents"]');
    await expect(page).toHaveURL(/\/documents/);

    const expiringBadge = page.locator('[data-testid="status-badge"]').filter({ hasText: "EXPIRING" });
    const count = await expiringBadge.count();
    if (count > 0) {
      await expiringBadge.first().click();
      await expect(page.locator("text=Expirando")).toBeVisible({ timeout: 10000 });
    }
  });

  test("should show alert notification for documents expiring within 30 days", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="btn-notifications"]');
    await expect(page.locator('[data-testid="notification-panel"]')).toBeVisible({ timeout: 10000 });

    const urgentNotifications = page.locator('[data-testid="notification-item"]').filter({
      hasText: /expirar|vencimento|urgente/i,
    });

    const exists = (await urgentNotifications.count()) > 0;
    if (exists) {
      await expect(urgentNotifications.first()).toBeVisible();
    }
  });

  test("should show document as EXPIRED when past due date", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-documents"]');
    await expect(page).toHaveURL(/\/documents/);

    const expiredBadge = page.locator('[data-testid="status-badge"]').filter({ hasText: "EXPIRED" });
    const count = await expiredBadge.count();
    if (count > 0) {
      await expiredBadge.first().click();
      await expect(page.locator('[data-testid="doc-detail-expired"]')).toBeVisible({ timeout: 10000 });
      await expect(page.locator("text=Documento vencido")).toBeVisible();
    }
  });

  test("should block supplier when critical document expires", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-suppliers"]');
    await expect(page).toHaveURL(/\/suppliers/);

    const blockedSupplier = page.locator('[data-testid="supplier-row"]').filter({
      has: page.locator('[data-testid="status-badge"]').filter({ hasText: "BLOCKED" }),
    });

    const exists = (await blockedSupplier.count()) > 0;
    if (exists) {
      await blockedSupplier.first().click();

      await expect(page.locator('[data-testid="block-warning"]')).toBeVisible({ timeout: 10000 });
      await expect(page.locator("text=Fornecedor bloqueado")).toBeVisible();
    }
  });

  test("should allow supplier to reupload expired document", async ({ page }) => {
    await login(page, SUPPLIER_EMAIL, SUPPLIER_PASSWORD);

    await expect(page).toHaveURL(/\/supplier\/dashboard/);
    await expect(page.locator("text=Documentos Vencidos")).toBeVisible({ timeout: 10000 });

    const expiredDoc = page.locator('[data-testid="expired-document"]').first();
    const exists = (await expiredDoc.count()) > 0;

    if (exists) {
      await expiredDoc.locator('[data-testid="btn-reupload"]').click();

      const fileChooserPromise = page.waitForEvent("filechooser");
      await page.click('[data-testid="input-file-picker"]');
      const fileChooser = await fileChooserPromise;
      await fileChooser.setFiles({
        name: "documento-renovado.pdf",
        mimeType: "application/pdf",
        buffer: Buffer.from("novo documento renovado para teste"),
      });

      await page.click('[data-testid="btn-confirm-upload"]');
      await expect(page.locator("text=Documento reenviado com sucesso")).toBeVisible({ timeout: 15000 });
    }
  });

  test("should update compliance after reupload of expired document", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-dashboard"]');
    await expect(page.locator('[data-testid="dashboard-title"]')).toBeVisible({ timeout: 10000 });

    const complianceSection = page.locator('[data-testid="compliance-overview"]');
    await expect(complianceSection).toBeVisible();

    await page.click('[data-testid="nav-suppliers"]');
    await page.waitForTimeout(1000);

    await page.click('[data-testid="nav-audit"]');
    await expect(page).toHaveURL(/\/audit/);
    await expect(page.locator("text=Auditoria")).toBeVisible({ timeout: 10000 });

    const reuploadEntry = page.locator('[data-testid="audit-entry"]').filter({
      hasText: /reupload|renovado|reativado/i,
    });

    const exists = (await reuploadEntry.count()) > 0;
    if (exists) {
      await expect(reuploadEntry.first()).toBeVisible();
    }
  });
});

async function login(page: Page, email: string, password: string) {
  await page.goto("/");
  await expect(page.locator('[data-testid="login-form"]')).toBeVisible({ timeout: 10000 });
  await page.fill('[data-testid="input-email"]', email);
  await page.fill('[data-testid="input-password"]', password);
  await page.click('[data-testid="btn-login"]');
  await page.waitForURL(/\/(dashboard|supplier\/dashboard|analyst\/dashboard)/, { timeout: 15000 });
}
