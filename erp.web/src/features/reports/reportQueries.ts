import {
	keepPreviousData,
	queryOptions,
	useMutation,
	useMutationState,
	useQueryClient,
} from "@tanstack/react-query";
import type { IdleStockSearch } from "#/features/reports/idleStock";
import type { Period } from "#/features/reports/period";
import {
	buildIdleStockFn,
	showDashboardFn,
	showIdleStockFn,
	showOrdersByPersonFn,
	showPurchasesFn,
	showReceivablesFn,
	showSalesFn,
	showSalesGrowthFn,
	showStockValueFn,
} from "#/features/reports/reports.functions";

const REPORTS_KEY = ["reports"];

// The browser does not ask again for what has just come with the page.
const staleTime = 5_000;

export function salesQuery(period: Period) {
	return queryOptions({
		queryKey: [...REPORTS_KEY, "sales", period],
		queryFn: () => showSalesFn({ data: period }),
		// The last report stays in place until the next one comes.
		placeholderData: keepPreviousData,
		staleTime,
	});
}

export function salesGrowthQuery(year: number) {
	return queryOptions({
		queryKey: [...REPORTS_KEY, "sales-growth", year],
		queryFn: () => showSalesGrowthFn({ data: { year } }),
		placeholderData: keepPreviousData,
		staleTime,
	});
}

/** The last of the weeks, as its Monday. */
export function ordersByPersonQuery(week: string) {
	return queryOptions({
		queryKey: [...REPORTS_KEY, "orders-by-person", week],
		queryFn: () => showOrdersByPersonFn({ data: { week } }),
		placeholderData: keepPreviousData,
		staleTime,
	});
}

export function purchaseReportQuery(period: Period) {
	return queryOptions({
		queryKey: [...REPORTS_KEY, "purchases", period],
		queryFn: () => showPurchasesFn({ data: period }),
		placeholderData: keepPreviousData,
		staleTime,
	});
}

const IDLE_STOCK_KEY = [...REPORTS_KEY, "idle-stock"];

export function idleStockQuery({ days, page }: IdleStockSearch) {
	return queryOptions({
		queryKey: [...IDLE_STOCK_KEY, days ?? null, page ?? 1],
		queryFn: () => showIdleStockFn({ data: { days, page } }),
		placeholderData: keepPreviousData,
		staleTime,
	});
}

export function useBuildIdleStock() {
	const queryClient = useQueryClient();
	const { mutate } = useMutation({
		mutationKey: IDLE_STOCK_KEY,
		mutationFn: () => buildIdleStockFn(),
		// Also after an error: somebody else may have just built it, or the answer has been lost on the way.
		onSettled: () => queryClient.invalidateQueries({ queryKey: IDLE_STOCK_KEY }),
	});
	// Not from the mutation above: a person who opens another page and comes back still sees the same build.
	const last = useMutationState({ filters: { mutationKey: IDLE_STOCK_KEY } }).at(-1);
	return {
		build: () => mutate(),
		startedAt: last?.status === "pending" ? last.submittedAt : undefined,
		error: last?.error ?? null,
	};
}

export const stockValueQuery = queryOptions({
	queryKey: [...REPORTS_KEY, "stock-value"],
	queryFn: () => showStockValueFn(),
	staleTime,
});

export const receivablesQuery = queryOptions({
	queryKey: [...REPORTS_KEY, "receivables"],
	queryFn: () => showReceivablesFn(),
	staleTime,
});

export const dashboardQuery = queryOptions({
	queryKey: [...REPORTS_KEY, "dashboard"],
	queryFn: () => showDashboardFn(),
	staleTime,
});
