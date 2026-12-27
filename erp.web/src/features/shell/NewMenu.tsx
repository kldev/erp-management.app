import { Menu } from "@base-ui/react/menu";
import { Link } from "@tanstack/react-router";
import { ChevronDown, Plus } from "lucide-react";
import { Button } from "#/components/ui/button";
import { useNewPages } from "#/features/shell/useMenu";

/** Starts a document from any page. Only what this person may add. */
export function NewMenu() {
	const pages = useNewPages();
	if (pages.length === 0) {
		return null;
	}
	return (
		<Menu.Root>
			<Menu.Trigger render={<Button variant="outline" />}>
				<Plus aria-hidden />
				New
				<ChevronDown className="text-muted-foreground" aria-hidden />
			</Menu.Trigger>
			<Menu.Portal>
				<Menu.Positioner align="end" sideOffset={6} collisionPadding={8}>
					<Menu.Popup className="min-w-44 rounded-md border bg-popover py-1 text-popover-foreground shadow-dialog outline-none">
						{pages.map(({ to, name, icon: Icon }) => (
							<Menu.LinkItem
								key={to}
								closeOnClick
								className="flex h-8.5 items-center gap-2.5 px-3.5 outline-none data-highlighted:bg-accent"
								render={<Link to={to} />}
							>
								<Icon className="size-4 text-primary" aria-hidden />
								{name}
							</Menu.LinkItem>
						))}
					</Menu.Popup>
				</Menu.Positioner>
			</Menu.Portal>
		</Menu.Root>
	);
}
