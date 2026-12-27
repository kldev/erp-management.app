import { randomUUID } from "node:crypto";
import { expect, type Page, test } from "@playwright/test";
import { addPerson, administrator, rename, send } from "../support/accounts";
import { addCategory, addProduct, renameCategory } from "../support/catalog";
import { addPurchase } from "../support/purchases";
import { SignInScreen } from "../support/SignInScreen";
import { ADMIN } from "../support/settings";
import { addSupplier } from "../support/suppliers";

const rows = (page: Page) => page.getByRole("table", { name: "Changes" }).locator("tbody tr");
const field = (page: Page, name: string) => page.getByRole("textbox", { name });

async function open(page: Page, address: string) {
	await page.goto(address);
	await new SignInScreen(page).signIn(ADMIN);
	await expect(page.getByRole("heading", { level: 1 })).toHaveText("Changes");
}

test("a price changed on the card of a product is in the history", async ({ page }) => {
	const category = await addCategory({ name: `Lamps ${randomUUID()}` });
	const lamp = await addProduct({ name: "Lamp", category });
	await open(page, `/audit/changes?record=product&recordId=${lamp.id}`);
	await expect(page.getByText("Only changes of one record: product")).toContainText(lamp.sku);
	await expect(rows(page)).toHaveCount(1);

	await rows(page).getByRole("link", { name: lamp.sku }).click();
	await page.getByRole("textbox", { name: "Price" }).fill("149.50");
	await page.getByRole("button", { name: "Save" }).click();
	await expect(page.getByText("Saved")).toBeVisible();
	await page.goto(`/audit/changes?record=product&recordId=${lamp.id}`);

	await expect(rows(page)).toHaveCount(2);
	const cells = rows(page).first().getByRole("cell");
	await expect(cells.nth(1)).toHaveText("Administrator");
	await expect(cells.nth(2)).toHaveText(`Product${lamp.sku}`);
	await expect(cells.nth(3)).toHaveText("Changed");
	await expect(cells.nth(4)).toHaveText("Price: 129.99 →  changed to 149.50");

	const created = rows(page).last();
	await expect(created.getByText(category.name)).toBeHidden();
	await created.getByText("11 values").click();
	await expect(created.getByText(category.name)).toBeVisible();

	await page.getByRole("button", { name: "Show all records" }).click();
	await expect(page).toHaveURL("/audit/changes");
});

test("a deleted draft keeps its values and leads nowhere", async ({ page }) => {
	const supplier = await addSupplier({ name: `Lights ${randomUUID()}` });
	const { id, number } = await addPurchase({ supplier });
	await send(await administrator(), "DELETE", `/api/purchases/${id}?version=1`, {});
	await open(page, `/audit/changes?record=purchase&recordId=${id}`);

	await expect(rows(page)).toHaveCount(2);
	const deleted = rows(page).first();
	await expect(deleted.getByRole("cell").nth(2)).toHaveText("Purchaseno longer exists");
	await expect(deleted.getByRole("cell").nth(3)).toHaveText("Deleted");
	await expect(rows(page).getByRole("link")).toHaveCount(0);
	await deleted.getByText("15 values").click();
	await expect(deleted.getByText(number)).toBeVisible();
	await expect(deleted.getByText(supplier.name)).toBeVisible();
});

test("filters by record, person and days, and keeps them in the address", async ({ page }) => {
	const person = await addPerson("administrator");
	const name = `Ewa ${randomUUID()}`;
	await rename(person, name);
	await open(page, "/audit/changes");

	await page.getByLabel("Record").selectOption("Account");
	await expect(page).toHaveURL(/record=account/);
	await page.getByRole("combobox", { name: "Person" }).fill(name);
	await page.getByRole("option", { name }).click();
	await expect(page).toHaveURL(/personId=/);
	// The person has only changed the temporary password.
	await expect(rows(page)).toHaveCount(1);
	await expect(rows(page)).toContainText("Password changed: ");

	await field(page, "From").fill("1.01.2020");
	await field(page, "To").fill("2.01.2020");
	await page.getByRole("button", { name: "Show", exact: true }).click();
	await expect(page).toHaveURL(/from=2020-01-01&to=2020-01-02/);
	await expect(page.getByText("No changes match these filters.")).toBeVisible();

	await field(page, "To").fill("");
	await page.getByRole("button", { name: "Show", exact: true }).click();
	await expect(rows(page)).toHaveCount(1);
	await page.reload();
	await expect(rows(page)).toHaveCount(1);
	await expect(page.getByLabel("Record")).toHaveValue("account");
	await expect(page.getByRole("button", { name: `Remove ${name}` })).toBeVisible();
	await expect(field(page, "From")).toHaveValue("1 Jan 2020");
	await page.getByRole("button", { name: "Count all" }).click();
	await expect(page.getByRole("button", { name: "Total: 1" })).toBeVisible();
});

test("wrong days are explained at their fields", async ({ page }) => {
	await open(page, "/audit/changes?from=2026-05-02&to=2026-05-01");
	await expect(field(page, "To")).toHaveAccessibleDescription(/the last one not before the first/);
	await expect(page.getByRole("table")).toHaveCount(0);

	await field(page, "From").fill("nonsense");
	await page.getByRole("button", { name: "Show", exact: true }).click();
	await expect(field(page, "From")).toBeFocused();
	await expect(field(page, "From")).toHaveAccessibleDescription(/Enter a full date/);
});

test("goes through the pages", async ({ page }) => {
	const category = await addCategory({ name: `Lamps ${randomUUID()}` });
	for (let number = 1; number <= 20; number++) {
		await renameCategory(category, `${category.name} ${number}`);
	}
	await open(page, `/audit/changes?record=category&recordId=${category.id}`);
	await expect(rows(page)).toHaveCount(20);

	await page.getByRole("button", { name: "Next" }).click();
	await expect(page).toHaveURL(/page=2/);
	await expect(rows(page)).toHaveCount(1);
	await expect(rows(page)).toContainText("Created");
});

test("somebody else than an administrator has no access", async ({ page }) => {
	await page.goto("/audit/changes");
	await new SignInScreen(page).signIn(
		await addPerson("sales", "warehouse", "purchasing", "finance", "hr"),
	);
	await expect(page.getByRole("heading", { level: 1 })).toHaveText(/no access/);
	await expect(page.getByRole("link", { name: "Changes" })).toHaveCount(0);
});
