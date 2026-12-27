import { Link } from "@tanstack/react-router";
import { Page } from "#/components/Page";
import { Section } from "#/components/Section";
import { useReports } from "#/features/shell/useMenu";

export function AllReportsPage() {
	return (
		<Page title="All reports" narrow>
			{useReports().map(({ name, pages }) => (
				<Section key={name} title={name ?? ""}>
					<ul className="grid gap-x-8 gap-y-5 pb-2 md:grid-cols-2 xl:grid-cols-3">
						{pages.map(({ to, title, icon: Icon, about }) => (
							<li key={to} className="flex gap-3">
								<span className="grid size-10 shrink-0 place-items-center rounded-md bg-accent text-primary">
									<Icon className="size-5" aria-hidden />
								</span>
								<div>
									<Link to={to} className="font-semibold text-primary hover:underline">
										{title}
									</Link>
									<p className="text-muted-foreground">{about}</p>
								</div>
							</li>
						))}
					</ul>
				</Section>
			))}
		</Page>
	);
}
