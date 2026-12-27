import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { useRef, useState } from "react";
import { DateField } from "#/components/DateField";
import { daySchema } from "#/components/daySchema";
import { dayText } from "#/components/days";
import { IconButton } from "#/components/IconButton";
import { Button, buttonVariants } from "#/components/ui/button";
import { isSamePeriod, type Period, periodText, stepsFrom } from "#/features/reports/period";

type Texts = Partial<Record<keyof Period, string>>;

/** Reports with their period in the address. */
export type PeriodPage = "/reports/purchases" | "/reports/sales";

type Props = {
	page: PeriodPage;
	period: Period;
	/** Why the server refused this period. */
	refused: Texts;
	onChoose: (period: Period) => void;
};

const FIELDS = [
	{ name: "from", label: "From" },
	{ name: "to", label: "To" },
] as const;

const typedOf = ({ from, to }: Period) => ({ from: dayText(from), to: dayText(to) });

/** Months one after another, the whole year, and two dates to type for any other period. */
export function PeriodForm({ page, period, refused, onChoose }: Props) {
	const element = useRef<HTMLFormElement>(null);
	const [shown, setShown] = useState(period);
	const [typed, setTyped] = useState(() => typedOf(period));
	const [errors, setErrors] = useState<Texts>({});
	// Also after a link or the Back button. The form stays the same one, so it keeps the focus.
	if (shown.from !== period.from || shown.to !== period.to) {
		setShown(period);
		setTyped(typedOf(period));
		setErrors({});
	}

	const submit = () => {
		const from = daySchema.safeParse(typed.from);
		const to = daySchema.safeParse(typed.to);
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
		<div className="grid gap-3">
			<PeriodSteps page={page} period={period} onChoose={onChoose} />
			<form
				ref={element}
				noValidate
				aria-label="Period"
				className="flex flex-wrap items-start gap-x-4 gap-y-3"
				onSubmit={(event) => {
					event.preventDefault();
					submit();
				}}
			>
				{FIELDS.map(({ name, label }) => (
					<div key={name} className="w-52 max-sm:w-full">
						<DateField
							name={name}
							label={label}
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
		</div>
	);
}

function PeriodSteps({ page, period, onChoose }: Pick<Props, "page" | "period" | "onChoose">) {
	const { previous, next, current, year } = stepsFrom(period);
	return (
		<nav aria-label="Months" className="flex flex-wrap items-center gap-2">
			{/* A button that has just become unavailable keeps the focus. */}
			<IconButton
				label="Previous month"
				disabled={!previous}
				focusableWhenDisabled
				onClick={() => previous && onChoose(previous)}
			>
				<ChevronLeft aria-hidden />
			</IconButton>
			{/* As wide as the longest text, so the buttons stay under the mouse. */}
			<p
				role="status"
				className="w-56 text-center font-semibold max-sm:order-first max-sm:w-full max-sm:text-left"
			>
				{periodText(period)}
			</p>
			<IconButton
				label="Next month"
				disabled={!next}
				focusableWhenDisabled
				onClick={() => next && onChoose(next)}
			>
				<ChevronRight aria-hidden />
			</IconButton>
			<PeriodLink page={page} name="Current month" to={current} shown={period} />
			<PeriodLink page={page} name={`Whole year ${year.name}`} to={year.period} shown={period} />
		</nav>
	);
}

type LinkProps = { page: PeriodPage; name: string; to: Period; shown: Period };

function PeriodLink({ page, name, to, shown }: LinkProps) {
	return (
		<Link
			to={page}
			search={to}
			aria-current={isSamePeriod(to, shown) ? "true" : undefined}
			className={cn(
				buttonVariants({ variant: "outline" }),
				"aria-[current]:border-primary aria-[current]:text-primary",
			)}
		>
			{name}
		</Link>
	);
}
