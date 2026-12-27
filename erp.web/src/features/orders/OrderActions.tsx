import { CircleCheck, CircleX, LoaderCircle, Truck } from "lucide-react";
import { useState } from "react";
import { ApiError } from "#/api/ApiError";
import type { InvoiceStatus, OrderResponse, OrderStatus } from "#/api/generated/models";
import { isStale } from "#/api/placeErrors";
import { ConfirmDialog } from "#/components/ConfirmDialog";
import { ErrorAlert } from "#/components/ErrorAlert";
import { Section } from "#/components/Section";
import { StaleNotice } from "#/components/StaleNotice";
import { focusTitleStatus } from "#/components/TitleStatus";
import { Button } from "#/components/ui/button";
import { useMoveOrder } from "#/features/orders/orderQueries";
import type { OrderMove } from "#/features/orders/schemas";

const MOVES: Record<OrderStatus, OrderMove[]> = {
	pending: ["ship", "cancel"],
	shipped: ["deliver"],
	delivered: [],
	cancelled: [],
};

/** None of the moves can be undone, so each of them asks first. */
const TEXTS = {
	ship: {
		name: "Mark as shipped",
		icon: Truck,
		question: (number: string) => `Mark ${number} as shipped?`,
		effect: "A shipped order can no longer be cancelled.",
		keep: "Not yet",
	},
	deliver: {
		name: "Mark as delivered",
		icon: CircleCheck,
		question: (number: string) => `Mark ${number} as delivered?`,
		effect: "This closes the order. It cannot be undone.",
		keep: "Not yet",
	},
	cancel: {
		name: "Cancel order",
		icon: CircleX,
		question: (number: string) => `Cancel ${number}?`,
		effect: "All its goods go back to the stock. A cancelled order cannot be opened again.",
		keep: "Keep order",
	},
};

/** Why an order with an invoice cannot be cancelled, and what has to happen first. */
const INVOICED: Record<InvoiceStatus, string | undefined> = {
	draft: "To cancel this order, delete the draft of its invoice first.",
	sent: "To cancel this order, cancel its invoice first.",
	paid: "This order cannot be cancelled, because its invoice is paid.",
	// Only an active invoice belongs to an order.
	cancelled: undefined,
};

type Props = {
	order: OrderResponse;
	loading: boolean;
	onRead: () => Promise<unknown>;
};

export function OrderActions({ order, loading, onRead }: Props) {
	const change = useMoveOrder(order.id);
	const [asked, setAsked] = useState<OrderMove>();
	const outdated = isOutdated(change.error);
	const moves = MOVES[order.status].filter((move) => move !== "cancel" || !order.invoice);

	if (moves.length === 0 && change.error == null) {
		return null;
	}
	return (
		<Section title="Actions">
			{outdated && (
				<StaleNotice
					typed={false}
					loading={loading}
					onLoad={async () => {
						await onRead();
						change.reset();
						focusTitleStatus();
					}}
				/>
			)}
			{change.error != null && !outdated && <ErrorAlert error={change.error} />}
			{moves.length > 0 && (
				<div className="flex flex-wrap gap-2">
					{moves.map((move) => {
						const { name, icon, question, effect, keep } = TEXTS[move];
						const running = change.isPending && change.variables.move === move;
						const Icon = running ? LoaderCircle : icon;
						return (
							<div key={move}>
								<Button
									variant={move === "cancel" ? "outline" : "default"}
									disabled={change.isPending || outdated}
									aria-busy={running}
									focusableWhenDisabled
									onClick={() => setAsked(move)}
								>
									<Icon className={running ? "animate-spin" : undefined} aria-hidden />
									{name}
								</Button>
								<ConfirmDialog
									open={asked === move}
									title={question(order.number)}
									keep={keep}
									confirm={name}
									ordinary={move !== "cancel"}
									onKeep={() => setAsked(undefined)}
									onConfirm={() => {
										setAsked(undefined);
										change.mutate(
											{ move, version: order.version },
											{ onSuccess: focusTitleStatus },
										);
									}}
								>
									<p>{effect}</p>
								</ConfirmDialog>
							</div>
						);
					})}
				</div>
			)}
			{order.status === "pending" && order.invoice && (
				<p className="text-muted-foreground">{INVOICED[order.invoice.status]}</p>
			)}
		</Section>
	);
}

/** Only moves that fit the status are offered, so any refusal of a move means that the status here is old. */
function isOutdated(error: unknown) {
	return (
		isStale(error) ||
		(error instanceof ApiError &&
			(error.code === "order.not_pending" ||
				error.code === "order.not_shipped" ||
				error.code === "order.has_active_invoice"))
	);
}
