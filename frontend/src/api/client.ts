const XSRF_COOKIE = "XSRF-TOKEN";
const XSRF_HEADER = "X-XSRF-TOKEN";

/** Error HTTP de la API. `userMessage` solo existe si el backend mandó un texto apto para mostrar. */
export class ApiError extends Error {
  readonly status: number;
  readonly userMessage?: string;

  constructor(status: number, userMessage?: string) {
    super(`La API respondió ${status}`);
    this.status = status;
    this.userMessage = userMessage;
  }
}

interface RequestOptions {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
  signal?: AbortSignal;
  /** En login y al restaurar la sesión un 401 es una respuesta esperada, no una sesión vencida. */
  expectUnauthorized?: boolean;
}

let onSessionExpired: (() => void) | null = null;

export function setSessionExpiredHandler(handler: (() => void) | null) {
  onSessionExpired = handler;
}

function readCookie(name: string): string | undefined {
  return document.cookie
    .split("; ")
    .find((cookie) => cookie.startsWith(`${name}=`))
    ?.slice(name.length + 1);
}

async function readUserMessage(res: Response): Promise<string | undefined> {
  if (res.status >= 500) return undefined;
  const data: unknown = await res.json().catch(() => null);
  const message = (data as { message?: unknown } | null)?.message;
  return typeof message === "string" ? message : undefined;
}

/**
 * Único punto de acceso a la API. La sesión viaja en una cookie HttpOnly que agrega el navegador;
 * las escrituras repiten el token CSRF en un header.
 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = "GET", body, signal, expectUnauthorized = false } = options;

  const headers: Record<string, string> = {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  const xsrfToken = readCookie(XSRF_COOKIE);
  if (method !== "GET" && xsrfToken) headers[XSRF_HEADER] = decodeURIComponent(xsrfToken);

  const res = await fetch(`${import.meta.env.VITE_BASE_URL}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
    signal,
  });

  if (!res.ok) {
    if (res.status === 401 && !expectUnauthorized) onSessionExpired?.();
    throw new ApiError(res.status, await readUserMessage(res));
  }
  return (res.status === 204 ? undefined : await res.json()) as T;
}
