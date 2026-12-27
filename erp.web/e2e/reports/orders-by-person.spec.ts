import { expect, type Page, test } from "@playwright/test";
import { addPerson } from "../support/accounts";
import { tabTo } from "../support/keyboard";
import { OLD_ORDERS } from "../support/oldOrders";
import { SignInScreen } from "../support/SignInScreen";

const ADDRESS = "/reports/orders-by-person";

const status = (page: Page) => page.getByRole("navigation", { name: "Weeks" }).getByRole("status");
const button = (page: Page, name: string) => page.getByRole("button", { name });

async function open(page: Page, address: string) {
	await page.goto(address);
	await new SignInScreen(page).signIn(await addPerson("finance"));
}

const weeksOf = (page: Page, name: string) =>
	page.getByRole("list", { name: `Weeks: ${name}` }).getByRole("listitem");

test("compares the weeks of each person", async ({ page }) => {
	await open(page, OLD_ORDERS);
	await expect(status(page)).toHaveText("22 Apr 2019 – 16 Jun 2019");
	for (const name of ["All orders", "System"]) {
		const weeks = weeksOf(page, name);
		await expect(weeks).toHaveCount(8);
		await expect(weeks.nth(5)).toContainText("27 May 2019 – 2 Jun 2019: 0");
		await expect(weeks.nth(6)).toContainText("3 Jun 2019 – 9 Jun 2019: 2, +2 from the week before");
		await expect(weeks.nth(7)).toContainText(
			"10 Jun 2019 – 16 Jun 2019: 3, +1 from the week before",
		);
	}
	const person = page.getByRole("list", { name: "Each person" }).getByRole("listitem").first();
	await expect(person).toContainText("5 orders500.00 PLN");
	await expect(page.getByText("so far")).toHaveCount(0);
});

test("a fall has a minus", async ({ page }) => {
	await open(page, `${ADDRESS}?week=2019-06-17`);
	await expect(weeksOf(page, "All orders").nth(7)).toContainText(": 0, −3 from the week before");
});

test("goes through the weeks without a mouse", async ({ page }) => {
	await open(page, ADDRESS);
	const now = (await status(page).textContent()) ?? "";
	await expect(button(page, "Next 8 weeks")).toBeDisabled();

	await tabTo(page, button(page, "Previous 8 weeks"));
	await page.keyboard.press("Enter");
	await expect(status(page)).not.toHaveText(now);
	await expect(page).toHaveURL(/week=\d{4}-\d\d-\d\d$/);
	await expect(button(page, "Previous 8 weeks")).toBeFocused();
	await tabTo(page, button(page, "Next 8 weeks"));
	await page.keyboard.press("Enter");
	await expect(status(page)).toHaveText(now);
	await expect(button(page, "Next 8 weeks")).toBeDisabled();

	await page.goBack();
	await expect(status(page)).not.toHaveText(now);
	await tabTo(page, page.getByRole("link", { name: "Current week" }));
	await page.keyboard.press("Enter");
	await expect(status(page)).toHaveText(now);
});

test("weeks without orders say so", async ({ page }) => {
	await open(page, `${ADDRESS}?week=2001-06-14`);
	await expect(page.getByText("Nobody added an order in these weeks.")).toBeVisible();
	await expect(page.getByRole("list", { name: "Each person" })).toHaveCount(0);
});

test("a wrong or a future week in the address gives the current one", async ({ page }) => {
	await open(page, `${ADDRESS}?week=soon`);
	await expect(button(page, "Next 8 weeks")).toBeDisabled();
	const now = (await status(page).textContent()) ?? "";
	await page.goto(`${ADDRESS}?week=2098-01-01`);
	await expect(status(page)).toHaveText(now);
});
