import { createFileRoute } from "@tanstack/react-router";
import { accountQuery } from "#/features/accounts/accountQueries";
import { signInsQuery } from "#/features/audit/auditQueries";
import { SignInsPage } from "#/features/audit/SignInsPage";
import { signInFiltersSchema } from "#/features/audit/schemas";
import { loadPage } from "#/features/shell/loadPage";

export const Route = createFileRoute("/_app/audit/sign-ins")({
	staticData: { title: "Sign-ins", group: "Administration", permission: "audit.read" },
	validateSearch: signInFiltersSchema,
	loaderDeps: ({ search }) => search,
	loader: ({ context: { queryClient }, deps }) =>
		loadPage(queryClient, "audit.read", () => {
			const { personId } = deps;
			return Promise.all([
				queryClient.query(signInsQuery(deps)),
				// Only the name in the filter is missing when this fails.
				personId && queryClient.query(accountQuery(personId)).catch(() => undefined),
			]);
		}),
	component: SignInsRoute,
});

function SignInsRoute() {
	const navigate = Route.useNavigate();
	return (
		<SignInsPage
			filters={Route.useSearch()}
			onFilter={(change) =>
				navigate({ search: (filters) => ({ ...filters, page: undefined, ...change }) })
			}
		/>
	);
}
