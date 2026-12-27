import { createFileRoute } from "@tanstack/react-router";
import { PurchaseReportPage } from "#/features/reports/PurchaseReportPage";
import { periodOf, periodSearchSchema } from "#/features/reports/period";
import { purchaseReportQuery } from "#/features/reports/reportQueries";
import { loadPage } from "#/features/shell/loadPage";

export const Route = createFileRoute("/_app/reports/purchases")({
	staticData: {
		title: "Received purchases",
		parent: { title: "Reports", to: "/reports" },
		permission: "reports.read",
	},
	validateSearch: periodSearchSchema,
	loaderDeps: ({ search }) => search,
	loader: ({ context: { queryClient }, deps }) =>
		loadPage(queryClient, "reports.read", () =>
			queryClient.query(purchaseReportQuery(periodOf(deps))),
		),
	component: PurchaseReportRoute,
});

function PurchaseReportRoute() {
	const navigate = Route.useNavigate();
	return (
		<PurchaseReportPage
			period={periodOf(Route.useSearch())}
			onChoose={(period) => navigate({ search: period })}
		/>
	);
}
