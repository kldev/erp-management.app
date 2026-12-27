import type { ChangeAction, RecordType, SessionState } from "#/api/generated/models";
import { ACCOUNT_STATUS_NAMES } from "#/texts/accounts";
import { VAT_CATEGORY_NAMES } from "#/texts/catalog";
import { COUNTRY_NAMES } from "#/texts/countries";
import { CUSTOMER_KIND_NAMES } from "#/texts/customers";
import { EVIDENCE_KIND_NAMES, INVOICE_STATE_NAMES } from "#/texts/invoices";
import { ORDER_STATUS_NAMES } from "#/texts/orders";
import { PURCHASE_STATUS_NAMES } from "#/texts/purchases";
import { ROLE_NAMES } from "#/texts/roles";

export const RECORD_NAMES: Record<RecordType, string> = {
	account: "Account",
	account_role: "Role of an account",
	category: "Category",
	product: "Product",
	customer: "Customer",
	supplier: "Supplier",
	order: "Order",
	invoice: "Invoice",
	export_evidence: "Evidence of export",
	purchase: "Purchase",
};

export const ACTION_NAMES: Record<ChangeAction, string> = {
	created: "Created",
	changed: "Changed",
	deleted: "Deleted",
};

export const SESSION_STATE_NAMES: Record<SessionState, string> = {
	active: "Active",
	ended: "Ended",
	expired: "Expired",
};

/** How to show a value, which the history has only as a text. */
export type FieldKind =
	| "text"
	/** An amount or a quantity. Its currency is another field, and may not have changed. */
	| "number"
	| "day"
	| "time"
	| "yes-no"
	/** An identifier, shown as the name of what it points at. */
	| "record"
	| { names: Record<string, string> };

export type FieldText = { name: string; kind: FieldKind };

const text = (name: string): FieldText => ({ name, kind: "text" });
const number = (name: string): FieldText => ({ name, kind: "number" });
const day = (name: string): FieldText => ({ name, kind: "day" });
const time = (name: string): FieldText => ({ name, kind: "time" });
const yesNo = (name: string): FieldText => ({ name, kind: "yes-no" });
const record = (name: string): FieldText => ({ name, kind: "record" });
const oneOf = (name: string, names: Record<string, string>): FieldText => ({
	name,
	kind: { names },
});

const COMPANY = {
	tax_country: oneOf("Tax country", COUNTRY_NAMES),
	tax_number: text("Tax number"),
	email: text("E-mail"),
	phone: text("Phone"),
};

const ADDRESS = {
	street: text("Street"),
	postal_code: text("Postal code"),
	city: text("City"),
	country: oneOf("Country", COUNTRY_NAMES),
};

const RATE = {
	exchange_rate: text("Exchange rate"),
	exchange_rate_table: text("NBP table"),
	exchange_rate_date: day("Exchange rate of"),
};

/** The columns of the history as people call them, in the order in which they are shown. */
const FIELDS: Record<RecordType, Record<string, FieldText>> = {
	account: {
		name: text("Name"),
		email: text("E-mail"),
		status: oneOf("Status", ACCOUNT_STATUS_NAMES),
		password_changed_at: time("Password changed"),
	},
	account_role: { role: oneOf("Role", ROLE_NAMES) },
	category: { name: text("Name"), active: yesNo("Active") },
	product: {
		sku: text("SKU"),
		name: text("Name"),
		description: text("Description"),
		category_id: record("Category"),
		price: number("Price"),
		price_currency: text("Currency of the price"),
		cost: number("Cost"),
		cost_currency: text("Currency of the cost"),
		vat_category: oneOf("VAT category", VAT_CATEGORY_NAMES),
		low_stock_threshold: number("Low stock threshold"),
		active: yesNo("Active"),
	},
	customer: {
		kind: oneOf("Kind", CUSTOMER_KIND_NAMES),
		name: text("Name"),
		...COMPANY,
		...ADDRESS,
		active: yesNo("Active"),
	},
	supplier: { name: text("Name"), ...COMPANY, ...ADDRESS, active: yesNo("Active") },
	order: {
		number: text("Number"),
		status: oneOf("Status", ORDER_STATUS_NAMES),
		customer_id: record("Customer"),
		net_total: number("Net total"),
		currency: text("Currency"),
		...RATE,
		pickup: yesNo("Pickup"),
		...ADDRESS,
		shipped_at: time("Shipped"),
		delivered_at: time("Delivered"),
		cancelled_at: time("Cancelled"),
	},
	invoice: {
		number: text("Number"),
		status: oneOf("Status", INVOICE_STATE_NAMES),
		customer_id: record("Customer"),
		order_id: record("Order"),
		issue_date: day("Issue date"),
		due_date: day("Due date"),
		net_total: number("Net total"),
		vat_total: number("VAT total"),
		gross_total: number("Gross total"),
		currency: text("Currency"),
		...RATE,
		delivery_country: oneOf("Country of delivery", COUNTRY_NAMES),
		buyer_kind: oneOf("Kind of the buyer", CUSTOMER_KIND_NAMES),
		buyer_name: text("Name of the buyer"),
		buyer_tax_country: oneOf("Tax country of the buyer", COUNTRY_NAMES),
		buyer_tax_number: text("Tax number of the buyer"),
		buyer_street: text("Street of the buyer"),
		buyer_postal_code: text("Postal code of the buyer"),
		buyer_city: text("City of the buyer"),
		buyer_country: oneOf("Country of the buyer", COUNTRY_NAMES),
		paid_at: time("Paid"),
		cancelled_at: time("Cancelled"),
	},
	export_evidence: {
		invoice_id: record("Invoice"),
		kind: oneOf("Kind", EVIDENCE_KIND_NAMES),
		document_number: text("Number of the document"),
		document_date: day("Date of the document"),
	},
	purchase: {
		number: text("Number"),
		status: oneOf("Status", PURCHASE_STATUS_NAMES),
		supplier_id: record("Supplier"),
		author_id: record("Author"),
		net_total: number("Net total"),
		currency: text("Currency"),
		...RATE,
		submitted_at: time("Submitted"),
		approved_by: record("Approved by"),
		approved_at: time("Approved"),
		received_by: record("Received by"),
		received_at: time("Received"),
		cancelled_at: time("Cancelled"),
	},
};

/** A field added to the database before it gets a name here is still shown, under the name it has there. */
export function fieldText(type: RecordType, field: string): FieldText {
	return FIELDS[type][field] ?? text(field);
}

/** In the order above. Fields without a name come last. */
export function inOrder<T extends { field: string }>(type: RecordType, changes: T[]): T[] {
	const order = Object.keys(FIELDS[type]);
	const place = ({ field }: T) => (order.includes(field) ? order.indexOf(field) : order.length);
	return changes.toSorted((one, other) => place(one) - place(other));
}

export const isNamed = (type: RecordType, field: string) => field in FIELDS[type];
