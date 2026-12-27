import { CircleCheck, Clock, LogOut } from "lucide-react";
import type { SessionState } from "#/api/generated/models";
import { SESSION_STATE_NAMES } from "#/texts/audit";

const LOOK = {
	active: { Icon: CircleCheck, color: "text-delivered" },
	ended: { Icon: LogOut, color: "text-muted-foreground" },
	expired: { Icon: Clock, color: "text-muted-foreground" },
};

export function SessionStateMark({ state }: { state: SessionState }) {
	const { Icon, color } = LOOK[state];
	return (
		<span className={`inline-flex items-center gap-1.5 font-semibold whitespace-nowrap ${color}`}>
			<Icon className="size-4" aria-hidden />
			{SESSION_STATE_NAMES[state]}
		</span>
	);
}
