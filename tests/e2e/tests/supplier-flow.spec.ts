import { test, expect, Page } from "@playwright/test";

const ADMIN_EMAIL = process.env.ADMIN_EMAIL || "admin@certiflow.local";
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || "certiflow123";
const SUPPLIER_EMAIL = process.env.SUPPLIER_EMAIL || "fornecedor@certiflow.local";
const SUPPLIER_PASSWORD = process.env.SUPPLIER_PASSWORD || "certiflow123";
const ANALYST_EMAIL = process.env.ANALYST_EMAIL || "analista@certiflow.local";
const ANALYST_PASSWORD = process.env.ANALYST_PASSWORD || "certiflow123";

test.describe("Supplier Flow", () => {
  const testSupplierName = "Fornecedor E2E " + Date.now();

  test("admin creates supplier and configures requirements", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-suppliers"]');
    await page.waitForSelector('[data-testid="btn-new-supplier"]', { timeout: 10000 });

    await page.click('[data-testid="btn-new-supplier"]');
    await page.fill('[data-testid="input-supplier-name"]', testSupplierName);
    await page.fill('[data-testid="input-supplier-email"]', SUPPLIER_EMAIL);
    await page.fill('[data-testid="input-supplier-document"]', "99888777666554");
    await page.selectOption('[data-testid="select-supplier-category"]', "Servicos de TI");
    await page.click('[data-testid="btn-save-supplier"]');
    await expect(page.locator(`text=${testSupplierName}`)).toBeVisible({ timeout: 10000 });

    await page.click('[data-testid="nav-categories"]');
    await page.click('[data-testid="btn-new-category"]');
    await page.fill('[data-testid="input-category-name"]', "Servicos de TI");
    await page.click('[data-testid="btn-save-category"]');
    await expect(page.locator("text=Servicos de TI")).toBeVisible({ timeout: 10000 });

    await page.click('[data-testid="btn-add-requirement"]');
    await page.fill('[data-testid="input-requirement-name"]', "Certidao Federal");
    await page.selectOption('[data-testid="select-requirement-type"]', "CERTIFICATE");
    await page.check('[data-testid="checkbox-mandatory"]');
    await page.click('[data-testid="btn-save-requirement"]');
    await expect(page.locator("text=Certidao Federal")).toBeVisible({ timeout: 10000 });

    await page.click('[data-testid="btn-user-menu"]');
    await page.click('[data-testid="btn-logout"]');
    await expect(page.locator('[data-testid="login-form"]')).toBeVisible();
  });

  test("supplier sees required documents and uploads document", async ({ page }) => {
    await login(page, SUPPLIER_EMAIL, SUPPLIER_PASSWORD);

    await expect(page).toHaveURL(/\/supplier\/dashboard/);

    await expect(page.locator("text=Documentos Pendentes")).toBeVisible({ timeout: 10000 });

    await page.click('[data-testid="btn-upload-document"]');

    const fileChooserPromise = page.waitForEvent("filechooser");
    await page.click('[data-testid="input-file-picker"]');
    const fileChooser = await fileChooserPromise;
    await fileChooser.setFiles({
      name: "certidao-federal.pdf",
      mimeType: "application/pdf",
      buffer: Buffer.from("conteudo do PDF simulado para teste E2E"),
    });

    await page.click('[data-testid="btn-confirm-upload"]');

    await expect(page.locator("text=Documento enviado com sucesso")).toBeVisible({ timeout: 15000 });

    await page.click('[data-testid="btn-user-menu"]');
    await page.click('[data-testid="btn-logout"]');
    await expect(page.locator('[data-testid="login-form"]')).toBeVisible();
  });

  test("analyst sees review task and approves document", async ({ page }) => {
    await login(page, ANALYST_EMAIL, ANALYST_PASSWORD);

    await expect(page).toHaveURL(/\/analyst\/dashboard/);

    await page.click('[data-testid="nav-review-tasks"]');
    await expect(page.locator("text=Tarefas de Revisao")).toBeVisible({ timeout: 10000 });

    const reviewTask = page.locator('[data-testid="review-task"]').first();
    await expect(reviewTask).toBeVisible({ timeout: 15000 });

    await reviewTask.click();
    await expect(page.locator("text=Revisar Documento")).toBeVisible({ timeout: 10000 });

    await page.click('[data-testid="btn-review-document"]');

    await page.selectOption('[data-testid="select-review-decision"]', "APPROVED");
    await page.fill('[data-testid="textarea-review-comment"]', "Documento aprovado apos verificacao");
    await page.click('[data-testid="btn-submit-review"]');

    await expect(page.locator("text=Documento aprovado com sucesso")).toBeVisible({ timeout: 15000 });
  });

  test("supplier compliance is updated after approval", async ({ page }) => {
    await login(page, ADMIN_EMAIL, ADMIN_PASSWORD);

    await page.click('[data-testid="nav-suppliers"]');
    await expect(page.locator("text=Fornecedores")).toBeVisible({ timeout: 10000 });

    await page.click(`text=${testSupplierName}`);

    await expect(page.locator('[data-testid="compliance-status"]')).toContainText("COMPLIANT", {
      timeout: 15000,
    });

    const complianceBadge = page.locator('[data-testid="compliance-percentage"]');
    const text = await complianceBadge.textContent();
    expect(Number(text?.replace("%", ""))).toBeGreaterThanOrEqual(50);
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
