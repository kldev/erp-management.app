import type { ReactNode } from "react";

const ID = "title-status";

/** The status of a record next to its title. It is the only one on the page, so a change is read out from here. */
export function TitleStatus({ children }: { children: ReactNode }) {
	return (
		<div id={ID} role="status" aria-label="Status" tabIndex={-1}>
			{children}
		</div>
	);
}

/** After a change the pressed button may be gone, and the next one must not be pressed by habit. */
export const focusTitleStatus = () => document.getElementById(ID)?.focus();
