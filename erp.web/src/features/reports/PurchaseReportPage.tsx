import { useQuery } from "@tanstack/react-query";
import type { PurchaseReportResponse } from "#/api/generated/models";
import { groupThousands, MoneyText } from "#/components/MoneyText";
import { Section } from "#/components/Section";
import { Figures } from "#/features/reports/Figures";
import { MonthTable } from "#/features/reports/MonthTable";
import { PeriodReport } from "#/features/reports/PeriodReport";
import type { Period } from "#/features/reports/period";
import { other, productRow, Ranking } from "#/features/reports/Ranking";
import { purchaseReportQuery } from "#/features/reports/reportQueries";
import { SupplierName } from "#/features/suppliers/SupplierName";

type Props = { period: Period; onChoose: (period: Period) => void };

export function PurchaseReportPage({ period, onChoose }: Props) {
	return (
		<PeriodReport
			title="Received purchases"
			about="Net value of the goods by the day they were received, in PLN. These are not payments. A purchase in EUR counts at its own exchange rate."
			page="/reports/purchases"
			period={period}
			query={useQuery(purchaseReportQuery(period))}
			onChoose={onChoose}
		>
			{(data) => <Report report={data} />}
		</PeriodReport>
	);
}

function Report({ report }: { report: PurchaseReportResponse }) {
	const { purchases, supplierCount, net, months, suppliers, categories, products } = report;
	return (
		<div className="grid gap-5">
			<Figures
				items={[
					{ name: "Net", value: <MoneyText value={net} /> },
					{ name: "Purchases", value: groupThousands(String(purchases)) },
					{ name: "Suppliers", value: groupThousands(String(supplierCount)) },
				]}
			/>
			{purchases === 0 ? (
				<p>Nothing was received in this period.</p>
			) : (
				<>
					<Section title="Net purchases by month">
						<MonthTable label="Net purchases by month" months={months} />
					</Section>
					<div className="grid gap-5 xl:grid-cols-2">
						<Ranking
							title="Largest suppliers"
							column="Supplier"
							rows={[
								...suppliers.map(({ id, name, net }) => ({
									key: id,
									name: <SupplierName id={id}>{name}</SupplierName>,
									title: name,
									net,
								})),
								...other("Others", report.otherSuppliers),
							]}
							total={net}
						/>
						<Ranking
							title="Largest categories"
							column="Category"
							rows={[
								...categories.map(({ id, name, net }) => ({ key: id, name, title: name, net })),
								...other("Others", report.otherCategories),
							]}
							total={net}
						/>
					</div>
					<Ranking
						title="Largest products"
						column="Product"
						rows={[...products.map(productRow), ...other("Others", report.otherProducts)]}
						total={net}
					/>
				</>
			)}
		</div>
	);
}
