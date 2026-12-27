import type { ChangedFieldResponse, ChangeResponse } from "#/api/generated/models";
import { ChangeValue } from "#/features/audit/ChangeValue";
import { fieldText, inOrder } from "#/texts/audit";

/** The old and the new value of each changed field. A new or a deleted record has many, so they wait for a click. */
export function ChangedFields({ change: { action, record, changes } }: { change: ChangeResponse }) {
	const fields = inOrder(record, changes);
	const list = (
		<dl className="grid gap-0.5">
			{fields.map((field) => {
				const { name, kind } = fieldText(record, field.field);
				return (
					<div key={field.field} className="wrap-anywhere">
						<dt className="inline text-muted-foreground">{name}: </dt>
						<dd className="inline">
							{action !== "created" && <Before kind={kind} field={field} />}
							{action === "changed" && (
								<>
									<span aria-hidden> → </span>
									<span className="sr-only"> changed to </span>
								</>
							)}
							{action !== "deleted" && (
								<ChangeValue kind={kind} value={field.after} name={field.afterName} />
							)}
						</dd>
					</div>
				);
			})}
		</dl>
	);
	// One value takes no more room than the button that would show it, e.g. a role given to an account.
	if (action === "changed" || fields.length === 1) {
		return list;
	}
	return (
		<details>
			<summary className="w-fit cursor-pointer text-primary hover:underline">
				{fields.length} values
			</summary>
			<div className="pt-1">{list}</div>
		</details>
	);
}

type BeforeProps = { kind: Parameters<typeof ChangeValue>[0]["kind"]; field: ChangedFieldResponse };

function Before({ kind, field }: BeforeProps) {
	return <ChangeValue kind={kind} value={field.before} name={field.beforeName} />;
}
