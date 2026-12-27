import { readFileSync } from "node:fs";
import { expect, test } from "vitest";
import { RecordType } from "#/api/generated/models";
import { fieldText, inOrder, isNamed } from "#/texts/audit";

const TABLES: Record<RecordType, string> = {
	account: "accounts",
	account_role: "account_roles",
	category: "categories",
	product: "products",
	customer: "customers",
	supplier: "suppliers",
	order: "orders",
	invoice: "invoices",
	export_evidence: "export_evidence",
	purchase: "purchase_orders",
};

/** A test of the API keeps this file equal to the database. */
const followed: Record<string, string[]> = JSON.parse(
	readFileSync(new URL("../../../erp.api/followed-columns.json", import.meta.url), "utf8"),
);

test("every table of the history is a kind of a record", () => {
	expect(Object.values(TABLES).toSorted()).toEqual(Object.keys(followed).toSorted());
});

test.each(Object.values(RecordType))("every followed column of %s has a name", (type) => {
	const columns = followed[TABLES[type]] ?? [];

	expect(columns.filter((column) => !isNamed(type, column))).toEqual([]);
	const names = columns.map((column) => fieldText(type, column).name);
	expect(new Set(names).size).toBe(names.length);
});

test("an unknown field keeps its name from the database and comes last", () => {
	expect(fieldText("category", "color")).toEqual({ name: "color", kind: "text" });

	const changes = ["color", "active", "name"].map((field) => ({ field }));
	expect(inOrder("category", changes).map(({ field }) => field)).toEqual([
		"name",
		"active",
		"color",
	]);
});
