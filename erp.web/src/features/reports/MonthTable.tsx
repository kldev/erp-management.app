import type { MoneyBody } from "#/api/generated/models";
import { MoneyText } from "#/components/MoneyText";
import { Table } from "#/components/Table";
import { NetBar } from "#/features/reports/NetBar";
import { monthName } from "#/features/reports/period";

type Props = { label: string; months: { month: string; net: MoneyBody }[] };

/** The net total of each month of a report, with bars to compare them. */
export function MonthTable({ label, months }: Props) {
	const largest = Math.max(...months.map(({ net }) => Number(net.amount)));
	return (
		<div>
			<Table label={label} head={["Month", { name: "Net", className: "text-right" }]}>
				{months.map(({ month, net }) => (
					<tr key={month}>
						<td className="whitespace-nowrap">{monthName(month)}</td>
						<td className="w-full">
							<div className="flex items-center gap-4">
								<NetBar net={net} largest={largest} />
								<span className="min-w-40 text-right">
									<MoneyText value={net} />
								</span>
							</div>
						</td>
					</tr>
				))}
			</Table>
			<ul aria-label={label} className="md:hidden">
				{months.map(({ month, net }) => (
					<li key={month} className="grid gap-1 border-b py-2.5 last:border-b-0">
						<div className="flex flex-wrap justify-between gap-x-3">
							<span>{monthName(month)}</span>
							<MoneyText value={net} />
						</div>
						{Number(net.amount) > 0 && <NetBar net={net} largest={largest} />}
					</li>
				))}
			</ul>
		</div>
	);
}
