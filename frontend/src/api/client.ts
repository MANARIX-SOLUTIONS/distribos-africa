import { authorizedToken, clearSession } from "../auth/oidc";

export type HealthStatus = {
  status: string;
  service: string;
};

export type ApiProblem = {
  type?: string;
  title?: string;
  status: number;
  code?: string;
  detail?: string;
  instance?: string;
  traceId?: string;
};

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly traceId?: string;

  constructor(problem: ApiProblem) {
    super(problem.detail ?? problem.title ?? "Erreur API");
    this.status = problem.status;
    this.code = problem.code ?? "INTERNAL_ERROR";
    this.traceId = problem.traceId;
  }
}

const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "";

export function apiGet<T>(path: string) {
  return apiSend<T>("GET", path);
}

export function apiSend<T>(
  method: "GET" | "POST" | "PATCH",
  path: string,
  body?: unknown,
) {
  return request<T>(method, path, body);
}

async function request<T>(
  method: string,
  path: string,
  body?: unknown,
): Promise<T> {
  const headers = new Headers({ Accept: "application/json" });
  const token = await authorizedToken();
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  if (body !== undefined) {
    headers.set("Content-Type", "application/json");
  }
  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (response.status === 401) {
    clearSession();
    if (!window.location.pathname.startsWith("/login")) {
      window.location.assign("/login");
    }
  }
  if (!response.ok) {
    throw await toApiError(response);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

async function toApiError(response: Response): Promise<ApiError> {
  try {
    const problem = (await response.json()) as ApiProblem;
    return new ApiError({ ...problem, status: problem.status ?? response.status });
  } catch {
    return new ApiError({
      status: response.status,
      code: "INTERNAL_ERROR",
      detail: "La réponse du serveur est illisible.",
    });
  }
}
