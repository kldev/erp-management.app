import type { AccountResponse } from "#/api/generated/models";
import type { FieldTexts } from "#/components/Field";
import { SearchChoice } from "#/components/SearchChoice";
import { accountChoiceQuery } from "#/features/accounts/accountQueries";
import { SEARCH_LENGTH } from "#/features/accounts/schemas";

/** What the choice needs to know about a person. */
export type ChosenAccount = Pick<AccountResponse, "id" | "name"> &
	Partial<Pick<AccountResponse, "email">>;

type Props = FieldTexts & {
	value: ChosenAccount | null;
	onChoose: (account: ChosenAccount | null) => void;
};

export function AccountChoice(props: Props) {
	return (
		<SearchChoice<ChosenAccount>
			{...props}
			name="personId"
			placeholder="Name or e-mail"
			maxLength={SEARCH_LENGTH}
			query={accountChoiceQuery}
			nameOf={({ name }) => name}
		>
			{({ name, email }) => (
				<div className="grid">
					<span className="font-semibold wrap-anywhere">{name}</span>
					<span className="text-sm wrap-anywhere text-muted-foreground">{email}</span>
				</div>
			)}
		</SearchChoice>
	);
}
