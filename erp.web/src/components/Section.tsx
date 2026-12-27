import { type ReactNode, useId } from "react";

/** A part of a page: a white box with its heading. A table in it reaches the edges. */
export function Section({ title, children }: { title: string; children: ReactNode }) {
	const id = useId();
	return (
		<section aria-labelledby={id} data-panel className="min-w-0 rounded-lg border bg-card">
			<h2 id={id} className="rounded-t-lg border-b bg-muted px-4 py-2.5 text-base">
				{title}
			</h2>
			<div className="grid gap-4 p-4 has-[table]:pt-0 has-[table]:pb-3">{children}</div>
		</section>
	);
}
