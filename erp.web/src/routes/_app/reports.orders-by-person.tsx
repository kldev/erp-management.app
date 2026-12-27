import { createFileRoute } from "@tanstack/react-router";
import { OrdersByPersonPage } from "#/features/reports/OrdersByPersonPage";
import { ordersByPersonQuery } from "#/features/reports/reportQueries";
import { weekOf, weekSearchSchema } from "#/features/reports/weeks";
import { loadPage } from "#/features/shell/loadPage";

export const Route = createFileRoute("/_app/reports/orders-by-person")({
	staticData: {
		title: "Orders by person",
		parent: { title: "Reports", to: "/reports" },
		permission: "reports.read",
	},
	validateSearch: weekSearchSchema,
	loaderDeps: ({ search }) => search,
	loader: ({ context: { queryClient }, deps }) =>
		loadPage(queryClient, "reports.read", () =>
			queryClient.query(ordersByPersonQuery(weekOf(deps))),
		),
	component: OrdersByPersonRoute,
});

function OrdersByPersonRoute() {
	const navigate = Route.useNavigate();
	return (
		<OrdersByPersonPage
			week={weekOf(Route.useSearch())}
			onChoose={(week) => navigate({ search: { week } })}
		/>
	);
}
