import type { ReactNode } from "react";
import type { MoneyBody } from "#/api/generated/models";
import { groupThousands, MoneyText } from "#/components/MoneyText";
import { Section } from "#/components/Section";
import { Table } from "#/components/Table";

export type Row = { key: string; name: ReactNode; title?: string; pieces?: number; net: MoneyBody };

/** Left out when there is nothing in it. */
export const other = (name: string, net: MoneyBody): Row[] =>
	Number(net.amount) === 0 ? [] : [{ key: name, name, net }];

type Product = { sku: string; name: string; pieces: number; net: MoneyBody };

export const productRow = ({ sku, name, pieces, net }: Product): Row => ({
	key: sku,
	name: (
		<>
			{name} <span className="text-muted-foreground">{sku}</span>
		</>
	),
	title: `${name} ${sku}`,
	pieces,
	net,
});

/** The total is the one of the whole report, which the rows add up to. */
type Props = { title: string; column: string; rows: Row[]; total: MoneyBody };

/** The largest parts of a report under their title, from the largest one. */
export function Ranking({ title: label, column, rows, total }: Props) {
	const withPieces = rows.some(({ pieces }) => pieces !== undefined);
	return (
		<Section title={label}>
			<Table
				label={label}
				head={[
					column,
					...(withPieces ? [{ name: "Pieces", className: "text-right" }] : []),
					{ name: "Net", className: "text-right" },
				]}
			>
				{rows.map(({ key, name, title, pieces, net }) => (
					<tr key={key}>
						<td className="w-full max-w-0 truncate" title={title}>
							{name}
						</td>
						{withPieces && (
							<td className="text-right whitespace-nowrap">
								{pieces === undefined ? "–" : groupThousands(String(pieces))}
							</td>
						)}
						<td className="text-right">
							<MoneyText value={net} />
						</td>
					</tr>
				))}
				<tr data-total>
					<td colSpan={withPieces ? 2 : 1}>Total</td>
					<td className="text-right">
						<MoneyText value={total} />
					</td>
				</tr>
			</Table>
			<ul aria-label={label} className="md:hidden">
				{rows.map(({ key, name, pieces, net }) => (
					<li key={key} className="grid gap-0.5 border-b py-2.5 last:border-b-0">
						<div className="flex flex-wrap justify-between gap-x-3">
							<span className="wrap-anywhere">{name}</span>
							<MoneyText value={net} />
						</div>
						{pieces !== undefined && (
							<span className="text-muted-foreground">
								Pieces: {groupThousands(String(pieces))}
							</span>
						)}
					</li>
				))}
				<li className="flex flex-wrap justify-between gap-x-3 border-b py-2.5 last:border-b-0 font-semibold">
					<span>Total</span>
					<MoneyText value={total} />
				</li>
			</ul>
		</Section>
	);
}
