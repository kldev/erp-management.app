import { useQuery } from "@tanstack/react-query";
import type { ChangeResponse } from "#/api/generated/models";
import { DataState } from "#/components/DataState";
import { FilterSelect } from "#/components/FilterSelect";
import { Page } from "#/components/Page";
import { Paging } from "#/components/Paging";
import { Panel } from "#/components/Panel";
import { Button } from "#/components/ui/button";
import { changesQuery, changesTotalQuery } from "#/features/audit/auditQueries";
import { ChangeRows } from "#/features/audit/ChangeRows";
import { DaysForm } from "#/features/audit/DaysForm";
import { PersonFilter } from "#/features/audit/PersonFilter";
import { refusedDays } from "#/features/audit/refusedDays";
import type { ChangeFilters } from "#/features/audit/schemas";
import { RECORD_NAMES } from "#/texts/audit";

type Props = {
	filters: ChangeFilters;
	/** Changes some filters and goes to the first page, unless the change names another one. */
	onFilter: (change: ChangeFilters) => void;
};

const NO_FILTERS = {
	record: undefined,
	recordId: undefined,
	personId: undefined,
	from: undefined,
	to: undefined,
};

export function ChangesPage({ filters, onFilter }: Props) {
	const changes = useQuery(changesQuery(filters));
	const filtered = Object.values(filters).some((value) => value !== undefined);
	const refused = refusedDays(changes.error);
	return (
		<Page title="Changes" narrow>
			<p className="max-w-160">
				Who changed what, from the newest change. Records and people have their current names, also
				in old entries.
			</p>
			<search className="flex flex-wrap items-start gap-x-4 gap-y-3">
				<FilterSelect
					above
					label="Record"
					value={filters.record}
					names={RECORD_NAMES}
					// Another kind cannot be the same record.
					onChange={(record) => onFilter({ record, recordId: undefined })}
				/>
				<PersonFilter id={filters.personId} onChoose={(personId) => onFilter({ personId })} />
				<DaysForm days={filters} refused={refused.texts} onChoose={onFilter} />
			</search>
			{filters.record && filters.recordId && (
				<OneRecord
					filters={{ record: filters.record, recordId: filters.recordId }}
					changes={changes.data?.items ?? []}
					onClear={() => onFilter({ record: undefined, recordId: undefined })}
				/>
			)}
			{/* Wrong days are explained at their fields. */}
			{!refused.onlyDays && (
				<Panel busy={changes.isPlaceholderData}>
					<DataState
						query={changes}
						isEmpty={({ items }) => items.length === 0}
						empty={
							filtered ? (
								<div className="flex flex-wrap items-center gap-x-4 gap-y-3">
									<p>No changes match these filters.</p>
									<Button variant="outline" onClick={() => onFilter(NO_FILTERS)}>
										Clear filters
									</Button>
								</div>
							) : (
								"Nothing has changed yet."
							)
						}
					>
						{({ items, hasMore }) => (
							<>
								<ChangeRows changes={items} />
								<Paging
									page={filters.page}
									rows={items.length}
									hasMore={hasMore}
									total={changesTotalQuery(filters)}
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

type OneRecordProps = {
	filters: Required<Pick<ChangeFilters, "record" | "recordId">> & {
		record: ChangeResponse["record"];
	};
	changes: ChangeResponse[];
	onClear: () => void;
};

/** Comes from the card of a record, so there is no field to choose it here. Its name is in every entry. */
function OneRecord({ filters: { record, recordId }, changes, onClear }: OneRecordProps) {
	const name = changes.find((change) => change.recordId === recordId)?.recordName;
	return (
		<div className="flex flex-wrap items-center gap-x-4 gap-y-2">
			<p className="min-w-0 wrap-anywhere">
				Only changes of one record: {RECORD_NAMES[record].toLowerCase()} <strong>{name}</strong>
			</p>
			<Button variant="outline" onClick={onClear}>
				Show all records
			</Button>
		</div>
	);
}
