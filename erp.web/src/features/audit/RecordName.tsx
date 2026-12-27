import { Link } from "@tanstack/react-router";
import type { ChangeResponse } from "#/api/generated/models";

const LINK = "font-semibold wrap-anywhere text-primary hover:underline";

/** The current name of a changed record. It leads to its card, if there is one. */
export function RecordName({ change }: { change: ChangeResponse }) {
	const { record, recordId, recordName, recordExists, changes } = change;
	if (!recordExists) {
		return <span className="text-muted-foreground italic">no longer exists</span>;
	}
	const name = recordName ?? "Draft";
	switch (record) {
		case "account":
		case "account_role":
			return (
				<Link to="/accounts/$accountId" params={{ accountId: recordId }} className={LINK}>
					{name}
				</Link>
			);
		case "product":
			return (
				<Link to="/products/$productId" params={{ productId: recordId }} className={LINK}>
					{name}
				</Link>
			);
		case "customer":
			return (
				<Link to="/customers/$customerId" params={{ customerId: recordId }} className={LINK}>
					{name}
				</Link>
			);
		case "supplier":
			return (
				<Link to="/suppliers/$supplierId" params={{ supplierId: recordId }} className={LINK}>
					{name}
				</Link>
			);
		case "order":
			return (
				<Link to="/orders/$orderId" params={{ orderId: recordId }} className={LINK}>
					{name}
				</Link>
			);
		case "invoice":
			return <InvoiceCard id={recordId}>{name}</InvoiceCard>;
		case "export_evidence": {
			// Evidence is a part of the page of its invoice.
			const invoiceId = changes.find(({ field }) => field === "invoice_id")?.after;
			return invoiceId ? <InvoiceCard id={invoiceId}>{name}</InvoiceCard> : name;
		}
		case "purchase":
			return (
				<Link to="/purchases/$purchaseId" params={{ purchaseId: recordId }} className={LINK}>
					{name}
				</Link>
			);
		// All of them are on one page.
		case "category":
			return <span className="wrap-anywhere">{name}</span>;
	}
}

function InvoiceCard({ id, children }: { id: string; children: string }) {
	return (
		<Link to="/invoices/$invoiceId" params={{ invoiceId: id }} className={LINK}>
			{children}
		</Link>
	);
}
