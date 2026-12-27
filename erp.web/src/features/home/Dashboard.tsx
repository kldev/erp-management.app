import type { UseQueryResult } from "@tanstack/react-query";
import { type LinkOptions, linkOptions } from "@tanstack/react-router";
import {
	Boxes,
	ChartNoAxesColumn,
	ClipboardCheck,
	FileClock,
	FilePen,
	FilePlus,
	FileSearch,
	HandCoins,
	type LucideIcon,
	PackageMinus,
	PackagePlus,
	Truck,
} from "lucide-react";
import { type ReactNode, useId } from "react";
import type { DashboardResponse, MoneyBody } from "#/api/generated/models";
import { DataState } from "#/components/DataState";
import { groupThousands, MoneyText } from "#/components/MoneyText";
import { type Area, Tile, type TileProps } from "#/features/home/Tile";

/** What waits for this person. Each number leads to the list on which it was counted. */
export function Dashboard({ query }: { query: UseQueryResult<DashboardResponse> }) {
	const heading = useId();
	return (
		<section aria-labelledby={heading} className="grid gap-2.5">
			<h2 id={heading} className="text-base">
				Today
			</h2>
			<DataState query={query}>
				{(data) => (
					<ul className="grid gap-2 sm:grid-cols-2 sm:gap-3 lg:grid-cols-3 xl:grid-cols-4 2xl:grid-cols-5">
						{tilesOf(data).map((tile) => (
							<li key={tile.name}>
								<Tile {...tile} />
							</li>
						))}
					</ul>
				)}
			</DataState>
		</section>
	);
}

/**
 * The tiles of one part of the company are next to each other. The server leaves out, with a null, what this person may
 * not see. Zero stays: nothing waits is an answer too.
 */
export function tilesOf(data: DashboardResponse): TileProps[] {
	const count = (
		area: Area,
		name: string,
		icon: LucideIcon,
		number: number | null,
		link: LinkOptions,
		late?: { note: ReactNode },
	): TileProps[] =>
		number === null
			? []
			: [
					{
						area,
						name,
						icon,
						link,
						value: groupThousands(String(number)),
						note: number === 0 ? "Nothing waits" : late?.note,
						tone: number === 0 ? "quiet" : late && "late",
					},
				];
	const amount = (
		area: Area,
		name: string,
		icon: LucideIcon,
		value: MoneyBody | null,
		link: LinkOptions,
		note: string,
	): TileProps[] =>
		value
			? [{ area, name, icon, link, value: <MoneyText value={value} />, note, size: "amount" }]
			: [];
	const { overdueInvoices: overdue } = data;
	return [
		...amount(
			"sales",
			"Sales this month",
			ChartNoAxesColumn,
			data.salesThisMonth,
			linkOptions({ to: "/reports/sales" }),
			"Net",
		),
		...count(
			"sales",
			"Orders to ship",
			Truck,
			data.ordersToShip,
			linkOptions({ to: "/orders", search: { status: "pending" } }),
		),
		...amount(
			"invoicing",
			"Receivables",
			HandCoins,
			data.receivables,
			linkOptions({ to: "/reports/receivables" }),
			"Gross, all unpaid invoices",
		),
		...count(
			"invoicing",
			"Orders without an invoice",
			FilePlus,
			data.ordersToInvoice,
			linkOptions({ to: "/orders", search: { invoiced: false } }),
		),
		...count(
			"invoicing",
			"Drafts of invoices",
			FilePen,
			data.invoiceDrafts,
			linkOptions({ to: "/invoices", search: { status: "draft" } }),
		),
		...count(
			"invoicing",
			"Overdue invoices",
			FileClock,
			overdue?.count ?? null,
			linkOptions({ to: "/invoices", search: { status: "overdue" } }),
			overdue
				? {
						note: (
							<>
								<MoneyText value={overdue.gross} /> gross
							</>
						),
					}
				: undefined,
		),
		...count(
			"invoicing",
			"Invoices without evidence of export",
			FileSearch,
			data.invoicesWithoutEvidence,
			linkOptions({ to: "/invoices", search: { status: "no_evidence" } }),
		),
		...count(
			"purchasing",
			"Purchases to approve",
			ClipboardCheck,
			data.purchasesToApprove,
			linkOptions({ to: "/purchases", search: { status: "submitted" } }),
		),
		...count(
			"purchasing",
			"Purchases to receive",
			PackagePlus,
			data.purchasesToReceive,
			linkOptions({ to: "/purchases", search: { status: "approved" } }),
		),
		...count(
			"warehouse",
			"Products low on stock",
			PackageMinus,
			data.productsLowOnStock,
			linkOptions({ to: "/products", search: { stock: "low" } }),
		),
		...amount(
			"warehouse",
			"Stock value",
			Boxes,
			data.stockValue,
			linkOptions({ to: "/reports/stock-value" }),
			"At the current cost",
		),
	];
}
