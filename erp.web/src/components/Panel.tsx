import { cn } from "cn";
import type { ReactNode } from "react";

type Props = {
	/** Older data is shown until the new one comes. */
	busy?: boolean;
	className?: string;
	children: ReactNode;
};

/** A white box on the page, for content without a heading of its own. A table in it reaches the edges. */
export function Panel({ busy, className, children }: Props) {
	return (
		<div
			data-panel
			aria-busy={busy}
			className={cn(
				"min-w-0 overflow-clip rounded-lg border bg-card px-4 py-4 has-[table]:py-0",
				busy && "opacity-60",
				className,
			)}
		>
			{children}
		</div>
	);
}
