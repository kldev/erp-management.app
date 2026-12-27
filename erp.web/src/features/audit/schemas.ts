import { z } from "zod";
import { RecordType } from "#/api/generated/models";
import { pageSchema } from "#/api/page";
import { readDay } from "#/components/days";

/** As in the API. A day that no calendar has is left out like any other wrong value. */
const day = z
	.string()
	.regex(/^\d{4}-\d\d-\d\d$/)
	.refine((text) => readDay(text) !== undefined)
	.optional()
	.catch(undefined);

/** Filters of the list, kept in the address. A wrong value is left out instead of breaking the page. */
export const changeFiltersSchema = z.object({
	record: z.enum(RecordType).optional().catch(undefined),
	/** Comes from the card of a record, together with its kind. */
	recordId: z.guid().optional().catch(undefined),
	personId: z.guid().optional().catch(undefined),
	from: day,
	to: day,
	page: pageSchema.catch(undefined),
});

export type ChangeFilters = z.infer<typeof changeFiltersSchema>;

export const signInFiltersSchema = changeFiltersSchema.omit({ record: true, recordId: true });

export type SignInFilters = z.infer<typeof signInFiltersSchema>;

/** The days of a filter, each of which may be missing. */
export type Days = Pick<ChangeFilters, "from" | "to">;
