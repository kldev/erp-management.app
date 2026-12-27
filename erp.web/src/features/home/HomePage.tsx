import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { Page } from "#/components/Page";
import { Panel } from "#/components/Panel";
import { useMe } from "#/features/auth/authQueries";
import { Dashboard, tilesOf } from "#/features/home/Dashboard";
import { dashboardQuery } from "#/features/reports/reportQueries";
import { useMenu } from "#/features/shell/useMenu";
import { roleNames } from "#/texts/roles";

export function HomePage() {
	const me = useMe();
	const dashboard = useQuery(dashboardQuery);
	const hasTiles = dashboard.data ? tilesOf(dashboard.data).length > 0 : true;
	const groups = useMenu().filter(({ name }) => name);
	return (
		<Page
			title={me.name}
			beside={<span className="text-muted-foreground">{roleNames(me.roles)}</span>}
		>
			{groups.length === 0 && <p>There are no screens for your roles yet.</p>}
			{hasTiles && <Dashboard query={dashboard} />}
			{/* The menu has the same pages, so they are here only when nothing else is. */}
			{groups.length > 0 && (!hasTiles || (!dashboard.data && dashboard.isError)) && (
				<Panel className="divide-y py-1">
					{groups.map(({ name, pages }) => (
						<section key={name} className="gap-x-6 py-2 md:grid md:grid-cols-[9rem_minmax(0,1fr)]">
							<h2 className="py-2 text-base">{name}</h2>
							<ul className="grid grid-cols-2 gap-x-2 sm:grid-cols-3 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 2xl:grid-cols-7">
								{pages.map(({ to, title, icon: Icon }) => (
									<li key={to}>
										<Link
											to={to}
											className="flex min-h-10 items-center gap-2.5 font-medium text-primary hover:underline"
										>
											<Icon className="size-4.5 shrink-0" aria-hidden />
											{title}
										</Link>
									</li>
								))}
							</ul>
						</section>
					))}
				</Panel>
			)}
		</Page>
	);
}
