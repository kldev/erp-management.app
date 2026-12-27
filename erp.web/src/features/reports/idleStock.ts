import { z } from "zod";
import { pageSchema } from "#/api/page";

/** The API knows no other ones. */
export const IDLE_DAYS = [90, 180, 365] as const;

const days = z.literal(IDLE_DAYS).optional();

export const idleStockSchema = z.object({ days, page: pageSchema });

/** In the address. A wrong value is left out instead of breaking the page. */
export const idleStockSearchSchema = z.object({
	days: days.catch(undefined),
	page: pageSchema.catch(undefined),
});

export type IdleStockSearch = z.infer<typeof idleStockSearchSchema>;
