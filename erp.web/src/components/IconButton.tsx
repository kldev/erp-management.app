import type { ComponentProps } from "react";
import { Button } from "#/components/ui/button";

type Props = Omit<ComponentProps<typeof Button>, "aria-label" | "title"> & {
	/** What it does. Seen under the mouse, and read aloud. */
	label: string;
};

/** Only an icon, for actions whose place on the page already says what they are about. */
export function IconButton({ label, ...props }: Props) {
	return <Button variant="outline" size="icon" {...props} aria-label={label} title={label} />;
}
