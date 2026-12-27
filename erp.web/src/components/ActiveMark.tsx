import { CircleCheck, CircleMinus } from "lucide-react";

type Props = {
	active: boolean;
	/** In a list almost everything is active, so only the exceptions are seen. */
	inList?: boolean;
};

/** Whether something can be chosen in new documents. */
export function ActiveMark({ active, inList }: Props) {
	if (active && inList) {
		return <span className="sr-only">Active</span>;
	}
	const Icon = active ? CircleCheck : CircleMinus;
	return (
		<span
			className={`inline-flex items-center gap-1.5 font-semibold whitespace-nowrap ${active ? "text-delivered" : "text-cancelled"}`}
		>
			<Icon className="size-4" aria-hidden />
			{active ? "Active" : "Inactive"}
		</span>
	);
}
