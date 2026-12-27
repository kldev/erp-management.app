import { cn } from "cn";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { PAGE_SIZE } from "#/api/page";
import { IconButton } from "#/components/IconButton";
import { groupThousands } from "#/components/MoneyText";
import { Button } from "#/components/ui/button";
import { type TotalQuery, useTotal } from "#/components/useTotal";
import { errorText } from "#/texts/refusals";

type Props = {
	page: number | undefined;
	/** Rows on this page. */
	rows: number;
	hasMore: boolean;
	/** Left out where the page already says how many there are. */
	total?: TotalQuery;
	onPage: (page: number | undefined) => void;
};

/** Counting all rows may be slow, so it waits for a click, and there is no number of pages. */
export function Paging({ page = 1, rows, hasMore, total, onPage }: Props) {
	const before = (page - 1) * PAGE_SIZE;
	const open = (next: number) => onPage(next > 1 ? next : undefined);
	return (
		<nav
			aria-label="Pages"
			className="flex flex-wrap items-center gap-2 border-t py-2.5 in-data-panel:-mx-4 in-data-panel:px-4"
		>
			<p role="status" className={cn("text-muted-foreground", !total && "mr-auto")}>
				<span className="sr-only">Rows </span>
				{before + 1}–{before + rows}
			</p>
			{total && <Total query={total} />}
			{/* A button that has just become unavailable keeps the focus. */}
			<IconButton
				label="Previous"
				disabled={page === 1}
				focusableWhenDisabled
				onClick={() => open(page - 1)}
			>
				<ChevronLeft aria-hidden />
			</IconButton>
			<IconButton
				label="Next"
				disabled={!hasMore}
				focusableWhenDisabled
				onClick={() => open(page + 1)}
			>
				<ChevronRight aria-hidden />
			</IconButton>
		</nav>
	);
}

function Total({ query }: { query: TotalQuery }) {
	const { total, error, isCounting, count } = useTotal(query);
	return (
		<>
			<Button
				variant="link"
				className={cn(
					"mr-auto px-0 aria-busy:opacity-60",
					total !== undefined && "font-normal text-muted-foreground",
				)}
				aria-busy={isCounting}
				disabled={isCounting}
				focusableWhenDisabled
				onClick={count}
			>
				<span aria-live="polite">
					{total === undefined ? (
						"Count all"
					) : (
						<>
							<span aria-hidden>of </span>
							<span className="sr-only">Total: </span>
							{groupThousands(String(total))}
						</>
					)}
				</span>
			</Button>
			{error && (
				<p role="alert" className="order-last w-full text-destructive">
					{errorText(error)}
				</p>
			)}
		</>
	);
}
