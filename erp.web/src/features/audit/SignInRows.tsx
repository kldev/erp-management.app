import { Link } from "@tanstack/react-router";
import type { SignInResponse } from "#/api/generated/models";
import { DateTimeText } from "#/components/DateTimeText";
import { Table } from "#/components/Table";
import { SessionStateMark } from "#/features/audit/SessionStateMark";

type Props = { signIns: SignInResponse[] };

/** A session has no identifier that may leave the database. */
const keyOf = ({ personId, signedInAt }: SignInResponse) => `${personId} ${signedInAt}`;

/** A table, or cards on a phone. */
export function SignInRows(props: Props) {
	return (
		<>
			<SignInTable {...props} />
			<SignInCards {...props} />
		</>
	);
}

/** Next to the menu there is no room for all columns, and then two of the times are below others. */
const FROM_LARGE = "max-lg:hidden";

function SignInTable({ signIns }: Props) {
	return (
		<Table
			label="Sign-ins"
			head={[
				"Person",
				"Signed in",
				{ name: "Last used", className: FROM_LARGE },
				{ name: "Ended", className: FROM_LARGE },
				"Session",
			]}
		>
			{signIns.map((signIn) => (
				<tr key={keyOf(signIn)}>
					<td className="w-1/3">
						<PersonLink signIn={signIn} />
					</td>
					<td>
						<DateTimeText value={signIn.signedInAt} />
						<span className="block text-muted-foreground lg:hidden">
							Last used: <DateTimeText value={signIn.lastUsedAt} />
						</span>
					</td>
					<td className={FROM_LARGE}>
						<DateTimeText value={signIn.lastUsedAt} />
					</td>
					<td className={FROM_LARGE}>
						{signIn.endedAt && <DateTimeText value={signIn.endedAt} />}
					</td>
					<td>
						<SessionStateMark state={signIn.state} />
						{signIn.endedAt && (
							<span className="block text-muted-foreground lg:hidden">
								<DateTimeText value={signIn.endedAt} />
							</span>
						)}
					</td>
				</tr>
			))}
		</Table>
	);
}

function SignInCards({ signIns }: Props) {
	return (
		<ul aria-label="Sign-ins" className="md:hidden">
			{signIns.map((signIn) => (
				<li key={keyOf(signIn)} className="grid gap-0.5 border-b py-2.5 last:border-b-0">
					<div className="flex items-start justify-between gap-3">
						<PersonLink signIn={signIn} />
						<SessionStateMark state={signIn.state} />
					</div>
					<Moment name="Signed in" value={signIn.signedInAt} />
					<Moment name="Last used" value={signIn.lastUsedAt} />
					{signIn.endedAt && <Moment name="Ended" value={signIn.endedAt} />}
				</li>
			))}
		</ul>
	);
}

function PersonLink({ signIn: { personId, personName } }: { signIn: SignInResponse }) {
	return (
		<Link
			to="/accounts/$accountId"
			params={{ accountId: personId }}
			className="font-semibold wrap-anywhere text-primary hover:underline"
		>
			{personName}
		</Link>
	);
}

function Moment({ name, value }: { name: string; value: string }) {
	return (
		<p>
			<span className="text-muted-foreground">{name}: </span>
			<DateTimeText value={value} />
		</p>
	);
}
