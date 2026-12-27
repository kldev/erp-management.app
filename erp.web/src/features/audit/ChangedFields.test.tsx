import { renderToStaticMarkup as render } from "react-dom/server";
import { expect, test } from "vitest";
import type { ChangedFieldResponse, ChangeResponse } from "#/api/generated/models";
import { ChangedFields } from "#/features/audit/ChangedFields";

const field = (name: string, values: Partial<ChangedFieldResponse>): ChangedFieldResponse => ({
	field: name,
	before: null,
	after: null,
	beforeName: null,
	afterName: null,
	...values,
});

function show(
	record: ChangeResponse["record"],
	action: ChangeResponse["action"],
	...changes: ChangedFieldResponse[]
) {
	const change: ChangeResponse = {
		id: "1",
		record,
		recordId: "0197f0f0-0000-7000-8000-000000000001",
		recordName: "Any",
		recordExists: true,
		action,
		changes,
		personName: "Ewa Nowak",
		changedAt: "2026-12-27T10:15:00Z",
	};
	return render(<ChangedFields change={change} />);
}

const textOf = (html: string) => html.replaceAll(/<[^>]+>/g, "");

test.each([
	["product", "price", "1129.99", "1149.50", "Price: 1,129.99 →  changed to 1,149.50"],
	["product", "active", "true", "false", "Active: Yes →  changed to No"],
	["order", "status", "pending", "shipped", "Status: Pending →  changed to Shipped"],
	["customer", "country", "PL", "DE", "Country: Poland →  changed to Germany"],
	[
		"invoice",
		"due_date",
		"2026-12-27",
		"2027-01-03",
		"Due date: 27 Dec 2026 →  changed to 3 Jan 2027",
	],
	["customer", "phone", "", "600", "Phone: empty →  changed to 600"],
	[
		"order",
		"shipped_at",
		null,
		"2026-12-27T23:30:00.123456+00:00",
		"Shipped: empty →  changed to 28 Dec 2026, 00:30",
	],
	["category", "color", "red", "blue", "color: red →  changed to blue"],
	["order", "status", "pending", "lost", "Status: Pending →  changed to lost"],
] as const)("%s: a change of %s from %s to %s", (record, name, before, after, text) => {
	expect(textOf(show(record, "changed", field(name, { before, after })))).toBe(text);
});

test("an identifier is shown as a name, or as something that is gone", () => {
	const [before, after] = [
		"0197f0f0-0000-7000-8000-000000000002",
		"0197f0f0-0000-7000-8000-000000000003",
	];
	const html = show(
		"product",
		"changed",
		field("category_id", { before, after, afterName: "Lamps" }),
	);

	expect(textOf(html)).toBe("Category: no longer exists →  changed to Lamps");
});

test("the values of a new record wait for a click and have no arrow", () => {
	const html = show(
		"category",
		"created",
		field("active", { after: "true" }),
		field("name", { after: "Lamps" }),
	);

	expect(html).toContain("<details>");
	expect(textOf(html)).toBe("2 valuesName: LampsActive: Yes");
});

test("a deleted record shows what it had", () => {
	const html = show(
		"purchase",
		"deleted",
		field("number", { before: "PO-1" }),
		field("currency", { before: "PLN" }),
	);

	expect(textOf(html)).toBe("2 valuesNumber: PO-1Currency: PLN");
});

test("a single value is shown at once", () => {
	expect(show("account_role", "created", field("role", { after: "hr" }))).not.toContain(
		"<details>",
	);
});
