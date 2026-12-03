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

export async function apiGet<T>(path: string): Promise<T> {
  const response = await fetch(`${baseUrl}${path}`, {
    headers: { Accept: "application/json" },
  });
  if (!response.ok) {
    throw await toApiError(response);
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
