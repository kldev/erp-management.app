import { expect, type Page, test } from "@playwright/test";
import { addPerson } from "../support/accounts";
import { dayFromToday } from "../support/invoices";
import { tabTo } from "../support/keyboard";
import { SignInScreen } from "../support/SignInScreen";

/** The only invoice of that time is the one of 2 January 2020, for 100.00 net. */
const LONG_AGO = "/reports/sales-growth?year=2020";

const status = (page: Page) => page.getByRole("navigation", { name: "Years" }).getByRole("status");

const rowOf = (page: Page, month: string) =>
	page.getByRole("table", { name: "Sales growth" }).getByRole("row", { name: month });

async function open(page: Page, address: string) {
	await page.goto(address);
	await new SignInScreen(page).signIn(await addPerson("finance"));
}

test("compares each month with the one before", async ({ page }) => {
	await open(page, LONG_AGO);
	await expect(page.locator("dl > div")).toHaveText(["Net in 2020100.00 PLN"]);
	const cells = (month: string) => rowOf(page, month).getByRole("cell");
	await expect(cells("January 2020")).toHaveText(["January 2020", "100.00 PLN", "–", "–"]);
	await expect(cells("February 2020")).toHaveText([
		"February 2020",
		"0.00 PLN",
		"−100.00",
		"−100.0%",
	]);
	await expect(cells("March 2020")).toHaveText(["March 2020", "0.00 PLN", "0.00", "–"]);

	await page.getByRole("link", { name: "January 2020" }).click();
	await expect(page).toHaveURL("/reports/sales?from=2020-01-01&to=2020-01-31");
});

test("goes from year to year without a mouse", async ({ page }) => {
	const year = Number(dayFromToday(0).slice(0, 4));
	const button = (name: string) => page.getByRole("button", { name });
	await open(page, "/reports/sales-growth");
	await expect(status(page)).toHaveText(String(year));
	await expect(button("Next year")).toBeDisabled();
	await expect(page.getByRole("table").getByText("so far")).toHaveCount(1);

	await tabTo(page, button("Previous year"));
	await page.keyboard.press("Enter");
	await expect(page).toHaveURL(`/reports/sales-growth?year=${year - 1}`);
	await expect(button("Previous year")).toBeFocused();
	await expect(page.getByText("so far")).toHaveCount(0);
	await tabTo(page, page.getByRole("link", { name: "Current year" }));
	await page.keyboard.press("Enter");
	await expect(status(page)).toHaveText(String(year));
});

test("a year before the first sale has nothing to compare", async ({ page }) => {
	await open(page, "/reports/sales-growth?year=2000");
	await expect(page.getByText("There are no sales to compare in this year.")).toBeVisible();
	await expect(page.getByRole("button", { name: "Previous year" })).toBeDisabled();
});

test("a wrong year in the address gives the current one", async ({ page }) => {
	await open(page, "/reports/sales-growth?year=soon");
	await expect(status(page)).toHaveText(dayFromToday(0).slice(0, 4));
});
