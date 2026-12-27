import { useRouter } from "@tanstack/react-router";
import {
	Boxes,
	Building2,
	ChartNoAxesColumn,
	ChartPie,
	ClipboardList,
	ContactRound,
	HandCoins,
	History,
	Hourglass,
	House,
	KeyRound,
	type LucideIcon,
	Package,
	PackageCheck,
	ReceiptText,
	ShoppingCart,
	Tags,
	TrendingUp,
	UserCog,
	Users,
} from "lucide-react";
import { useMe } from "#/features/auth/authQueries";

const PAGES = [
	{ to: "/", icon: House },
	{ to: "/orders", icon: ClipboardList },
	{ to: "/customers", icon: Users },
	{ to: "/invoices", icon: ReceiptText },
	{ to: "/purchases", icon: ShoppingCart },
	{ to: "/suppliers", icon: Building2 },
	{ to: "/products", icon: Package },
	{ to: "/categories", icon: Tags },
	{ to: "/reports", icon: ChartPie, opens: true },
	{ to: "/accounts", icon: UserCog },
	{ to: "/audit/changes", icon: History },
	{ to: "/audit/sign-ins", icon: KeyRound },
] as const satisfies Entry[];

/** They have a menu of their own, so the main one stays short. A new report is added here. */
const REPORTS = [
	{
		to: "/reports/sales",
		icon: ChartNoAxesColumn,
		group: "Sales",
		about:
			"Net sales of a month, a year or any other period, with the largest customers and products.",
	},
	{
		to: "/reports/sales-growth",
		icon: TrendingUp,
		group: "Sales",
		about: "How much the sales of each month rose or fell.",
	},
	{
		to: "/reports/orders-by-person",
		icon: ContactRound,
		group: "Sales",
		about: "How many orders each person added, week by week.",
	},
	{
		to: "/reports/receivables",
		icon: HandCoins,
		group: "Sales",
		about: "What customers have to pay, and how late they are.",
	},
	{
		to: "/reports/purchases",
		icon: PackageCheck,
		group: "Purchasing",
		about: "Value of the received goods, with the largest suppliers.",
	},
	{
		to: "/reports/stock-value",
		icon: Boxes,
		group: "Warehouse",
		about: "What the goods in the warehouse are worth now.",
	},
	{
		to: "/reports/idle-stock",
		icon: Hourglass,
		group: "Warehouse",
		about: "Goods that nobody has bought for a long time.",
	},
] as const satisfies Entry[];

const NEW_PAGES = [
	{ to: "/orders/new", name: "Order", icon: ClipboardList },
	{ to: "/invoices/new", name: "Invoice", icon: ReceiptText },
	{ to: "/purchases/new", name: "Purchase", icon: ShoppingCart },
] as const;

type Entry = {
	to: string;
	icon: LucideIcon;
	/** Instead of the group from the route. */
	group?: string;
	about?: string;
	/** The page opens a menu of its own. */
	opens?: boolean;
};

export type MenuPage = Entry & {
	to: (typeof PAGES | typeof REPORTS)[number]["to"];
	title: string;
};
export type MenuGroup = { name: string | undefined; pages: MenuPage[] };

export const useMenu = () => useGroups(PAGES);

export const useReports = () => useGroups(REPORTS);

/** Documents this person may add. */
export function useNewPages() {
	const { permissions } = useMe();
	const { routesByPath } = useRouter();
	return NEW_PAGES.filter(({ to }) => {
		const permission = routesByPath[to].options.staticData?.permission;
		return !permission || permissions.includes(permission);
	});
}

/** The icon the menu has for this address. */
export const iconOf = (address: string) =>
	[...PAGES, ...REPORTS].find(({ to }) => to === address)?.icon;

/** Pages this person may open, in groups. A group without pages is left out. */
function useGroups(entries: readonly Omit<MenuPage, "title">[]): MenuGroup[] {
	const { permissions } = useMe();
	const { routesByPath } = useRouter();
	const groups: MenuGroup[] = [];
	for (const page of entries) {
		// The keys have no slash at the end, but the type of an index route has one.
		const path = page.to as keyof typeof routesByPath;
		const { title = page.to, permission, ...route } = routesByPath[path].options.staticData ?? {};
		if (permission && !permissions.includes(permission)) {
			continue;
		}
		const group = page.group ?? route.group;
		let last = groups.at(-1);
		if (last?.name !== group || !last) {
			last = { name: group, pages: [] };
			groups.push(last);
		}
		last.pages.push({ ...page, title });
	}
	return groups;
}
