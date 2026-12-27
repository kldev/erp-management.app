import { Dialog } from "@base-ui/react/dialog";
import { useQuery } from "@tanstack/react-query";
import { History } from "lucide-react";
import { useRef, useState } from "react";
import type { RecordType } from "#/api/generated/models";
import { DataState } from "#/components/DataState";
import { DialogHeader } from "#/components/FormDialog";
import { Paging } from "#/components/Paging";
import { Button } from "#/components/ui/button";
import { changesQuery, changesTotalQuery } from "#/features/audit/auditQueries";
import { ChangeRows } from "#/features/audit/ChangeRows";
import { useCan } from "#/features/auth/authQueries";

type Props = { record: RecordType; id: string };

/** The changes of one record in a window over its card, for those who may see them. */
export function HistoryDialog(props: Props) {
	const canSee = useCan("audit.read");
	return (
		canSee && (
			<Dialog.Root>
				<Dialog.Trigger render={<Button variant="outline" />}>
					<History aria-hidden />
					History
				</Dialog.Trigger>
				<Dialog.Portal>
					<Dialog.Backdrop className="fixed inset-0 bg-ink/45" />
					<Dialog.Popup className="fixed top-1/2 left-1/2 flex max-h-[calc(100dvh-2rem)] w-[calc(100%-2rem)] max-w-5xl -translate-1/2 flex-col rounded-xl bg-card shadow-dialog outline-none">
						<DialogHeader title="History" />
						<RecordChanges {...props} />
					</Dialog.Popup>
				</Dialog.Portal>
			</Dialog.Root>
		)
	);
}

/** Exists only in an open window, so each opening starts from the newest change. */
function RecordChanges({ record, id }: Props) {
	const [page, setPage] = useState<number>();
	const body = useRef<HTMLDivElement>(null);
	const filters = { record, recordId: id, page };
	// The record may have been changed on its card a moment ago.
	const changes = useQuery({ ...changesQuery(filters), staleTime: 0 });
	return (
		<div
			ref={body}
			aria-busy={changes.isPlaceholderData}
			className={`min-h-0 overflow-y-auto p-4 ${changes.isPlaceholderData ? "opacity-60" : ""}`}
		>
			<DataState
				query={changes}
				isEmpty={({ items }) => items.length === 0}
				empty="Nothing has changed yet."
			>
				{({ items, hasMore }) => (
					<>
						<ChangeRows changes={items} oneRecord />
						<Paging
							page={page}
							rows={items.length}
							hasMore={hasMore}
							total={changesTotalQuery(filters)}
							onPage={(next) => {
								setPage(next);
								body.current?.scrollTo({ top: 0 });
							}}
						/>
					</>
				)}
			</DataState>
		</div>
	);
}
