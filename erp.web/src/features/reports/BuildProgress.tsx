import { useEffect, useState } from "react";

type Props = {
	startedAt: number;
	/** Nothing before the first build. */
	lastTookMs: number | undefined;
};

/** Only for a build that takes long: a short one would just blink. */
export function BuildProgress({ startedAt, lastTookMs }: Props) {
	const seconds = useSecondsSince(startedAt);
	if (seconds < 1) {
		return null;
	}
	return (
		<div className="grid max-w-160 gap-2 rounded-lg border bg-accent px-4 py-3">
			<div className="flex flex-wrap justify-between gap-x-4">
				<p role="status" className="font-semibold">
					Building the report
				</p>
				{/* Not read aloud, or a screen reader would count every second. */}
				<span aria-hidden className="tabular-nums">
					{seconds} s
				</span>
			</div>
			<BuildBar elapsedMs={seconds * 1000} expectedMs={lastTookMs} />
			<p className="text-muted-foreground">
				{lastTookMs !== undefined && `Last time it took ${tookText(lastTookMs)}. `}
				You can open other pages in the meantime.
			</p>
		</div>
	);
}

/** How far it should be, judging by the last time. It never says it is ready before it is. */
function BuildBar({ elapsedMs, expectedMs }: { elapsedMs: number; expectedMs?: number }) {
	const share = expectedMs ? Math.min(elapsedMs / expectedMs, 0.95) : 0.95;
	return (
		<div aria-hidden className="h-1.5 overflow-hidden rounded-full bg-border">
			<div
				className="h-full animate-pulse rounded-full bg-primary transition-[width] duration-1000 ease-linear motion-reduce:animate-none motion-reduce:transition-none"
				style={{ width: `${share * 100}%` }}
			/>
		</div>
	);
}

function tookText(ms: number) {
	const seconds = Math.round(ms / 1000);
	return seconds < 1 ? "less than a second" : `${seconds} s`;
}

function useSecondsSince(startedAt: number) {
	const [now, setNow] = useState(startedAt);
	useEffect(() => {
		const tick = () => setNow(Date.now());
		tick();
		const timer = setInterval(tick, 1000);
		return () => clearInterval(timer);
	}, []);
	return Math.max(0, Math.floor((now - startedAt) / 1000));
}
