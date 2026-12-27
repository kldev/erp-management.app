import { createServerFn } from "@tanstack/react-start";
import {
	buildIdleStock,
	showDashboard,
	showIdleStock,
	showOrdersByPerson,
	showPurchases,
	showReceivables,
	showSales,
	showSalesGrowth,
	showStockValue,
} from "#/api/generated/endpoints/reports/reports";
import { pageParams } from "#/api/page";
import { idleStockSchema } from "#/features/reports/idleStock";
import { periodSchema, yearSchema } from "#/features/reports/period";
import { weekSchema } from "#/features/reports/weeks";

export const showSalesFn = createServerFn({ method: "GET" })
	.validator(periodSchema)
	.handler(({ data }) => showSales(data));

export const showSalesGrowthFn = createServerFn({ method: "GET" })
	.validator(yearSchema)
	.handler(({ data }) => showSalesGrowth(data));

export const showOrdersByPersonFn = createServerFn({ method: "GET" })
	.validator(weekSchema)
	.handler(({ data }) => showOrdersByPerson(data));

export const showPurchasesFn = createServerFn({ method: "GET" })
	.validator(periodSchema)
	.handler(({ data }) => showPurchases(data));

export const showIdleStockFn = createServerFn({ method: "GET" })
	.validator(idleStockSchema)
	.handler(({ data: { days, page } }) => showIdleStock({ days, ...pageParams(page) }));

/** The database stops it after 60 seconds, and this must not be faster. */
const BUILD_TIMEOUT_MS = 75_000;

export const buildIdleStockFn = createServerFn({ method: "POST" }).handler(() =>
	buildIdleStock({ timeoutMs: BUILD_TIMEOUT_MS }),
);

export const showStockValueFn = createServerFn({ method: "GET" }).handler(() => showStockValue());

export const showReceivablesFn = createServerFn({ method: "GET" }).handler(() => showReceivables());

export const showDashboardFn = createServerFn({ method: "GET" }).handler(() => showDashboard());
