import { expect, type Page, test } from "@playwright/test";
import type { Role } from "../../src/api/generated/models";
import { addNewcomer, addPerson } from "../support/accounts";
import { SignInScreen } from "../support/SignInScreen";

// Written out by hand, so an accidental change of permissions is noticed here.
const PAGES: Record<Role, string[]> = {
	administrator: [
		"Orders",
		"Customers",
		"Invoices",
		"Purchases",
		"Suppliers",
		"Products",
		"Categories",
		"Reports",
		"Accounts",
		"Changes",
		"Sign-ins",
	],
	sales: ["Orders", "Customers", "Invoices", "Products", "Categories"],
	warehouse: ["Purchases", "Products", "Categories"],
	purchasing: ["Purchases", "Suppliers", "Products", "Categories"],
	finance: ["Orders", "Customers", "Invoices", "Reports"],
	hr: [],
};

const REPORTS = [
	"Sales",
	"Sales growth",
	"Orders by person",
	"Receivables",
	"Received purchases",
	"Stock value",
	"Idle stock",
];

const AUDIT = ["Changes", "Sign-ins"];

const folderOf = (title: string) =>
	REPORTS.includes(title) ? "/reports/" : AUDIT.includes(title) ? "/audit/" : "/";

/** Those that are not the title. */
const ADDRESSES: Record<string, string> = {
	// The administrator also has the list of purchases in the same menu.
	"Received purchases": "/reports/purchases",
};

const addressOf = (title: string) =>
	ADDRESSES[title] ?? folderOf(title) + title.toLowerCase().replaceAll(" ", "-");

async function open(page: Page, address: string, ...roles: Role[]) {
	const person = await addPerson(...roles);
	await page.goto(address);
	await new SignInScreen(page).signIn(person);
	return person;
}

for (const [role, pages] of Object.entries(PAGES) as [Role, string[]][]) {
	test(`${role} sees and opens only the allowed pages`, async ({ page }) => {
		await open(page, "/", role);
		const links = page.getByRole("navigation", { name: "Main" }).getByRole("listitem");
		await expect(links).toHaveText(["Home", ...pages]);

		const seesReports = pages.includes("Reports");
		for (const title of [...PAGES.administrator, ...REPORTS]) {
			const answer = await page.goto(addressOf(title));
			expect(answer?.status()).toBe(200);
			const own = REPORTS.includes(title) ? seesReports : pages.includes(title);
			const name = title === "Reports" ? "All reports" : title;
			const heading = own ? name : "You have no access to this page";
			await expect(page.getByRole("heading", { level: 1 })).toHaveText(heading);
		}
	});
}

test("the menu and the path show the current page", async ({ page }) => {
	await open(page, "/", "sales");
	await page
		.getByRole("navigation", { name: "Main" })
		.getByRole("link", { name: "Orders" })
		.click();

	await expect(page).toHaveURL("/orders");
	await expect(page).toHaveTitle("Orders – ERP");
	await expect(page.getByRole("link", { name: "Orders" })).toHaveAttribute("aria-current", "page");
	await expect(page.getByRole("link", { name: "Home" })).not.toHaveAttribute("aria-current");
	await expect(page.getByRole("navigation", { name: "Path" })).toHaveText("SalesOrders");
});

test("the reports have a menu of their own, and a way back", async ({ page }) => {
	await open(page, "/", "finance");
	const menu = page.getByRole("navigation", { name: "Main" });
	const links = menu.getByRole("listitem");
	await menu.getByRole("link", { name: "Reports" }).click();
	await expect(page).toHaveURL("/reports");
	await expect(links).toHaveText(["Main menu", "All reports", ...REPORTS]);
	const all = page.getByRole("main").getByRole("listitem").getByRole("link");
	await expect(all).toHaveText(REPORTS);

	await all.filter({ hasText: "Stock value" }).click();
	const current = menu.getByRole("link", { name: "Stock value" });
	await expect(current).toHaveAttribute("aria-current", "page");
	await expect(menu.getByRole("link", { name: "All reports" })).not.toHaveAttribute("aria-current");
	await expect(page.getByRole("navigation", { name: "Path" })).toHaveText("ReportsStock value");
	await page.reload();
	await expect(current).toBeVisible();

	await menu.getByRole("link", { name: "Main menu" }).click();
	await expect(page).toHaveURL("/");
	await expect(links).toHaveText(["Home", ...PAGES.finance]);
	await page.goBack();
	await expect(current).toBeVisible();
});

test("without access to the reports the main menu stays", async ({ page }) => {
	await open(page, "/reports/sales", "warehouse");
	const links = page.getByRole("navigation", { name: "Main" }).getByRole("listitem");
	await expect(links).toHaveText(["Home", ...PAGES.warehouse]);
});

test("a folded menu keeps its names for a screen reader and in a hint", async ({ page }) => {
	await open(page, "/", "hr");
	await page.getByRole("button", { name: "Hide menu names" }).click();
	const home = page.getByRole("link", { name: "Home" });
	await home.hover();
	await expect(page.getByText("Home").last()).toBeVisible();
	await page.getByRole("button", { name: "Show menu names" }).click();
	await expect(home).toHaveText("Home");
});

test("an unknown address is not found, for anybody signed in", async ({ page }) => {
	await open(page, "/nothing-here", "finance");
	await expect(page.getByRole("heading", { name: "Page not found" })).toBeVisible();
	await expect(page.getByRole("navigation", { name: "Main" })).toBeVisible();
	expect((await page.reload())?.status()).toBe(404);
});

test("with a temporary password also an unknown address leads to the change", async ({ page }) => {
	const ewa = await addNewcomer("finance");
	await page.goto("/nothing-here");
	await new SignInScreen(page).signIn(ewa);
	await expect(page.getByRole("heading", { name: "Choose your own password" })).toBeVisible();
	await expect(page.getByRole("navigation")).toHaveCount(0);
});

test.describe("on a phone", () => {
	test.use({ viewport: { width: 360, height: 740 } });

	test("the menu opens over the page and closes after a choice", async ({ page }) => {
		await open(page, "/", "sales");
		const menu = page.getByRole("dialog", { name: "Menu" });
		await expect(page.getByRole("navigation", { name: "Main" })).toHaveCount(0);

		await page.getByRole("button", { name: "Open menu" }).click();
		await menu.getByRole("link", { name: "Customers" }).click();

		await expect(page.getByRole("heading", { level: 1 })).toHaveText("Customers");
		await expect(menu).toHaveCount(0);
	});

	test("the menu stays open until a report is chosen", async ({ page }) => {
		await open(page, "/", "finance");
		const menu = page.getByRole("dialog", { name: "Menu" });
		await page.getByRole("button", { name: "Open menu" }).click();
		await menu.getByRole("link", { name: "Reports" }).click();
		await menu.getByRole("link", { name: "Main menu" }).click();
		await menu.getByRole("link", { name: "Reports" }).click();
		await menu.getByRole("link", { name: "Receivables" }).click();
		await expect(page.getByRole("heading", { level: 1 })).toHaveText("Receivables");
		await expect(menu).toHaveCount(0);
		await page.getByRole("link", { name: "Reports", exact: true }).click();
		await expect(page.getByRole("heading", { level: 1 })).toHaveText("All reports");
	});
});

const NEW: Record<Role, string[]> = {
	administrator: ["Order", "Invoice", "Purchase"],
	sales: ["Order"],
	warehouse: [],
	purchasing: ["Purchase"],
	finance: ["Invoice"],
	hr: [],
};

for (const [role, documents] of Object.entries(NEW) as [Role, string[]][]) {
	test(`the button above the page adds only what ${role} may add`, async ({ page }) => {
		await page.goto("/");
		await new SignInScreen(page).signIn(await addPerson(role));
		await expect(page.getByRole("navigation", { name: "Path" })).toBeVisible();
		const button = page.getByRole("button", { name: "New", exact: true });
		if (documents.length === 0) {
			await expect(button).toHaveCount(0);
			return;
		}
		await button.press("Enter");
		await expect(page.getByRole("menuitem")).toHaveText(documents);
		await page.keyboard.press("Escape");
		await expect(button).toBeFocused();
		await button.press("Enter");
		await expect(page.getByRole("menuitem").first()).toBeFocused();
		await page.keyboard.press("Enter");
		await expect(page.locator("h1")).toHaveText(`New ${documents[0]?.toLowerCase()}`);
	});
}
