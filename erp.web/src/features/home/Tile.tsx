import { Link, type LinkOptions } from "@tanstack/react-router";
import { cn } from "cn";
import type { LucideIcon } from "lucide-react";
import type { ReactNode } from "react";

const AREAS = {
	sales: { tile: "border-l-sales bg-sales-soft", icon: "text-sales" },
	invoicing: { tile: "border-l-invoicing bg-invoicing-soft", icon: "text-invoicing" },
	purchasing: { tile: "border-l-purchasing bg-purchasing-soft", icon: "text-purchasing" },
	warehouse: { tile: "border-l-warehouse bg-warehouse-soft", icon: "text-warehouse" },
};

/** A part of the company, which gives the tile its color. */
export type Area = keyof typeof AREAS;

export type TileProps = {
	area: Area;
	name: string;
	icon: LucideIcon;
	link: LinkOptions;
	value: ReactNode;
	note?: ReactNode;
	/** Late is for what should have been done already, and quiet for nothing to do. */
	tone?: "late" | "quiet";
	/** An amount is longer than a count, so it is smaller. */
	size?: "amount";
};

/** One number with its name. The whole tile is the link. On a phone it is a row with the number at the end. */
export function Tile({ area, name, icon: Icon, link, value, note, tone, size }: TileProps) {
	const colors = AREAS[area];
	return (
		<Link
			{...link}
			className={cn(
				"group grid h-full grid-cols-[auto_minmax(0,1fr)_auto] content-center items-center gap-x-2.5 rounded-lg border border-l-4 px-3 py-2.5 hover:border-y-primary hover:border-r-primary sm:min-h-28 sm:content-start sm:grid-cols-[auto_minmax(0,1fr)] sm:px-4 sm:py-4",
				colors.tile,
				tone === "quiet" && "bg-card",
			)}
		>
			<Icon className={cn("size-4.5 max-sm:row-span-2 sm:row-start-2", colors.icon)} aria-hidden />
			<span
				className={cn(
					"col-start-2 font-medium group-hover:underline sm:row-start-2",
					!note && "max-sm:row-span-2",
				)}
			>
				{name}
			</span>
			{/* A screen reader hears the name first. */}
			<span
				className={cn(
					"col-start-3 row-span-2 row-start-1 text-lg font-semibold sm:col-span-2 sm:col-start-1 sm:row-span-1 sm:mb-1.5 sm:wrap-anywhere sm:*:whitespace-normal",
					size === "amount" ? "sm:text-2xl/8" : "sm:text-[2rem]/8",
					tone === "late" && "text-destructive",
					tone === "quiet" && "text-muted-foreground",
				)}
			>
				{value}
			</span>
			{note && (
				<span className="col-start-2 row-start-2 text-sm text-muted-foreground sm:row-start-3">
					{note}
				</span>
			)}
		</Link>
	);
}
