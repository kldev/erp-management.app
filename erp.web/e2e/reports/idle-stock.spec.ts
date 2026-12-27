import { randomUUID } from "node:crypto";
import AxeBuilder from "@axe-core/playwright";
import { expect, type Page, test } from "@playwright/test";
import type { Role } from "../../src/api/generated/models";
import { addPerson } from "../support/accounts";
import { addCategory, addProduct, adjustStock, changeProduct } from "../support/catalog";
import { buildIdleStock, NEVER_SOLD, SOLD_LONG_AGO } from "../support/idleStock";
import { tabTo } from "../support/keyboard";
import { SignInScreen } from "../support/SignInScreen";

const ADDRESS = "/reports/idle-stock";

const limit = (page: Page, days: number) => page.getByRole("link", { name: `${days} days` });
const rowOf = (page: Page, sku: string) =>
	page.getByRole("table", { name: "Products" }).getByRole("row", { name: sku });
const figure = (page: Page, name: string) => page.locator("dl > div").filter({ hasText: name });

async function open(page: Page, address: string, role: Role = "finance") {
	await page.goto(address);
	const person = await addPerson(role);
	await new SignInScreen(page).signIn(person);
	return person;
}

/** Another test may be building the same report at this moment, and then a person clicks again. */
async function build(page: Page) {
	await expect(async () => {
		const answer = page.waitForResponse((response) => response.request().method() === "POST");
		await page.getByRole("button", { name: "Build report" }).click();
		await answer;
		await expect(page.getByRole("alert")).toHaveCount(0, { timeout: 500 });
	}).toPass();
}

test("a person builds the report and sees who did it", async ({ page }) => {
	const person = await open(page, ADDRESS);
	// Another test may build it right after this one, and then its person is on the screen.
	await expect(async () => {
		await build(page);
		const author = page.getByText(`by ${person.name}. Later changes are not in it.`);
		await expect(author).toBeVisible({ timeout: 1000 });
	}).toPass();
	await expect(rowOf(page, SOLD_LONG_AGO.sku).getByRole("cell").last()).toHaveText("200");
	await expect(rowOf(page, NEVER_SOLD.sku)).toContainText("never");
	await expect(rowOf(page, NEVER_SOLD.sku)).toContainText("Inactive");
	// Finance does not see the cards of products.
	await expect(page.getByRole("link", { name: NEVER_SOLD.name })).toHaveCount(0);
});

test("a change is in the report only after the next build", async ({ page }) => {
	await open(page, `${ADDRESS}?days=365`);
	const share = figure(page, "Share of the stock");
	// Loading the page again before the end of the sign-in would stop it.
	await expect(page.getByRole("button", { name: "Build report" })).toBeVisible();
	let before = "";
	const category = await addCategory({ name: `Lamps ${randomUUID()}` });
	const lamp = await addProduct({ name: "Lamp", category });
	// Worth more than all the old goods together.
	await changeProduct(lamp, { cost: { amount: "999999.99", currency: "PLN" } });
	// Another test may build the report between the two readings, and then this one starts again.
	await expect(async () => {
		await buildIdleStock();
		await page.reload();
		await expect(share).toContainText("%");
		before = (await share.textContent()) ?? "";
		await adjustStock(lamp, 100_000, "Count");
		await page.reload();
		await expect(share).toHaveText(before, { timeout: 1000 });
	}).toPass();
	await build(page);
	await expect(share).not.toHaveText(before);
});

test("a long build says how long it takes and waits for the person", async ({ page }) => {
	await buildIdleStock();
	await open(page, ADDRESS);
	let finish = () => {};
	const finished = new Promise<void>((resolve) => {
		finish = resolve;
	});
	await page.route("**/*", async (route) => {
		if (route.request().method() === "POST") {
			await finished;
		}
		await route.continue();
	});
	const button = page.getByRole("button", { name: "Build report" });
	await button.click();
	const progress = page.getByText("Building the report");
	await expect(progress).toBeVisible();
	await expect(page.getByText("Last time it took")).toBeVisible();
	await expect(button).toBeDisabled();
	// The last report can be read all the time.
	await expect(rowOf(page, SOLD_LONG_AGO.sku)).toBeVisible();
	// Not the usual check, which waits until nothing is busy.
	const { violations } = await new AxeBuilder({ page }).analyze();
	expect(violations.map(({ id }) => id)).toEqual([]);

	const menu = page.getByRole("navigation", { name: "Main" });
	await menu.getByRole("link", { name: "Stock value" }).click();
	await expect(page.getByRole("heading", { level: 1 })).toHaveText("Stock value");
	await menu.getByRole("link", { name: "Idle stock" }).click();
	await expect(progress).toBeVisible();

	finish();
	await expect(progress).toHaveCount(0);
	await expect(button).toBeEnabled();
});

test("a limit starts its own list and both stay in the address", async ({ page }) => {
	await buildIdleStock();
	await open(page, ADDRESS);
	await expect(limit(page, 90)).toHaveAttribute("aria-current", /true|page/);
	await expect(figure(page, "Products")).toHaveText("Products21");
	await page.getByRole("button", { name: "Next" }).click();
	await expect(page).toHaveURL(`${ADDRESS}?page=2`);
	await expect(page.getByRole("table", { name: "Products" }).getByRole("row")).toHaveCount(2);

	await limit(page, 365).click();
	await expect(page).toHaveURL(`${ADDRESS}?days=365`);
	await expect(figure(page, "Products")).toHaveText("Products20");
	await expect(rowOf(page, SOLD_LONG_AGO.sku)).toHaveCount(0);
	await expect(page.getByRole("button", { name: "Next" })).toBeDisabled();
	await page.reload();
	await expect(limit(page, 365)).toHaveAttribute("aria-current", /true|page/);
});

test("an administrator goes from the report to the product", async ({ page }) => {
	await buildIdleStock();
	await open(page, ADDRESS, "administrator");
	await page.getByRole("link", { name: SOLD_LONG_AGO.name, exact: true }).click();
	await expect(page.getByRole("heading", { level: 1 })).toContainText(SOLD_LONG_AGO.name);
});

test("a wrong limit in the address is the first one", async ({ page }) => {
	await buildIdleStock();
	await open(page, `${ADDRESS}?days=91`);
	await expect(limit(page, 90)).toHaveAttribute("aria-current", /true|page/);
});

test("builds and chooses a limit without a mouse", async ({ page }) => {
	await buildIdleStock();
	await open(page, ADDRESS);
	const button = page.getByRole("button", { name: "Build report" });
	await tabTo(page, button);
	const answer = page.waitForResponse((response) => response.request().method() === "POST");
	await page.keyboard.press("Enter");
	await answer;
	await expect(button).toBeFocused();
	await tabTo(page, limit(page, 180));
	await page.keyboard.press("Enter");
	await expect(page).toHaveURL(`${ADDRESS}?days=180`);
});
