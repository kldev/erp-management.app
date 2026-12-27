import { useQuery } from "@tanstack/react-query";
import type { CategoryValueResponse, StockValueResponse } from "#/api/generated/models";
import { DataState } from "#/components/DataState";
import { groupThousands, MoneyText } from "#/components/MoneyText";
import { Page } from "#/components/Page";
import { Panel } from "#/components/Panel";
import { Table } from "#/components/Table";
import { Figures } from "#/features/reports/Figures";
import { stockValueQuery } from "#/features/reports/reportQueries";

export function StockValuePage() {
	const report = useQuery(stockValueQuery);
	return (
		<Page title="Stock value" narrow>
			<p className="max-w-160">
				Everything in the warehouse now, at the current cost from the catalog. This is an estimate,
				not an accounting valuation.
			</p>
			<DataState
				query={report}
				isEmpty={({ categories }) => categories.length === 0}
				empty="There are no goods in the warehouse."
			>
				{(data) => (
					<>
						<Figures
							items={[
								{ name: "Value", value: <MoneyText value={data.value} /> },
								{ name: "Products", value: groupThousands(String(data.products)) },
								{ name: "Pieces", value: groupThousands(String(data.pieces)) },
							]}
						/>
						<Panel>
							<ValueTable report={data} />
							<ValueList report={data} />
						</Panel>
					</>
				)}
			</DataState>
		</Page>
	);
}

type Sums = Pick<CategoryValueResponse, "products" | "pieces" | "value">;

const RIGHT = "text-right whitespace-nowrap";

function ValueTable({ report }: { report: StockValueResponse }) {
	return (
		<Table
			label="Stock value"
			head={[
				"Category",
				{ name: "Products", className: "text-right" },
				{ name: "Pieces", className: "text-right" },
				{ name: "Value", className: "text-right" },
			]}
		>
			{report.categories.map((category) => (
				<tr key={category.id}>
					<td className="w-full wrap-anywhere">{category.name}</td>
					<SumCells sums={category} />
				</tr>
			))}
			<tr data-total>
				<td>Total</td>
				<SumCells sums={report} />
			</tr>
		</Table>
	);
}

function SumCells({ sums: { products, pieces, value } }: { sums: Sums }) {
	return (
		<>
			<td className={RIGHT}>{groupThousands(String(products))}</td>
			<td className={RIGHT}>{groupThousands(String(pieces))}</td>
			<td className={RIGHT}>
				<MoneyText value={value} />
			</td>
		</>
	);
}

function ValueList({ report }: { report: StockValueResponse }) {
	return (
		<ul aria-label="Stock value" className="md:hidden">
			{report.categories.map((category) => (
				<ValueItem key={category.id} name={category.name} sums={category} />
			))}
			<ValueItem name="Total" sums={report} />
		</ul>
	);
}

function ValueItem({ name, sums: { products, pieces, value } }: { name: string; sums: Sums }) {
	return (
		<li className="grid gap-0.5 border-b py-2.5 last:border-b-0">
			<div className="flex flex-wrap items-start justify-between gap-x-3 font-semibold">
				<span className="wrap-anywhere">{name}</span>
				<MoneyText value={value} />
			</div>
			<span className="text-muted-foreground">
				Products: {groupThousands(String(products))}, pieces: {groupThousands(String(pieces))}
			</span>
		</li>
	);
}
