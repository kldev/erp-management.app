import { useQuery } from "@tanstack/react-query";
import { DataState } from "#/components/DataState";
import { Page } from "#/components/Page";
import { Paging } from "#/components/Paging";
import { Panel } from "#/components/Panel";
import { Button } from "#/components/ui/button";
import { signInsQuery, signInsTotalQuery } from "#/features/audit/auditQueries";
import { DaysForm } from "#/features/audit/DaysForm";
import { PersonFilter } from "#/features/audit/PersonFilter";
import { refusedDays } from "#/features/audit/refusedDays";
import { SignInRows } from "#/features/audit/SignInRows";
import type { SignInFilters } from "#/features/audit/schemas";

type Props = {
	filters: SignInFilters;
	/** Changes some filters and goes to the first page, unless the change names another one. */
	onFilter: (change: SignInFilters) => void;
};

const NO_FILTERS = { personId: undefined, from: undefined, to: undefined };

export function SignInsPage({ filters, onFilter }: Props) {
	const signIns = useQuery(signInsQuery(filters));
	const refused = refusedDays(signIns.error);
	const clear = (
		<div className="flex flex-wrap items-center gap-x-4 gap-y-3">
			<p>No sign-ins match these filters.</p>
			<Button variant="outline" onClick={() => onFilter(NO_FILTERS)}>
				Clear filters
			</Button>
		</div>
	);
	return (
		<Page title="Sign-ins" narrow>
			<p className="max-w-160">
				Who signed in, from the newest sign-in. Failed attempts are not recorded, so they are not
				here. A session expires after 30 minutes without use, or 8 hours after the sign-in.
			</p>
			<search className="flex flex-wrap items-start gap-x-4 gap-y-3">
				<PersonFilter id={filters.personId} onChoose={(personId) => onFilter({ personId })} />
				<DaysForm days={filters} refused={refused.texts} onChoose={onFilter} />
			</search>
			{/* Wrong days are explained at their fields. */}
			{!refused.onlyDays && (
				<Panel busy={signIns.isPlaceholderData}>
					{/* Whoever reads this has signed in, so only filters can leave nothing. */}
					<DataState query={signIns} isEmpty={({ items }) => items.length === 0} empty={clear}>
						{({ items, hasMore }) => (
							<>
								<SignInRows signIns={items} />
								<Paging
									page={filters.page}
									rows={items.length}
									hasMore={hasMore}
									total={signInsTotalQuery(filters)}
									onPage={(page) => onFilter({ page })}
								/>
							</>
						)}
					</DataState>
				</Panel>
			)}
		</Page>
	);
}
