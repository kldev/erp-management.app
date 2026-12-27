import { useQuery } from "@tanstack/react-query";
import type { SalesReportResponse } from "#/api/generated/models";
import { groupThousands, MoneyText } from "#/components/MoneyText";
import { Section } from "#/components/Section";
import { CustomerName } from "#/features/customers/CustomerName";
import { Figures } from "#/features/reports/Figures";
import { MonthTable } from "#/features/reports/MonthTable";
import { PeriodReport } from "#/features/reports/PeriodReport";
import type { Period } from "#/features/reports/period";
import { other, productRow, Ranking, type Row } from "#/features/reports/Ranking";
import { salesQuery } from "#/features/reports/reportQueries";

type Props = { period: Period; onChoose: (period: Period) => void };

export function SalesReportPage({ period, onChoose }: Props) {
	return (
		<PeriodReport
			title="Sales"
			about="Sent and paid invoices by the day of issue, in PLN. An invoice in EUR counts at its own exchange rate."
			page="/reports/sales"
			period={period}
			query={useQuery(salesQuery(period))}
			onChoose={onChoose}
		>
			{(data) => <Report report={data} />}
		</PeriodReport>
	);
}

function Report({ report }: { report: SalesReportResponse }) {
	const { invoices, net, vat, gross, months, customers, otherCustomers } = report;
	return (
		<div className="grid gap-5">
			<Figures
				items={[
					{ name: "Net", value: <MoneyText value={net} /> },
					{ name: "VAT", value: <MoneyText value={vat} /> },
					{ name: "Gross", value: <MoneyText value={gross} /> },
					{ name: "Invoices", value: groupThousands(String(invoices)) },
				]}
			/>
			{invoices === 0 ? (
				<p>Nothing was sold in this period.</p>
			) : (
				<>
					<Section title="Net sales by month">
						<MonthTable label="Net sales by month" months={months} />
					</Section>
					<div className="grid gap-5 xl:grid-cols-2">
						<Ranking
							title="Largest customers"
							column="Customer"
							rows={[
								...customers.map(({ id, name, net }) => ({
									key: id,
									name: <CustomerName id={id}>{name}</CustomerName>,
									title: name,
									net,
								})),
								...other("Others", otherCustomers),
							]}
							total={net}
						/>
						<Ranking
							title="Largest products"
							column="Product"
							rows={productRows(report)}
							total={net}
						/>
					</div>
				</>
			)}
		</div>
	);
}

const productRows = ({ products, otherProducts, services }: SalesReportResponse): Row[] => [
	...products.map(productRow),
	...other("Others", otherProducts),
	...other("Services", services),
];
