import type { MoneyBody } from "#/api/generated/models";

/** Only helps to compare. The number next to it says the same, so a screen reader skips the bar. */
export function NetBar({ net, largest }: { net: MoneyBody; largest: number }) {
	return (
		<div aria-hidden className="min-w-0 flex-1">
			<div
				className="h-3 rounded-r-sm bg-primary"
				style={{ width: `${largest > 0 ? (Number(net.amount) / largest) * 100 : 0}%` }}
			/>
		</div>
	);
}
