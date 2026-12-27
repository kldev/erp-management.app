import { createFileRoute } from "@tanstack/react-router";
import { accountQuery } from "#/features/accounts/accountQueries";
import { changesQuery } from "#/features/audit/auditQueries";
import { ChangesPage } from "#/features/audit/ChangesPage";
import { changeFiltersSchema } from "#/features/audit/schemas";
import { loadPage } from "#/features/shell/loadPage";

export const Route = createFileRoute("/_app/audit/changes")({
	staticData: { title: "Changes", group: "Administration", permission: "audit.read" },
	validateSearch: changeFiltersSchema,
	loaderDeps: ({ search }) => search,
	loader: ({ context: { queryClient }, deps }) =>
		loadPage(queryClient, "audit.read", () => {
			const { personId } = deps;
			return Promise.all([
				queryClient.query(changesQuery(deps)),
				// Only the name in the filter is missing when this fails.
				personId && queryClient.query(accountQuery(personId)).catch(() => undefined),
			]);
		}),
	component: ChangesRoute,
});

function ChangesRoute() {
	const navigate = Route.useNavigate();
	return (
		<ChangesPage
			filters={Route.useSearch()}
			onFilter={(change) =>
				navigate({ search: (filters) => ({ ...filters, page: undefined, ...change }) })
			}
		/>
	);
}
