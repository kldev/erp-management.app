import { describe, expect, it } from "vitest";
import {
	periodOf,
	periodSearchSchema,
	periodText,
	stepsFrom,
	yearOf,
	yearSearchSchema,
} from "#/features/reports/period";

describe("the period of a report", () => {
	it("is the current month when the address has none, or only a half", () => {
		const month = { from: "2028-02-01", to: "2028-02-29" };
		expect(periodOf({}, "2028-02-10")).toEqual(month);
		expect(periodOf({ from: "2027-01-01" }, "2028-02-10")).toEqual(month);
		const chosen = { from: "2027-01-01", to: "2027-01-05" };
		expect(periodOf(chosen, "2028-02-10")).toEqual(chosen);
	});

	it("goes to the months around it, also over the new year", () => {
		const january = { from: "2027-01-01", to: "2027-01-31" };
		expect(stepsFrom(january, "2027-02-01")).toEqual({
			previous: { from: "2026-12-01", to: "2026-12-31" },
			next: { from: "2027-02-01", to: "2027-02-28" },
			current: { from: "2027-02-01", to: "2027-02-28" },
			year: { name: "2027", period: { from: "2027-01-01", to: "2027-02-28" } },
		});
		// February has not come yet.
		expect(stepsFrom(january, "2027-01-31").next).toBeUndefined();
	});

	it("leads from a longer period to the months outside it, and to its whole year", () => {
		const { previous, next, year } = stepsFrom(
			{ from: "2025-03-10", to: "2025-05-31" },
			"2027-01-31",
		);
		expect(previous).toEqual({ from: "2025-02-01", to: "2025-02-28" });
		expect(next).toEqual({ from: "2025-06-01", to: "2025-06-30" });
		expect(year).toEqual({ name: "2025", period: { from: "2025-01-01", to: "2025-12-31" } });
	});

	it("does not go before the first year of the API", () => {
		expect(stepsFrom({ from: "2000-01-01", to: "2000-01-31" }).previous).toBeUndefined();
	});

	it("has the name of its month, or its days", () => {
		expect(periodText({ from: "2028-02-01", to: "2028-02-29" })).toBe("February 2028");
		expect(periodText({ from: "2028-02-01", to: "2028-02-28" })).toBe("1 Feb 2028 – 28 Feb 2028");
	});

	it("has a year from the address, or the current one", () => {
		expect(yearOf(yearSearchSchema.parse({ year: 2025 }), "2027-01-31")).toBe(2025);
		for (const year of ["soon", 1999, 2100, 2025.5]) {
			expect(yearOf(yearSearchSchema.parse({ year }), "2027-01-31")).toBe(2027);
		}
	});

	it.each(["2026-02-30", "yesterday", "1.12.2026", 2026, ""])("leaves out %s", (from) => {
		expect(periodSearchSchema.parse({ from, to: "2026-12-31" })).toEqual({ to: "2026-12-31" });
	});
});
