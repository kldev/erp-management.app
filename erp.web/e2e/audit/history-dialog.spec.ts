import { randomUUID } from "node:crypto";
import { expect, type Page, test } from "@playwright/test";
import { addAccount, addPerson } from "../support/accounts";
import { addCategory, addProduct } from "../support/catalog";
import { addCustomer } from "../support/customers";
import { addInvoice } from "../support/invoices";
import { addOrder } from "../support/orders";
import { addPurchase } from "../support/purchases";
import { SignInScreen } from "../support/SignInScreen";
import { ADMIN } from "../support/settings";
import { addSupplier } from "../support/suppliers";

const rows = (page: Page) =>
	page
		.getByRole("dialog", { name: "History" })
		.getByRole("table", { name: "Changes" })
		.locator("tbody tr");
const history = (page: Page) => page.getByRole("button", { name: "History" });

test("the history of an account has also its roles", async ({ page }) => {
	const { id, name } = await addAccount({ name: `Ewa ${randomUUID()}`, roles: ["sales", "hr"] });
	await page.goto(`/accounts/${id}`);
	await new SignInScreen(page).signIn(ADMIN);
	await history(page).click();

	await expect(page).toHaveURL(`/accounts/${id}`);
	await expect(rows(page)).toHaveCount(3);
	await expect(rows(page).getByText("Role of an account")).toHaveCount(2);
	await expect(rows(page).getByText("Role: Sales")).toBeVisible();
	await expect(rows(page).getByText("Role: HR")).toBeVisible();

	await page.keyboard.press("Escape");
	await expect(page.getByRole("dialog")).toHaveCount(0);
	await expect(page.getByRole("heading", { level: 1 })).toHaveText(name);
	await expect(history(page)).toBeFocused();
});

test("the cards of other records show their changes", async ({ page }) => {
	const lamp = await addProduct({
		name: "Lamp",
		category: await addCategory({ name: `Lamps ${randomUUID()}` }),
	});
	const customer = await addCustomer({ name: `Anna ${randomUUID()}` });
	const supplier = await addSupplier({ name: `Lights ${randomUUID()}` });
	const cards = [
		["product", "products", lamp.id],
		["customer", "customers", customer.id],
		["supplier", "suppliers", supplier.id],
		["order", "orders", (await addOrder({ customer })).id],
		["invoice", "invoices", (await addInvoice({ customer })).id],
		["purchase", "purchases", (await addPurchase({ supplier })).id],
	];
	await page.goto("/");
	await new SignInScreen(page).signIn(ADMIN);
	await expect(page.getByRole("heading", { level: 1 })).toHaveText("Administrator");

	for (const [record, folder, id] of cards) {
		await test.step(`${record}`, async () => {
			await page.goto(`/${folder}/${id}`);
			await history(page).click();
			await expect(page).toHaveURL(`/${folder}/${id}`);
			await expect(rows(page).last()).toContainText("Created");
		});
	}
});

test("somebody else than an administrator does not see the history", async ({ page }) => {
	const customer = await addCustomer({ name: `Anna ${randomUUID()}` });
	await page.goto(`/customers/${customer.id}`);
	await new SignInScreen(page).signIn(await addPerson("sales", "finance"));
	await expect(page.getByRole("heading", { level: 1 })).toHaveText(customer.name);
	await expect(history(page)).toHaveCount(0);
});
