import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { LoaderCircle } from "lucide-react";
import type { IdleProductResponse, IdleStockResponse } from "#/api/generated/models";
import { ActiveMark } from "#/components/ActiveMark";
import { DataState } from "#/components/DataState";
import { DateText } from "#/components/DateText";
import { DateTimeText } from "#/components/DateTimeText";
import { ErrorAlert } from "#/components/ErrorAlert";
import { groupThousands, MoneyText } from "#/components/MoneyText";
import { Page } from "#/components/Page";
import { Paging } from "#/components/Paging";
import { Panel } from "#/components/Panel";
import { Table } from "#/components/Table";
import { Button, buttonVariants } from "#/components/ui/button";
import { useCan } from "#/features/auth/authQueries";
import { BuildProgress } from "#/features/reports/BuildProgress";
import { Figures } from "#/features/reports/Figures";
import { IDLE_DAYS, type IdleStockSearch } from "#/features/reports/idleStock";
import { idleStockQuery, useBuildIdleStock } from "#/features/reports/reportQueries";

type Props = { search: IdleStockSearch; onPage: (page: number | undefined) => void };

export function IdleStockPage({ search, onPage }: Props) {
	const report = useQuery(idleStockQuery(search));
	return (
		<Page title="Idle stock" narrow>
			<p className="max-w-160">
				Goods in the warehouse that nobody has bought for a long time. The value is an estimate at
				the cost from the catalog.
			</p>
			<Build build={report.data?.build} />
			<div
				aria-busy={report.isPlaceholderData}
				className={cn("grid gap-5", report.isPlaceholderData && "opacity-60")}
			>
				<DataState
					query={report}
					isEmpty={({ build }) => build === null}
					empty="Nobody has built this report yet."
				>
					{(data) => (
						<>
							<Limits days={data.days} />
							<Report report={data} page={search.page} onPage={onPage} />
						</>
					)}
				</DataState>
			</div>
		</Page>
	);
}

/** The report stays as it was built until somebody builds it again, so its age has to be seen. */
function Build({ build: last }: { build: IdleStockResponse["build"] | undefined }) {
	const { build, startedAt, error } = useBuildIdleStock();
	const isBuilding = startedAt !== undefined;
	return (
		<div className="grid gap-3">
			<div className="flex flex-wrap items-center gap-x-4 gap-y-2">
				{/* It keeps the focus while it works, and another click sends nothing. */}
				<Button disabled={isBuilding} focusableWhenDisabled aria-busy={isBuilding} onClick={build}>
					{isBuilding && <LoaderCircle className="animate-spin" aria-hidden />}
					Build report
				</Button>
				<p role="status" className="min-w-0 wrap-anywhere text-muted-foreground">
					{last && (
						<>
							Built <DateTimeText value={last.at} /> by {last.by}. Later changes are not in it.
						</>
					)}
				</p>
			</div>
			{isBuilding && <BuildProgress startedAt={startedAt} lastTookMs={last?.tookMs} />}
			{error && <ErrorAlert error={error} />}
		</div>
	);
}

function Limits({ days: shown }: { days: number }) {
	return (
		<nav aria-label="Without a sale for" className="flex flex-wrap items-center gap-2">
			<span aria-hidden className="text-muted-foreground">
				Without a sale for
			</span>
			{IDLE_DAYS.map((days) => (
				<Link
					key={days}
					to="/reports/idle-stock"
					// Another list, so it starts from its first page.
					search={{ days }}
					resetScroll={false}
					aria-current={days === shown ? "true" : undefined}
					className={cn(
						buttonVariants({ variant: "outline" }),
						"aria-[current]:border-primary aria-[current]:text-primary",
					)}
				>
					{days} days
				</Link>
			))}
		</nav>
	);
}

type ReportProps = { report: IdleStockResponse; page: number | undefined; onPage: Props["onPage"] };

function Report({ report, page, onPage }: ReportProps) {
	const { days, value, sharePercent, products, pieces, items, hasMore } = report;
	return (
		<>
			<Figures
				items={[
					{ name: "Value", value: <MoneyText value={value} /> },
					{ name: "Share of the stock", value: `${sharePercent}%` },
					{ name: "Products", value: groupThousands(String(products)) },
					{ name: "Pieces", value: groupThousands(String(pieces)) },
				]}
			/>
			{products === 0 ? (
				<p>Everything in the warehouse was sold or came in the last {days} days.</p>
			) : (
				<Panel>
					{/* Next to the menu so many columns fit only on a large screen. */}
					<div className="max-lg:hidden">
						<ProductTable products={items} />
					</div>
					<ProductList products={items} />
					<Paging page={page} rows={items.length} hasMore={hasMore} onPage={onPage} />
				</Panel>
			)}
		</>
	);
}

type Products = { products: IdleProductResponse[] };

const RIGHT = "text-right whitespace-nowrap";

function ProductTable({ products }: Products) {
	return (
		<Table
			label="Products"
			head={[
				"Product",
				"Category",
				{ name: "Pieces", className: RIGHT },
				{ name: "Value", className: RIGHT },
				{ name: "Last sold", className: RIGHT },
				{ name: "Idle days", className: RIGHT },
			]}
		>
			{products.map((product) => (
				<tr key={product.id}>
					<td className="w-full max-w-0">
						<div className="flex items-center gap-2">
							<span className="truncate" title={`${product.name} ${product.sku}`}>
								<ProductName product={product} />
							</span>
							{!product.active && <ActiveMark active={false} />}
						</div>
					</td>
					<td className="max-w-40 truncate" title={product.category}>
						{product.category}
					</td>
					<td className={RIGHT}>{groupThousands(String(product.pieces))}</td>
					<td className={RIGHT}>
						<MoneyText value={product.value} />
					</td>
					<td className={RIGHT}>
						<LastSold day={product.lastSoldOn} />
					</td>
					<td className={RIGHT}>{groupThousands(String(product.idleDays))}</td>
				</tr>
			))}
		</Table>
	);
}

function ProductList({ products }: Products) {
	return (
		<ul aria-label="Products" className="lg:hidden">
			{products.map((product) => (
				<li key={product.id} className="grid gap-0.5 border-b py-2.5 last:border-b-0">
					<div className="flex flex-wrap items-start justify-between gap-x-3">
						<span className="wrap-anywhere">
							<ProductName product={product} />
						</span>
						<span className="font-semibold">
							<MoneyText value={product.value} />
						</span>
					</div>
					<span className="wrap-anywhere text-muted-foreground">
						{product.category}, pieces: {groupThousands(String(product.pieces))}
					</span>
					<span className="text-muted-foreground">
						Idle for {groupThousands(String(product.idleDays))} days, last sold:{" "}
						<LastSold day={product.lastSoldOn} />
					</span>
					{!product.active && <ActiveMark active={false} />}
				</li>
			))}
		</ul>
	);
}

const LastSold = ({ day }: { day: string | null }) => (day ? <DateText value={day} /> : "never");

function ProductName({ product: { id, name, sku } }: { product: IdleProductResponse }) {
	const canOpen = useCan("catalog.read");
	return (
		<>
			{canOpen ? (
				<Link
					to="/products/$productId"
					params={{ productId: id }}
					className="font-semibold text-primary hover:underline"
				>
					{name}
				</Link>
			) : (
				<span className="font-semibold">{name}</span>
			)}{" "}
			<span className="text-muted-foreground">{sku}</span>
		</>
	);
}
