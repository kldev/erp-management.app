import { cn } from "cn";
import type { ReactNode } from "react";

/**
 * A dense table. Every second row has a background, so the eye keeps to its row without lines. A row with a total has
 * `data-total`. On a phone the screen shows cards instead.
 */
export function Table({
	label,
	head,
	children,
}: {
	label: string;
	/** A class name puts the header where its cells are, e.g. to the right. */
	head: (string | { name: string; className: string })[];
	children: ReactNode;
}) {
	return (
		<table
			aria-label={label}
			className="w-full border-t border-line max-md:hidden in-data-panel:-mx-4 in-data-panel:w-[calc(100%+2rem)] in-data-panel:border-t-0 in-data-panel:[&_:is(td,th):first-child]:pl-4 in-data-panel:[&_:is(td,th):last-child]:pr-4 [&_td]:h-8 [&_td]:px-2.5 [&_td]:py-1 [&_tr[data-total]]:border-t [&_tr[data-total]]:border-line [&_tr[data-total]]:font-semibold [&_tr:nth-child(even):not([data-total])]:bg-stripe"
		>
			<thead>
				<tr>
					{head
						.map((column) =>
							typeof column === "string" ? { name: column, className: "" } : column,
						)
						.map(({ name, className }) => (
							<th
								key={name}
								scope="col"
								className={cn(
									"h-8 border-b border-line bg-accent px-2.5 text-left text-xs font-semibold text-muted-foreground",
									className,
								)}
							>
								{name}
							</th>
						))}
				</tr>
			</thead>
			<tbody>{children}</tbody>
		</table>
	);
}
