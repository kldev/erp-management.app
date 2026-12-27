import { randomUUID } from "node:crypto";
import { expect, type Page, test } from "@playwright/test";
import type { Role } from "../../src/api/generated/models";
import { addPerson } from "../support/accounts";
import { addCategory, addProduct } from "../support/catalog";
import { tabTo } from "../support/keyboard";
import { addPurchase } from "../support/purchases";
import { SignInScreen } from "../support/SignInScreen";
import { addSupplier } from "../support/suppliers";

const ADDRESS = "/reports/purchases";

const cellsOf = (page: Page, table: string, row: string) =>
	page.getByRole("table", { name: table }).getByRole("row", { name: row }).getByRole("cell");

async function open(page: Page, address: string, role: Role = "finance") {
	await page.goto(address);
	await new SignInScreen(page).signIn(await addPerson(role));
}

/** Expensive, so it is among the largest ones whatever other tests buy. */
async function receive() {
	const supplier = await addSupplier({ name: `Światło ${randomUUID()}` });
	const category = `Lamps ${randomUUID()}`;
	const lamp = await addProduct({ name: "Lamp", category: await addCategory({ name: category }) });
	const unitCost = { amount: "99999.99", currency: "PLN" } as const;
	await addPurchase({
		supplier,
		lines: [{ productId: lamp.id, quantity: 100, unitCost }],
		status: "received",
		// The administrator approves it, and nobody may approve a large purchase of their own.
		author: await addPerson("purchasing"),
	});
	return { supplier, category, lamp };
}

test("the current month has what was received today", async ({ page }) => {
	const { supplier, category, lamp } = await receive();
	await open(page, ADDRESS);
	const net = "9,999,999.00 PLN";
	await expect(cellsOf(page, "Largest suppliers", supplier.name)).toHaveText([supplier.name, net]);
	await expect(cellsOf(page, "Largest categories", category)).toHaveText([category, net]);
	await expect(cellsOf(page, "Largest products", lamp.sku)).toHaveText([
		`Lamp ${lamp.sku}`,
		"100",
		net,
	]);
	await expect(page.getByRole("table", { name: "Net purchases by month" })).toBeVisible();
	// Finance does not see the cards of suppliers.
	await expect(page.getByRole("link", { name: supplier.name })).toHaveCount(0);
});

test("an administrator goes from the report to the supplier", async ({ page }) => {
	const { supplier } = await receive();
	await open(page, ADDRESS, "administrator");
	await page.getByRole("link", { name: supplier.name }).click();
	await expect(page.getByRole("heading", { level: 1 })).toHaveText(supplier.name);
});

test("a period is chosen without a mouse and stays in the report of purchases", async ({
	page,
}) => {
	const { keyboard } = page;
	const status = page.getByRole("navigation", { name: "Months" }).getByRole("status");
	const link = (name: string) => page.getByRole("link", { name });
	await open(page, `${ADDRESS}?from=2020-02-01&to=2020-02-29`);
	await expect(page.locator("dl > div")).toHaveText(["Net0.00 PLN", "Purchases0", "Suppliers0"]);
	await expect(page.getByText("Nothing was received in this period.")).toBeVisible();

	const previous = page.getByRole("button", { name: "Previous month" });
	await tabTo(page, previous);
	await keyboard.press("Enter");
	await expect(page).toHaveURL(`${ADDRESS}?from=2020-01-01&to=2020-01-31`);
	await expect(previous).toBeFocused();
	await tabTo(page, link("Whole year 2020"));
	await keyboard.press("Enter");
	await expect(page).toHaveURL(`${ADDRESS}?from=2020-01-01&to=2020-12-31`);
	await tabTo(page, link("Current month"));
	await keyboard.press("Enter");
	await expect(status).not.toContainText("2020");
	await expect(page).toHaveURL(new RegExp(`${ADDRESS}\\?`));
});

test("explains a wrong period at its field", async ({ page }) => {
	await open(page, `${ADDRESS}?from=2026-05-02&to=2026-05-01`);
	const to = page.getByRole("textbox", { name: "To" });
	await expect(to).toHaveAccessibleDescription(/1 to 366 days/);
	await expect(page.locator("dl")).toHaveCount(0);
	await expect(page.getByRole("table")).toHaveCount(0);
});
