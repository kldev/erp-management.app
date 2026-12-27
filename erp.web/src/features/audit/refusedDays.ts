import { placeErrors } from "#/api/placeErrors";

const WRONG_DAYS = "Choose days in the years 2000 to 2099, the last one not before the first.";

/** Why the server refused the days of a filter. `onlyDays` when nothing else is wrong, so the fields say it all. */
export function refusedDays(error: unknown) {
	const { texts, rest } = placeErrors(error, ["from", "to"], {
		texts: { "general.out_of_range": WRONG_DAYS },
	});
	return { texts, onlyDays: Boolean(error) && rest == null };
}
