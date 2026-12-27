import { useId } from "react";
import { Label } from "#/components/ui/label";

type Props<T extends string> = {
	label: string;
	value: T | undefined;
	names: Record<T, string>;
	onChange: (value: T | undefined) => void;
	/** The label is above, like in the fields next to it. */
	above?: boolean;
};

/** A filter with a few known values. The select of the browser also works well on a phone. */
export function FilterSelect<T extends string>({ label, value, names, onChange, above }: Props<T>) {
	const id = useId();
	const values = Object.keys(names) as T[];
	return (
		<div className={above ? "grid gap-1.5" : "flex items-center gap-2"}>
			{above ? (
				<Label htmlFor={id}>{label}</Label>
			) : (
				<label htmlFor={id} className="text-muted-foreground">
					{label}
				</label>
			)}
			<select
				id={id}
				value={value ?? ""}
				onChange={(event) => onChange(values.find((known) => known === event.target.value))}
				className="h-8 max-w-60 min-w-28 rounded-lg border border-input bg-card px-2 text-base md:text-sm"
			>
				<option value="">All</option>
				{values.map((known) => (
					<option key={known} value={known}>
						{names[known]}
					</option>
				))}
			</select>
		</div>
	);
}
