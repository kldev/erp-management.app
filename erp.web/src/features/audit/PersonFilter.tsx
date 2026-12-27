import { useQuery } from "@tanstack/react-query";
import { AccountChoice } from "#/features/accounts/AccountChoice";
import { accountQuery } from "#/features/accounts/accountQueries";

type Props = { id: string | undefined; onChoose: (id: string | undefined) => void };

export function PersonFilter({ id, onChoose }: Props) {
	const { data: account } = useQuery({ ...accountQuery(id ?? ""), enabled: id !== undefined });
	// The filter works also when the name cannot be read.
	const value = id === undefined ? null : { id, name: account?.name ?? "One person" };
	return (
		<div className="w-72 max-sm:w-full">
			<AccountChoice label="Person" value={value} onChoose={(chosen) => onChoose(chosen?.id)} />
		</div>
	);
}
