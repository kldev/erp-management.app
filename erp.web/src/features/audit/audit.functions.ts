import { createServerFn } from "@tanstack/react-start";
import {
	countChanges,
	countSignIns,
	listChanges,
	listSignIns,
} from "#/api/generated/endpoints/audit/audit";
import { pageParams } from "#/api/page";
import { changeFiltersSchema, signInFiltersSchema } from "#/features/audit/schemas";

export const listChangesFn = createServerFn({ method: "GET" })
	.validator(changeFiltersSchema)
	.handler(({ data: { page, ...filters } }) => listChanges({ ...filters, ...pageParams(page) }));

export const countChangesFn = createServerFn({ method: "GET" })
	.validator(changeFiltersSchema)
	.handler(({ data: { page, ...filters } }) => countChanges(filters));

export const listSignInsFn = createServerFn({ method: "GET" })
	.validator(signInFiltersSchema)
	.handler(({ data: { page, ...filters } }) => listSignIns({ ...filters, ...pageParams(page) }));

export const countSignInsFn = createServerFn({ method: "GET" })
	.validator(signInFiltersSchema)
	.handler(({ data: { page, ...filters } }) => countSignIns(filters));
