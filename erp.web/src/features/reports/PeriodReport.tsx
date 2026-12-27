import type { UseQueryResult } from "@tanstack/react-query";
import type { ReactNode } from "react";
import { placeErrors } from "#/api/placeErrors";
import { DataState } from "#/components/DataState";
import { Page } from "#/components/Page";
import { PeriodForm, type PeriodPage } from "#/features/reports/PeriodForm";
import type { Period } from "#/features/reports/period";

const WRONG_PERIOD = "Choose a period of 1 to 366 days, in the years 2000 to 2099.";

type Props<T> = {
	title: string;
	/** What counts in the report. */
	about: string;
	page: PeriodPage;
	period: Period;
	query: UseQueryResult<T>;
	onChoose: (period: Period) => void;
	children: (data: T) => ReactNode;
};

/** The page of a report on a period: what it says, the choice of the period and the numbers. */
export function PeriodReport<T>({
	title,
	about,
	page,
	period,
	query,
	onChoose,
	children,
}: Props<T>) {
	const refused = placeErrors(query.error, ["from", "to"], {
		texts: { "general.out_of_range": WRONG_PERIOD },
	});
	return (
		<Page title={title} narrow>
			<p className="max-w-160">{about}</p>
			<PeriodForm page={page} period={period} refused={refused.texts} onChoose={onChoose} />
			{/* A wrong period is explained at its field. */}
			{!(query.error && refused.rest == null) && (
				<div
					aria-busy={query.isPlaceholderData}
					className={query.isPlaceholderData ? "opacity-60" : undefined}
				>
					<DataState query={query}>{children}</DataState>
				</div>
			)}
		</Page>
	);
}
