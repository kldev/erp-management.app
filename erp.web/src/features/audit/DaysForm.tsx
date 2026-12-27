import { useRef, useState } from "react";
import { DateField } from "#/components/DateField";
import { daySchema } from "#/components/daySchema";
import { dayText } from "#/components/days";
import { Button } from "#/components/ui/button";
import type { Days } from "#/features/audit/schemas";

type Texts = Partial<Record<keyof Days, string>>;

type Props = {
	days: Days;
	/** Why the server refused these days. */
	refused: Texts;
	onChoose: (days: Days) => void;
};

const FIELDS = [
	{ name: "from", label: "From" },
	{ name: "to", label: "To" },
] as const;

const typedOf = ({ from, to }: Days) => ({
	from: from ? dayText(from) : "",
	to: to ? dayText(to) : "",
});

const optionalDay = daySchema.optional();

/** Two dates to type. An empty one means no limit. */
export function DaysForm({ days, refused, onChoose }: Props) {
	const element = useRef<HTMLFormElement>(null);
	const [shown, setShown] = useState(days);
	const [typed, setTyped] = useState(() => typedOf(days));
	const [errors, setErrors] = useState<Texts>({});
	// Also after the Back button. The form stays the same one, so it keeps the focus.
	if (shown.from !== days.from || shown.to !== days.to) {
		setShown(days);
		setTyped(typedOf(days));
		setErrors({});
	}

	const submit = () => {
		const from = optionalDay.safeParse(typed.from.trim() || undefined);
		const to = optionalDay.safeParse(typed.to.trim() || undefined);
		if (from.success && to.success) {
			setErrors({});
			onChoose({ from: from.data, to: to.data });
			return;
		}
		setErrors({ from: from.error?.issues[0]?.message, to: to.error?.issues[0]?.message });
		const first = from.success ? "to" : "from";
		element.current?.querySelector<HTMLInputElement>(`[name="${first}"]`)?.focus();
	};

	return (
		<form
			ref={element}
			noValidate
			aria-label="Days"
			className="flex flex-wrap items-start gap-x-4 gap-y-3 max-sm:w-full"
			onSubmit={(event) => {
				event.preventDefault();
				submit();
			}}
		>
			{FIELDS.map(({ name, label }) => (
				<div key={name} className="w-44 max-sm:w-full">
					<DateField
						name={name}
						label={label}
						placeholder="Any day"
						value={typed[name]}
						onChange={(text) => setTyped((before) => ({ ...before, [name]: text }))}
						error={errors[name] ?? refused[name]}
					/>
				</div>
			))}
			<Button type="submit" variant="outline" className="sm:mt-5.25">
				Show
			</Button>
		</form>
	);
}
