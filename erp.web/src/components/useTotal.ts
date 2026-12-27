import { hashKey, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import type { TotalResponse } from "#/api/generated/models";

/** Its key has the filters of the list and not the page. */
export type TotalQuery = {
	queryKey: readonly unknown[];
	queryFn: () => Promise<TotalResponse>;
};

/** Counts only when asked, and forgets it as soon as the filters change. */
export function useTotal(query: TotalQuery) {
	const current = hashKey(query.queryKey);
	const [asked, setAsked] = useState<string>();
	// Otherwise going back to the earlier filters would count again without asking.
	if (asked !== undefined && asked !== current) {
		setAsked(undefined);
	}
	const isAsked = asked === current;
	const { data, error, isFetching, refetch } = useQuery({
		...query,
		enabled: isAsked,
		// Only a click or a change of the data counts again, never a return to the window.
		staleTime: Number.POSITIVE_INFINITY,
		gcTime: 0,
	});
	return {
		total: isAsked ? data?.total : undefined,
		error: isAsked ? error : null,
		isCounting: isFetching,
		count: () => {
			if (isAsked) {
				refetch();
			} else {
				setAsked(current);
			}
		},
	};
}
