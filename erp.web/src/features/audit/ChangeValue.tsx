import { DateText } from "#/components/DateText";
import { DateTimeText } from "#/components/DateTimeText";
import { groupThousands } from "#/components/MoneyText";
import type { FieldKind } from "#/texts/audit";

type Props = {
	kind: FieldKind;
	value: string | null;
	/** The current name of the record that the value points at. */
	name: string | null;
};

/** One value from the history, as people read it on other pages. */
export function ChangeValue({ kind, value, name }: Props) {
	if (value === null || value === "") {
		return <span className="text-muted-foreground italic">empty</span>;
	}
	if (typeof kind === "object") {
		return kind.names[value] ?? value;
	}
	switch (kind) {
		case "number":
			return groupThousands(value);
		case "day":
			return <DateText value={value} />;
		case "time":
			return <DateTimeText value={value} />;
		case "yes-no":
			return value === "true" ? "Yes" : "No";
		case "record":
			return name ?? <span className="text-muted-foreground italic">no longer exists</span>;
		case "text":
			return <span className="whitespace-pre-line">{value}</span>;
	}
}
