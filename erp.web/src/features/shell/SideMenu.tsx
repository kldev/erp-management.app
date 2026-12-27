import { Tooltip } from "@base-ui/react/tooltip";
import { Link, useLocation } from "@tanstack/react-router";
import { cn } from "cn";
import { ArrowLeft, ChevronRight } from "lucide-react";
import { useRef } from "react";
import { UserMenu } from "#/features/shell/UserMenu";
import { type MenuPage, useMenu, useReports } from "#/features/shell/useMenu";

type Props = { folded?: boolean; className?: string; onNavigate?: () => void };

export function SideMenu({ folded = false, className, onNavigate }: Props) {
	const menu = useMenu();
	const reports = useReports();
	const list = useRef<HTMLElement>(null);
	// The address decides, so a reload, a link from somebody and the Back button show the right menu.
	const inReports = useLocation({
		select: ({ pathname }) => pathname === "/reports" || pathname.startsWith("/reports/"),
	});
	const allReports = menu.find(({ pages }) => pages[0]?.to === "/reports");
	const second = inReports && allReports;
	const groups = second
		? [
				{ name: undefined, pages: [BACK] },
				{ ...allReports, pages: allReports.pages.map((page) => ({ ...page, opens: false })) },
				...reports,
			]
		: menu;
	/** The chosen link goes away with its menu, and the next Tab should start from the new one. */
	const changeMenu = () => list.current?.focus();
	return (
		<div className={cn("flex flex-col bg-ink text-ink-foreground", className)}>
			<nav
				ref={list}
				tabIndex={-1}
				aria-label="Main"
				className="min-h-0 flex-1 overflow-y-auto pb-4 outline-none"
			>
				<Link
					to="/"
					onClick={onNavigate}
					className={cn(
						"flex h-11 items-center font-bold",
						folded ? "justify-center" : "px-4 text-lg",
					)}
				>
					ERP
				</Link>
				<Tooltip.Provider delay={200}>
					{groups.map(({ name, pages }) => (
						<div key={name ?? ""} className={cn(pages[0]?.opens && "pt-3")}>
							{name && !pages[0]?.opens && (
								<h2
									className={
										folded
											? "mx-2.5 my-2 h-px overflow-hidden bg-ink-active text-transparent"
											: "px-4 pt-3.5 pb-1 text-xs text-ink-muted"
									}
								>
									{name}
								</h2>
							)}
							<ul>
								{pages.map((page) => (
									<li key={page.to}>
										<MenuLink
											page={page.opens && name ? { ...page, title: name } : page}
											folded={folded}
											onNavigate={page.opens || page === BACK ? changeMenu : onNavigate}
										/>
									</li>
								))}
							</ul>
						</div>
					))}
				</Tooltip.Provider>
			</nav>
			<UserMenu folded={folded} onNavigate={onNavigate} />
		</div>
	);
}

const BACK: MenuPage = { to: "/", title: "Main menu", icon: ArrowLeft };

type MenuLinkProps = { page: MenuPage; folded: boolean; onNavigate?: () => void };

function MenuLink({ page: { to, title, icon: Icon, opens }, folded, onNavigate }: MenuLinkProps) {
	const link = (
		<Link
			to={to}
			activeOptions={{ exact: to === "/" || to === "/reports", includeSearch: false }}
			onClick={onNavigate}
			className="group flex h-10 items-center gap-2.5 border-l-3 border-transparent pr-4 pl-3.25 hover:bg-ink-active/60 aria-[current=page]:border-signal aria-[current=page]:bg-ink-active aria-[current=page]:font-semibold md:h-8"
		>
			<Icon
				className="size-4 shrink-0 text-ink-muted group-aria-[current=page]:text-inherit"
				aria-hidden
			/>
			<span className={folded ? "sr-only" : undefined}>{title}</span>
			{opens && !folded && <ChevronRight className="ml-auto size-4 text-ink-muted" aria-hidden />}
		</Link>
	);
	if (!folded) {
		return link;
	}
	return (
		<Tooltip.Root>
			<Tooltip.Trigger render={link} />
			<Tooltip.Portal>
				<Tooltip.Positioner side="right" sideOffset={6}>
					<Tooltip.Popup className="rounded-md bg-foreground px-2 py-1 text-xs text-background">
						{title}
					</Tooltip.Popup>
				</Tooltip.Positioner>
			</Tooltip.Portal>
		</Tooltip.Root>
	);
}
