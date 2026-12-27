import { z } from "zod";
import { addDays, dayInPoland, dayText, weekStart } from "#/components/days";
import { FIRST_DAY, periodDay } from "#/features/reports/period";

/** The API always answers with so many. */
const SHOWN = 8;

export const weekSchema = z.object({ week: periodDay });

/** Any day of the last week, in the address. A wrong one is left out instead of breaking the page. */
export const weekSearchSchema = z.object({
	week: periodDay
		.refine((day) => day >= FIRST_DAY)
		.optional()
		.catch(undefined),
});

/** Monday of the last week. A week that has not started yet has nothing to show. */
export const weekOf = ({ week }: { week?: string }, today = dayInPoland()) =>
	weekStart(week && week < today ? week : today);

/** Where one click leads from the weeks that end with this one. */
export function weekStepsFrom(week: string, today = dayInPoland()) {
	const current = weekStart(today);
	const previous = addDays(week, -7 * SHOWN);
	const next = addDays(week, 7 * SHOWN);
	return {
		previous: previous >= FIRST_DAY ? previous : undefined,
		// Fewer weeks further when there are not so many: the last one is never in the future.
		next: week < current ? earlierOf(next, current) : undefined,
		current,
	};
}

/** Days compare as texts. */
const earlierOf = (one: string, other: string) => (one < other ? one : other);

/** The first and the last day of all the weeks. */
export const weeksText = (week: string) =>
	`${dayText(addDays(week, -7 * (SHOWN - 1)))} – ${dayText(addDays(week, 6))}`;
