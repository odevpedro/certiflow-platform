import { test, expect, Page } from "@playwright/test";

const ADMIN_EMAIL = process.env.ADMIN_EMAIL || "admin@certiflow.local";
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || "certiflow123";

test.describe("Admin Flow", () => {
  test.beforeEach(async ({ page }) => {
    await page.goto("/");
  });

  test("should login as admin and verify dashboard", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await expect(page).toHaveURL(/\/dashboard/);

    await expect(page.locator("text=Dashboard")).toBeVisible({ timeout: 10000 });
    await expect(page.locator('[data-testid="dashboard-title"]')).toBeVisible();

    const statsCards = page.locator('[data-testid*="stat-card"]');
    await expect(statsCards.first()).toBeVisible();
  });

  test("should navigate to suppliers and create a new supplier", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-suppliers"]');
    await expect(page).toHaveURL(/\/suppliers/);
    await expect(page.locator("text=Fornecedores")).toBeVisible({ timeout: 10000 });

    await page.click('[data-testid="btn-new-supplier"]');
    await expect(page.locator("text=Novo Fornecedor")).toBeVisible();

    await page.fill('[data-testid="input-supplier-name"]', "Fornecedor Teste E2E");
    await page.fill('[data-testid="input-supplier-email"]', "fornecedor-e2e@test.com");
    await page.fill('[data-testid="input-supplier-document"]', "11222333444455");

    await page.click('[data-testid="btn-save-supplier"]');

    await expect(page.locator("text=Fornecedor Teste E2E")).toBeVisible({ timeout: 10000 });
  });

  test("should navigate to categories and create category with requirements", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-categories"]');
    await expect(page).toHaveURL(/\/categories/);
    await expect(page.locator("text=Categorias")).toBeVisible({ timeout: 10000 });

    await page.click('[data-testid="btn-new-category"]');
    await page.fill('[data-testid="input-category-name"]', "Servicos de TI");
    await page.fill('[data-testid="input-category-description"]', "Categoria para fornecedores de TI");
    await page.click('[data-testid="btn-save-category"]');
    await expect(page.locator("text=Servicos de TI")).toBeVisible({ timeout: 10000 });

    await page.click('[data-testid="btn-add-requirement"]');
    await page.fill('[data-testid="input-requirement-name"]', "Certidao Federal");
    await page.selectOption('[data-testid="select-requirement-type"]', "CERTIFICATE");
    await page.check('[data-testid="checkbox-mandatory"]');
    await page.click('[data-testid="btn-save-requirement"]');
    await expect(page.locator("text=Certidao Federal")).toBeVisible({ timeout: 10000 });
  });

  test("should navigate to users and invite a new user", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-users"]');
    await expect(page).toHaveURL(/\/users/);
    await expect(page.locator("text=Usuarios")).toBeVisible({ timeout: 10000 });

    await page.click('[data-testid="btn-invite-user"]');
    await expect(page.locator("text=Convidar Usuario")).toBeVisible();

    await page.fill('[data-testid="input-invite-email"]', "novo-usuario@certiflow.local");
    await page.selectOption('[data-testid="select-invite-role"]', "ANALYST");
    await page.click('[data-testid="btn-send-invite"]');

    await expect(page.locator("text=novo-usuario@certiflow.local")).toBeVisible({ timeout: 10000 });
  });

  test("should verify audit log has entries", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-audit"]');
    await expect(page).toHaveURL(/\/audit/);
    await expect(page.locator("text=Auditoria")).toBeVisible({ timeout: 10000 });

    const auditEntries = page.locator('[data-testid="audit-entry"]');
    const count = await auditEntries.count();
    expect(count).toBeGreaterThan(0);
  });

  test("should logout successfully", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="btn-user-menu"]');
    await page.click('[data-testid="btn-logout"]');

    await expect(page).toHaveURL(/\/login/);
    await expect(page.locator('[data-testid="login-form"]')).toBeVisible();
  });
});

async function login(page: Page, email: string, password: string) {
  await expect(page.locator('[data-testid="login-form"]')).toBeVisible({ timeout: 10000 });
  await page.fill('[data-testid="input-email"]', email);
  await page.fill('[data-testid="input-password"]', password);
  await page.click('[data-testid="btn-login"]');
  await page.waitForURL(/\/dashboard/, { timeout: 15000 });
}
