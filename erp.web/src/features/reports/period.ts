import { z } from "zod";
import {
	addDays,
	addMonths,
	dayInPoland,
	dayText,
	MONTH_NAMES,
	partsOf,
	readDay,
} from "#/components/days";

/** Days of a report with both ends, as in the API. */
export type Period = { from: string; to: string };

/** One day, as in the API. */
export const periodDay = z
	.string()
	.regex(/^\d{4}-\d\d-\d\d$/)
	.refine((text) => readDay(text) !== undefined);

/** The period in the address. A wrong day is left out instead of breaking the page. */
export const periodSearchSchema = z.object({
	from: periodDay.optional().catch(undefined),
	to: periodDay.optional().catch(undefined),
});

export const periodSchema = z.object({
	from: periodDay,
	to: periodDay,
}) satisfies z.ZodType<Period>;

/** Half of a period says nothing, so then it is the current month too. */
export function periodOf({ from, to }: Partial<Period>, today = dayInPoland()): Period {
	return from && to ? { from, to } : monthOf(today);
}

/** The API refuses days before it. */
export const FIRST_YEAR = 2000;
export const FIRST_DAY = `${FIRST_YEAR}-01-01`;

/** Where one click leads from this period. There is no next month before it comes. */
export function stepsFrom({ from, to }: Period, today = dayInPoland()) {
	const previous = monthOf(addMonths(from, -1));
	const next = monthOf(addMonths(to, 1));
	const current = monthOf(today);
	const year = from.slice(0, 4);
	return {
		previous: previous.from >= FIRST_DAY ? previous : undefined,
		next: next.from <= today ? next : undefined,
		current,
		year: {
			name: year,
			period: {
				from: `${year}-01-01`,
				// Without the months that have not come yet.
				to: year === today.slice(0, 4) ? current.to : `${year}-12-31`,
			},
		},
	};
}

export const isSamePeriod = (one: Period, other: Period) =>
	one.from === other.from && one.to === other.to;

/** The name of the month of this day, e.g. February 2028. */
export function monthName(day: string) {
	const { year, month } = partsOf(day);
	return `${MONTH_NAMES[month - 1]} ${year}`;
}

/** A full month has a name, and other periods have their two days. */
export function periodText(period: Period) {
	return isSamePeriod(period, monthOf(period.from))
		? monthName(period.from)
		: `${dayText(period.from)} – ${dayText(period.to)}`;
}

const year = z.number().int().min(FIRST_YEAR).max(2099);

/** The year in the address. A wrong one is left out instead of breaking the page. */
export const yearSearchSchema = z.object({ year: year.optional().catch(undefined) });

export const yearSchema = z.object({ year });

export const yearOf = ({ year }: { year?: number }, today = dayInPoland()) =>
	year ?? Number(today.slice(0, 4));

export function monthOf(day: string): Period {
	const from = `${day.slice(0, 7)}-01`;
	return { from, to: addDays(addMonths(from, 1), -1) };
}
