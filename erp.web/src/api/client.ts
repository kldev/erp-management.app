import { createServerOnlyFn } from "@tanstack/react-start";
import { appendResponseHeader, getRequestHeader, getRequestIP } from "@tanstack/react-start/server";
import { callApi } from "#/api/callApi";

/** Longer than usual only for the few requests that need it. */
type Options = RequestInit & { timeoutMs?: number };

const callFromServer = createServerOnlyFn((path: string, { timeoutMs, ...init }: Options) =>
	callApi<unknown>(path, init, {
		timeoutMs,
		apiUrl: process.env.ERP_API_URL ?? "http://127.0.0.1:8080",
		header: (name) => getRequestHeader(name),
		// Of the connection. The header of the same meaning is ignored, because anybody can send it.
		address: getRequestIP(),
		setCookie: (cookie) => appendResponseHeader("Set-Cookie", cookie),
	}),
);

/** Used by the generated client. Works only on the server: in a browser it throws. */
export function request<T>(path: string, init: Options): Promise<T> {
	return callFromServer(path, init) as Promise<T>;
}
