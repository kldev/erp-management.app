import { createFileRoute } from "@tanstack/react-router";
import { AllReportsPage } from "#/features/reports/AllReportsPage";

export const Route = createFileRoute("/_app/reports/")({
	staticData: { title: "All reports", group: "Reports", permission: "reports.read" },
	component: AllReportsPage,
});
