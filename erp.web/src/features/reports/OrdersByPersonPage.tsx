import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { ChevronLeft, ChevronRight } from "lucide-react";
import type {
	OrdersByPersonResponse,
	ReportWeekResponse,
	TotalOrdersResponse,
	WeekOrdersResponse,
} from "#/api/generated/models";
import { DataState } from "#/components/DataState";
import { dayText, MONTHS, partsOf } from "#/components/days";
import { IconButton } from "#/components/IconButton";
import { groupThousands, MoneyText } from "#/components/MoneyText";
import { Page } from "#/components/Page";
import { Section } from "#/components/Section";
import { buttonVariants } from "#/components/ui/button";
import { ordersByPersonQuery } from "#/features/reports/reportQueries";
import { weekStepsFrom, weeksText } from "#/features/reports/weeks";

/** The week is the last one of the report, as its Monday. */
type Props = { week: string; onChoose: (week: string) => void };

export function OrdersByPersonPage({ week, onChoose }: Props) {
	const report = useQuery(ordersByPersonQuery(week));
	return (
		<Page title="Orders by person" narrow>
			<p className="max-w-160">
				Orders that people added week by week, without the cancelled ones. The number under a bar is
				the change from the week before.
			</p>
			<WeekSteps week={week} onChoose={onChoose} />
			<div
				aria-busy={report.isPlaceholderData}
				className={report.isPlaceholderData ? "opacity-60" : undefined}
			>
				<DataState
					query={report}
					isEmpty={({ people }) => people.length === 0}
					empty="Nobody added an order in these weeks."
				>
					{(data) => <Report report={data} />}
				</DataState>
			</div>
		</Page>
	);
}

function WeekSteps({ week, onChoose }: Props) {
	const { previous, next, current } = weekStepsFrom(week);
	return (
		<nav aria-label="Weeks" className="flex flex-wrap items-center gap-2">
			{/* A button that has just become unavailable keeps the focus. */}
			<IconButton
				label="Previous 8 weeks"
				disabled={!previous}
				focusableWhenDisabled
				onClick={() => previous && onChoose(previous)}
			>
				<ChevronLeft aria-hidden />
			</IconButton>
			{/* As wide as the longest text, so the buttons stay under the mouse. */}
			<p
				role="status"
				className="w-56 text-center font-semibold max-sm:order-first max-sm:w-full max-sm:text-left"
			>
				{weeksText(week)}
			</p>
			<IconButton
				label="Next 8 weeks"
				disabled={!next}
				focusableWhenDisabled
				onClick={() => next && onChoose(next)}
			>
				<ChevronRight aria-hidden />
			</IconButton>
			<Link
				to="/reports/orders-by-person"
				search={{ week: current }}
				aria-current={week === current ? "true" : undefined}
				className={cn(
					buttonVariants({ variant: "outline" }),
					"aria-[current]:border-primary aria-[current]:text-primary",
				)}
			>
				Current week
			</Link>
		</nav>
	);
}

function Report({ report: { weeks, people, total } }: { report: OrdersByPersonResponse }) {
	const largest = Math.max(...people.flatMap(({ weeks }) => weeks.map(({ orders }) => orders)));
	return (
		<div className="grid gap-5">
			<Section title="All orders">
				<PersonWeeks
					label="All orders"
					added={total}
					weeks={weeks}
					largest={Math.max(...total.weeks.map(({ orders }) => orders))}
				/>
			</Section>
			<Section title="Each person">
				<ul aria-label="Each person" className="-my-3 divide-y">
					{people.map((person) => (
						<li key={person.id} className="py-3">
							{/* One scale for all of them, so the bars of two people can be compared. */}
							<PersonWeeks
								label={person.name}
								name={person.name}
								added={person}
								weeks={weeks}
								largest={largest}
							/>
						</li>
					))}
				</ul>
			</Section>
		</div>
	);
}

type PersonProps = {
	label: string;
	/** Left out under a heading that already says it. */
	name?: string;
	added: TotalOrdersResponse;
	weeks: ReportWeekResponse[];
	/** The number of orders with the highest bar. */
	largest: number;
};

function PersonWeeks({
	label,
	name,
	added: { orders, net, weeks: counts },
	weeks,
	largest,
}: PersonProps) {
	return (
		<div className="grid items-end gap-x-8 gap-y-3 md:grid-cols-[minmax(0,14rem)_minmax(0,44rem)]">
			<div className="grid gap-0.5 md:self-center">
				{name && <h3 className="text-base wrap-anywhere">{name}</h3>}
				<p>
					{groupThousands(String(orders))} {orders === 1 ? "order" : "orders"}
				</p>
				<p className="text-muted-foreground">
					<MoneyText value={net} />
				</p>
			</div>
			<ol aria-label={`Weeks: ${label}`} className="grid grid-cols-8">
				{weeks.map((week, place) => (
					<WeekBar key={week.from} week={week} count={counts[place]} largest={largest} />
				))}
			</ol>
		</div>
	);
}

type BarProps = {
	week: ReportWeekResponse;
	count: WeekOrdersResponse | undefined;
	largest: number;
};

function WeekBar({ week: { from, to, finished }, count, largest }: BarProps) {
	const { orders, change } = count ?? { orders: 0, change: 0 };
	const { month, date } = partsOf(from);
	const range = `${dayText(from)} – ${dayText(to)}`;
	const changed = change === 0 ? "" : `${change > 0 ? "+" : "−"}${Math.abs(change)}`;
	return (
		<li title={range} className="group text-center">
			<span className="sr-only">
				{range}
				{!finished && " so far"}: {orders}
				{changed && `, ${changed} from the week before`}
			</span>
			<div aria-hidden>
				<div className="flex h-18 flex-col items-center justify-end border-b border-line">
					<span className={orders === 0 ? "text-muted-foreground" : "font-semibold"}>{orders}</span>
					{/* The number above takes a part of the height. */}
					<div
						className={cn(
							"w-6 rounded-t-sm group-hover:opacity-80",
							finished ? "bg-primary" : "bg-now",
						)}
						style={{ height: largest > 0 ? `${(orders / largest) * 3}rem` : 0 }}
					/>
				</div>
				<div className="h-5 pt-0.5 text-xs">{changed}</div>
				<div className="text-xs leading-4 text-muted-foreground">
					{date} <span className="max-sm:block">{MONTHS[month - 1]}</span>
				</div>
				{!finished && <div className="text-xs leading-4 font-semibold">so far</div>}
			</div>
		</li>
	);
}
