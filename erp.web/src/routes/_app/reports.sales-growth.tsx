import { createFileRoute } from "@tanstack/react-router";
import { yearOf, yearSearchSchema } from "#/features/reports/period";
import { salesGrowthQuery } from "#/features/reports/reportQueries";
import { SalesGrowthPage } from "#/features/reports/SalesGrowthPage";
import { loadPage } from "#/features/shell/loadPage";

export const Route = createFileRoute("/_app/reports/sales-growth")({
	staticData: {
		title: "Sales growth",
		parent: { title: "Reports", to: "/reports" },
		permission: "reports.read",
	},
	validateSearch: yearSearchSchema,
	loaderDeps: ({ search }) => search,
	loader: ({ context: { queryClient }, deps }) =>
		loadPage(queryClient, "reports.read", () => queryClient.query(salesGrowthQuery(yearOf(deps)))),
	component: SalesGrowthRoute,
});

function SalesGrowthRoute() {
	const navigate = Route.useNavigate();
	return (
		<SalesGrowthPage
			year={yearOf(Route.useSearch())}
			onChoose={(year) => navigate({ search: { year } })}
		/>
	);
}
