import { randomUUID } from "node:crypto";
import { expect, test } from "@playwright/test";
import { check, onEachDevice } from "../support/accessibility";
import { addPerson, block, rename } from "../support/accounts";
import { addCategory, addProduct, changeProduct } from "../support/catalog";
import { SignInScreen } from "../support/SignInScreen";
import { ADMIN } from "../support/settings";

onEachDevice((width) => {
	const widths = width > 768 ? [width, 768, 1024, 1280] : [width];

	test("the changes are accessible", async ({ page }) => {
		const category = await addCategory({ name: `Lamps ${randomUUID()} ${"long-".repeat(10)}` });
		const lamp = await addProduct({ name: "Lamp", category });
		await changeProduct(lamp, { name: `Lamp ${"long-".repeat(25)}`, description: "One\nTwo" });
		await page.goto(`/audit/changes?record=product&recordId=${lamp.id}`);
		await new SignInScreen(page).signIn(ADMIN);
		await page.getByText("11 values").filter({ visible: true }).click();
		await expect(page.getByText(category.name).filter({ visible: true })).toBeVisible();
		for (const each of widths) {
			await page.setViewportSize({ width: each, height: 760 });
			await check(page, `changes at ${each}`);
		}

		await page.goto(`/products/${lamp.id}`);
		await page.getByRole("button", { name: "History" }).click();
		const dialog = page.getByRole("dialog", { name: "History" });
		await dialog.getByText("11 values").filter({ visible: true }).click();
		for (const each of widths) {
			await page.setViewportSize({ width: each, height: 760 });
			await check(page, `history of a product at ${each}`, true);
		}

		await page.goto("/audit/changes?from=2026-05-02&to=2026-05-01");
		await expect(page.getByText("the last one not before the first")).toBeVisible();
		await check(page, "changes of wrong days");

		await page.goto("/audit/changes?from=2020-01-01&to=2020-01-01");
		await expect(page.getByText("No changes match these filters.")).toBeVisible();
		await check(page, "no changes");
	});

	test("the sign-ins are accessible", async ({ page }) => {
		const person = await addPerson("hr");
		await rename(person, `Ewa ${"long-".repeat(18)}`);
		await block(person);
		await page.goto("/audit/sign-ins");
		await new SignInScreen(page).signIn(ADMIN);
		await expect(page.getByText("Ended").filter({ visible: true }).first()).toBeVisible();
		for (const each of widths) {
			await page.setViewportSize({ width: each, height: 760 });
			await check(page, `sign-ins at ${each}`);
		}

		await page.goto("/audit/sign-ins?to=2020-01-01");
		await expect(page.getByText("No sign-ins match these filters.")).toBeVisible();
		await check(page, "no sign-ins");
	});
});
