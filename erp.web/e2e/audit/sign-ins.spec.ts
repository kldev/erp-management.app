import { randomUUID } from "node:crypto";
import { expect, type Page, test } from "@playwright/test";
import { addPerson, block, rename, signIn } from "../support/accounts";
import { SignInScreen } from "../support/SignInScreen";
import { ADMIN } from "../support/settings";

const rows = (page: Page) => page.getByRole("table", { name: "Sign-ins" }).locator("tbody tr");
const field = (page: Page, name: string) => page.getByRole("textbox", { name });

async function open(page: Page, address: string) {
	await page.goto(address);
	await new SignInScreen(page).signIn(ADMIN);
	await expect(page.getByRole("heading", { level: 1 })).toHaveText("Sign-ins");
}

/** Has signed in once, to change the temporary password. */
async function addNamed() {
	const person = await addPerson("sales");
	const name = `Ewa ${randomUUID()}`;
	await rename(person, name);
	return { ...person, name };
}

async function choose(page: Page, name: string) {
	await page.getByRole("combobox", { name: "Person" }).fill(name);
	await page.getByRole("option", { name }).click();
	await expect(page).toHaveURL(/personId=/);
}

test("shows the sessions of a person, also after they have ended", async ({ page }) => {
	const ewa = await addNamed();
	await signIn(ewa);
	await open(page, "/audit/sign-ins");
	await expect(page.getByText("Failed attempts are not recorded")).toBeVisible();
	await choose(page, ewa.name);

	await expect(rows(page)).toHaveCount(2);
	const cells = rows(page).first().getByRole("cell");
	await expect(cells.nth(0)).toHaveText(ewa.name);
	await expect(cells.nth(1)).toHaveText(/\d{4}, \d\d:\d\d$/);
	await expect(cells.nth(2)).toHaveText(/\d{4}, \d\d:\d\d$/);
	await expect(cells.nth(3)).toHaveText("");
	await expect(cells.nth(4)).toHaveText("Active");

	await block(ewa);
	await page.reload();
	await expect(rows(page).getByText("Ended")).toHaveCount(2);
	await expect(cells.nth(3)).toHaveText(/\d{4}, \d\d:\d\d$/);

	await rows(page).first().getByRole("link", { name: ewa.name }).click();
	await expect(page.getByRole("heading", { level: 1 })).toHaveText(ewa.name);
});

test("filters by days, keeps them in the address and clears them", async ({ page }) => {
	const ewa = await addNamed();
	await open(page, "/audit/sign-ins");
	await choose(page, ewa.name);
	await field(page, "To").fill("2.01.2020");
	await page.getByRole("button", { name: "Show", exact: true }).click();
	await expect(page).toHaveURL(/to=2020-01-02/);
	await expect(page.getByText("No sign-ins match these filters.")).toBeVisible();

	await page.reload();
	await expect(page.getByRole("button", { name: `Remove ${ewa.name}` })).toBeVisible();
	await expect(field(page, "To")).toHaveValue("2 Jan 2020");
	await page.getByRole("button", { name: "Clear filters" }).click();
	await expect(page).toHaveURL("/audit/sign-ins");
	await expect(field(page, "To")).toHaveValue("");
	await expect(rows(page).first()).toBeVisible();
});

test("wrong days are explained at their fields", async ({ page }) => {
	await open(page, "/audit/sign-ins?from=2026-05-02&to=2026-05-01");
	await expect(field(page, "To")).toHaveAccessibleDescription(/the last one not before the first/);
	await expect(page.getByRole("table")).toHaveCount(0);
});

test("goes through the pages", async ({ page }) => {
	const ewa = await addNamed();
	await Promise.all(Array.from({ length: 20 }, () => signIn(ewa)));
	await open(page, "/audit/sign-ins");
	await choose(page, ewa.name);
	await expect(rows(page)).toHaveCount(20);

	await page.getByRole("button", { name: "Next" }).click();
	await expect(page).toHaveURL(/page=2/);
	await expect(rows(page)).toHaveCount(1);
});

test("somebody else than an administrator has no access", async ({ page }) => {
	await page.goto("/audit/sign-ins");
	await new SignInScreen(page).signIn(
		await addPerson("sales", "warehouse", "purchasing", "finance", "hr"),
	);
	await expect(page.getByRole("heading", { level: 1 })).toHaveText(/no access/);
	await expect(page.getByRole("link", { name: "Sign-ins" })).toHaveCount(0);
});
