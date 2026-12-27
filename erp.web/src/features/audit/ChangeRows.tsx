import type { ChangeResponse } from "#/api/generated/models";
import { DateTimeText } from "#/components/DateTimeText";
import { Table } from "#/components/Table";
import { ChangedFields } from "#/features/audit/ChangedFields";
import { RecordName } from "#/features/audit/RecordName";
import { ACTION_NAMES, RECORD_NAMES } from "#/texts/audit";

type Props = {
	changes: ChangeResponse[];
	/** On the card of the record its name and a link to it would only repeat in every row. */
	oneRecord?: boolean;
};

/** A table, or cards on a phone. */
export function ChangeRows(props: Props) {
	return (
		<>
			<ChangeTable {...props} />
			<ChangeCards {...props} />
		</>
	);
}

/** Next to the menu there is no room for all columns, and then the person is below the time. */
const FROM_LARGE = "max-lg:hidden";

function ChangeTable({ changes, oneRecord }: Props) {
	return (
		<Table
			label="Changes"
			head={[
				"Time",
				{ name: "Person", className: FROM_LARGE },
				"Record",
				"What happened",
				"Values",
			]}
		>
			{changes.map((change) => (
				<tr key={change.id} className="align-top">
					<td>
						<DateTimeText value={change.changedAt} />
						<span className="block wrap-anywhere text-muted-foreground lg:hidden">
							{change.personName}
						</span>
					</td>
					<td className={`max-w-40 truncate ${FROM_LARGE}`} title={change.personName}>
						{change.personName}
					</td>
					<td className="min-w-32">
						<span className={oneRecord ? undefined : "block text-muted-foreground"}>
							{RECORD_NAMES[change.record]}
						</span>
						{!oneRecord && <RecordName change={change} />}
					</td>
					<td>{ACTION_NAMES[change.action]}</td>
					<td className="w-1/2">
						<ChangedFields change={change} />
					</td>
				</tr>
			))}
		</Table>
	);
}

function ChangeCards({ changes, oneRecord }: Props) {
	return (
		<ul aria-label="Changes" className="md:hidden">
			{changes.map((change) => (
				<li key={change.id} className="grid gap-0.5 border-b py-2.5 last:border-b-0">
					<div className="flex items-start justify-between gap-3">
						<span>{RECORD_NAMES[change.record]}</span>
						<span>{ACTION_NAMES[change.action]}</span>
					</div>
					{!oneRecord && (
						<p>
							<RecordName change={change} />
						</p>
					)}
					<ChangedFields change={change} />
					<div className="flex flex-wrap items-start justify-between gap-x-3 text-muted-foreground">
						<DateTimeText value={change.changedAt} />
						<span className="wrap-anywhere">{change.personName}</span>
					</div>
				</li>
			))}
		</ul>
	);
}
