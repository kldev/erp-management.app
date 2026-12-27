import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { ChevronLeft, ChevronRight, TrendingDown, TrendingUp } from "lucide-react";
import type { MonthGrowthResponse, SalesGrowthResponse } from "#/api/generated/models";
import { DataState } from "#/components/DataState";
import { dayInPoland } from "#/components/days";
import { IconButton } from "#/components/IconButton";
import { groupThousands, MoneyText } from "#/components/MoneyText";
import { Page } from "#/components/Page";
import { Panel } from "#/components/Panel";
import { Table } from "#/components/Table";
import { buttonVariants } from "#/components/ui/button";
import { Figures } from "#/features/reports/Figures";
import { NetBar } from "#/features/reports/NetBar";
import { FIRST_YEAR, monthName, monthOf } from "#/features/reports/period";
import { salesGrowthQuery } from "#/features/reports/reportQueries";

type Props = { year: number; onChoose: (year: number) => void };

export function SalesGrowthPage({ year, onChoose }: Props) {
	const report = useQuery(salesGrowthQuery(year));
	return (
		<Page title="Sales growth" narrow>
			<p className="max-w-160">
				Net sales of each month in PLN, compared with the month before. January is compared with
				December.
			</p>
			<YearSteps year={year} onChoose={onChoose} />
			<div
				aria-busy={report.isPlaceholderData}
				className={report.isPlaceholderData ? "opacity-60" : undefined}
			>
				<DataState
					query={report}
					isEmpty={({ months }) => months.length === 0}
					empty="There are no sales to compare in this year."
				>
					{(data) => <Report report={data} />}
				</DataState>
			</div>
		</Page>
	);
}

function YearSteps({ year, onChoose }: Props) {
	const current = Number(dayInPoland().slice(0, 4));
	return (
		<nav aria-label="Years" className="flex flex-wrap items-center gap-2">
			{/* A button that has just become unavailable keeps the focus. */}
			<IconButton
				label="Previous year"
				disabled={year <= FIRST_YEAR}
				focusableWhenDisabled
				onClick={() => onChoose(year - 1)}
			>
				<ChevronLeft aria-hidden />
			</IconButton>
			<p role="status" className="w-16 text-center font-semibold">
				{year}
			</p>
			<IconButton
				label="Next year"
				disabled={year >= current}
				focusableWhenDisabled
				onClick={() => onChoose(year + 1)}
			>
				<ChevronRight aria-hidden />
			</IconButton>
			<Link
				to="/reports/sales-growth"
				search={{ year: current }}
				className={cn(
					buttonVariants({ variant: "outline" }),
					"aria-[current]:border-primary aria-[current]:text-primary",
				)}
			>
				Current year
			</Link>
		</nav>
	);
}

function Report({ report: { year, net, months } }: { report: SalesGrowthResponse }) {
	const largest = Math.max(...months.map((month) => Number(month.net.amount)));
	return (
		<div className="grid gap-5">
			<Figures items={[{ name: `Net in ${year}`, value: <MoneyText value={net} /> }]} />
			<Panel>
				<Table
					label="Sales growth"
					head={[
						"Month",
						{ name: "Net", className: "text-right" },
						{ name: "Change", className: "text-right" },
						{ name: "Change in %", className: "text-right" },
					]}
				>
					{months.map((month) => (
						<tr key={month.month}>
							<td className="whitespace-nowrap">
								<MonthLink month={month} />
							</td>
							<td className="w-full">
								<div className="flex items-center gap-4">
									<NetBar net={month.net} largest={largest} />
									<span className="min-w-36 text-right">
										<MoneyText value={month.net} />
									</span>
								</div>
							</td>
							<td className="text-right whitespace-nowrap">
								{month.change ? signed(month.change.amount) : "–"}
							</td>
							<td className="text-right whitespace-nowrap">
								<Percent value={month.changePercent} />
							</td>
						</tr>
					))}
				</Table>
				<ul aria-label="Sales growth" className="md:hidden">
					{months.map((month) => (
						<li key={month.month} className="grid gap-1 border-b py-2.5 last:border-b-0">
							<div className="flex flex-wrap justify-between gap-x-3">
								<MonthLink month={month} />
								<MoneyText value={month.net} />
							</div>
							<NetBar net={month.net} largest={largest} />
							<div className="flex flex-wrap justify-between gap-x-3">
								<span className="text-muted-foreground">
									Change: {month.change ? signed(month.change.amount) : "–"}
								</span>
								<Percent value={month.changePercent} />
							</div>
						</li>
					))}
				</ul>
			</Panel>
		</div>
	);
}

/** Leads to what was sold in that month. */
function MonthLink({ month: { month, finished } }: { month: MonthGrowthResponse }) {
	return (
		<>
			<Link
				to="/reports/sales"
				search={monthOf(month)}
				className="font-medium text-primary hover:underline"
			>
				{monthName(month)}
			</Link>
			{!finished && <span className="text-muted-foreground"> so far</span>}
		</>
	);
}

/** The sign says the same as the color and the arrow. */
function Percent({ value }: { value: string | null }) {
	if (value === null) {
		return "–";
	}
	const change = Number(value);
	const Arrow = change < 0 ? TrendingDown : TrendingUp;
	return (
		<span
			className={cn(
				"inline-flex items-center gap-1.5 font-semibold",
				change > 0 && "text-primary",
				change < 0 && "text-destructive",
			)}
		>
			{change !== 0 && <Arrow aria-hidden className="size-4" />}
			{signed(value)}%
		</span>
	);
}

/** A real minus is as wide as the plus. */
function signed(amount: string) {
	const text = groupThousands(amount.replace("-", ""));
	return Number(amount) === 0 ? text : `${amount.startsWith("-") ? "−" : "+"}${text}`;
}
