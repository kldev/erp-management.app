// An ordinary day without saving anything, for an API that can only show data: the same reads, searches and reports.
import { DURATION, TREND_STATS, WARM_UP, WORKDAY_LIMITS, signInPeople, startTheClock, summary } from "./api.js";
import { work } from "./days.js";

const PEOPLE = Number(__ENV.PEOPLE || 100);

export const options = {
    setupTimeout: "2m",
    summaryTrendStats: TREND_STATS,
    scenarios: {
        reads: {
            executor: "constant-vus",
            vus: PEOPLE,
            duration: `${WARM_UP + DURATION}s`,
            gracefulStop: "5s",
        },
    },
    thresholds: {
        read: [WORKDAY_LIMITS.read],
        report: [WORKDAY_LIMITS.report],
        errors: ["rate<0.001"],
        // Without a single answer the limits above would pass too.
        answers: ["count>0"],
    },
};

export function setup() {
    return { people: signInPeople(PEOPLE), readOnly: true, clock: startTheClock({ day: DURATION }) };
}

export default function (data) {
    work(data.people[__VU - 1], data);
}

export const handleSummary = (data) => summary(data);
