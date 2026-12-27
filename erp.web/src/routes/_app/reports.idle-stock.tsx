import { createFileRoute } from "@tanstack/react-router";
import { IdleStockPage } from "#/features/reports/IdleStockPage";
import { idleStockSearchSchema } from "#/features/reports/idleStock";
import { idleStockQuery } from "#/features/reports/reportQueries";
import { loadPage } from "#/features/shell/loadPage";

export const Route = createFileRoute("/_app/reports/idle-stock")({
	staticData: {
		title: "Idle stock",
		parent: { title: "Reports", to: "/reports" },
		permission: "reports.read",
	},
	validateSearch: idleStockSearchSchema,
	loaderDeps: ({ search }) => search,
	loader: ({ context: { queryClient }, deps }) =>
		loadPage(queryClient, "reports.read", () => queryClient.query(idleStockQuery(deps))),
	component: IdleStockRoute,
});

function IdleStockRoute() {
	const navigate = Route.useNavigate();
	return (
		<IdleStockPage
			search={Route.useSearch()}
			onPage={(page) => navigate({ search: (search) => ({ ...search, page }) })}
		/>
	);
}
