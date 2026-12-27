import { keepPreviousData, queryOptions } from "@tanstack/react-query";
import {
	countChangesFn,
	countSignInsFn,
	listChangesFn,
	listSignInsFn,
} from "#/features/audit/audit.functions";
import type { ChangeFilters, SignInFilters } from "#/features/audit/schemas";

const CHANGES_KEY = ["changes"];
const SIGN_INS_KEY = ["sign-ins"];

/** Every change in the application adds to it, so it is read again whenever the page is opened. */
export function changesQuery(filters: ChangeFilters) {
	return queryOptions({
		queryKey: [...CHANGES_KEY, "list", filters],
		queryFn: () => listChangesFn({ data: filters }),
		// The rows stay in place until the next ones come.
		placeholderData: keepPreviousData,
		// The browser does not ask again for what has just come with the page.
		staleTime: 5_000,
	});
}

/** The same for every page of the list. */
export function changesTotalQuery({ page, ...filters }: ChangeFilters) {
	return {
		queryKey: [...CHANGES_KEY, "total", filters],
		queryFn: () => countChangesFn({ data: filters }),
	};
}

export function signInsQuery(filters: SignInFilters) {
	return queryOptions({
		queryKey: [...SIGN_INS_KEY, "list", filters],
		queryFn: () => listSignInsFn({ data: filters }),
		placeholderData: keepPreviousData,
		staleTime: 5_000,
	});
}

export function signInsTotalQuery({ page, ...filters }: SignInFilters) {
	return {
		queryKey: [...SIGN_INS_KEY, "total", filters],
		queryFn: () => countSignInsFn({ data: filters }),
	};
}
