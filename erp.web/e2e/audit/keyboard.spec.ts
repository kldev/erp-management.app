import { randomUUID } from "node:crypto";
import { expect, test } from "@playwright/test";
import { addPerson, rename } from "../support/accounts";
import { tabTo } from "../support/keyboard";
import { SignInScreen } from "../support/SignInScreen";
import { ADMIN } from "../support/settings";

test("finds what a person did without a mouse", async ({ page }) => {
	const { keyboard } = page;
	const person = await addPerson("administrator");
	const name = `Ewa ${randomUUID()}`;
	await rename(person, name);
	await page.goto("/audit/changes");
	await new SignInScreen(page).signIn(ADMIN);
	await expect(page.getByRole("heading", { level: 1 })).toHaveText("Changes");

	await tabTo(page, page.getByRole("combobox", { name: "Person" }));
	await keyboard.type(name);
	await expect(page.getByRole("option", { name })).toBeVisible();
	await keyboard.press("Enter");
	await expect(page).toHaveURL(/personId=/);
	const rows = page.getByRole("table", { name: "Changes" }).locator("tbody tr");
	await expect(rows).toHaveCount(1);

	await tabTo(page, page.getByRole("textbox", { name: "From" }));
	await keyboard.type("1.01.2020");
	await keyboard.press("Enter");
	await expect(page).toHaveURL(/from=2020-01-01/);
	await expect(page.getByRole("textbox", { name: "From" })).toBeFocused();

	await tabTo(page, rows.getByRole("link", { name }));
	await keyboard.press("Enter");
	await expect(page.getByRole("heading", { level: 1 })).toHaveText(name);
});

test("finds the sign-ins of a person without a mouse", async ({ page }) => {
	const { keyboard } = page;
	const person = await addPerson("hr");
	const name = `Ewa ${randomUUID()}`;
	await rename(person, name);
	await page.goto("/audit/sign-ins");
	await new SignInScreen(page).signIn(ADMIN);
	await expect(page.getByRole("heading", { level: 1 })).toHaveText("Sign-ins");

	await tabTo(page, page.getByRole("combobox", { name: "Person" }));
	await keyboard.type(name);
	await expect(page.getByRole("option", { name })).toBeVisible();
	await keyboard.press("Enter");
	await expect(page).toHaveURL(/personId=/);

	await tabTo(page, page.getByRole("table").getByRole("link", { name }));
	await keyboard.press("Enter");
	await expect(page.getByRole("heading", { level: 1 })).toHaveText(name);
});
