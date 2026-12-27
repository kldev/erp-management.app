import { describe, expect, it } from "vitest";
import { weekOf, weekSearchSchema, weekStepsFrom, weeksText } from "#/features/reports/weeks";

const SUNDAY = "2026-12-27";

describe("weekOf", () => {
	it.each([
		[undefined, "2026-12-21"],
		["2026-12-20", "2026-12-14"],
		["2026-01-01", "2025-12-29"],
		["2027-05-01", "2026-12-21"],
	])("of %s is %s", (week, monday) => {
		expect(weekOf({ week }, SUNDAY)).toBe(monday);
	});
});

describe("weekStepsFrom", () => {
	it("goes by eight weeks and stops at the current one", () => {
		expect(weekStepsFrom("2026-12-21", SUNDAY)).toEqual({
			previous: "2026-10-26",
			next: undefined,
			current: "2026-12-21",
		});
		expect(weekStepsFrom("2026-10-26", SUNDAY).next).toBe("2026-12-21");
		expect(weekStepsFrom("2026-12-07", SUNDAY).next).toBe("2026-12-21");
		expect(weekStepsFrom("2026-01-05", SUNDAY).next).toBe("2026-03-02");
	});

	it("does not go before the first day that the API knows", () => {
		expect(weekStepsFrom("2000-02-21", SUNDAY).previous).toBeUndefined();
		expect(weekStepsFrom("2000-02-28", SUNDAY).previous).toBe("2000-01-03");
	});
});

it("names the first and the last day", () => {
	expect(weeksText("2026-12-21")).toBe("2 Nov 2026 – 27 Dec 2026");
});

it("leaves a wrong week out of the address", () => {
	for (const week of ["soon", "2026-02-30", "1999-12-31", 5]) {
		expect(weekSearchSchema.parse({ week })).toEqual({ week: undefined });
	}
	expect(weekSearchSchema.parse({ week: "2026-12-20" })).toEqual({ week: "2026-12-20" });
});
