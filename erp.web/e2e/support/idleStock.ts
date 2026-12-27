import { administrator } from "./accounts";
import { API_URL } from "./settings";

/** Written straight to the database by idle-products.sql of the API, 21 of them, from the most valuable one. */
export const SOLD_LONG_AGO = { sku: "IDLE-01", name: "Zalegający fotel 1" };
export const NEVER_SOLD = { sku: "IDLE-02", name: "Zalegający fotel 2" };

/** Another test may be building it at this very moment, and that one will do. */
export async function buildIdleStock() {
	const response = await fetch(`${API_URL}/api/reports/idle-stock/build`, {
		method: "POST",
		headers: { Cookie: await administrator(), "Sec-Fetch-Site": "same-origin" },
	});
	if (!response.ok && response.status !== 409) {
		throw new Error(`The report was not built: ${response.status}`);
	}
}
