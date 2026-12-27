import type { ReactNode } from "react";

/** Values of a card that change together, with their button. */
export function DetailPart({ action, children }: { action: ReactNode; children: ReactNode }) {
	return (
		<div className="flex items-start justify-between gap-2 py-2.5">
			<dl className="grid min-w-0 flex-1 gap-2">{children}</dl>
			{action}
		</div>
	);
}
