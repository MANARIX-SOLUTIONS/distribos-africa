import { useQuery } from "@tanstack/react-query";
import { apiGet, type HealthStatus } from "../api/client";

export function FoundationPage() {
  const health = useQuery({
    queryKey: ["health"],
    queryFn: () => apiGet<HealthStatus>("/api/v1/health"),
    retry: false,
  });

  return (
    <section className="page">
      <p className="eyebrow">Tableau de bord</p>
      <h1>Socle technique</h1>
      <p className="lede">
        Les indicateurs commerciaux, opérationnels et financiers arrivent
        avec les modules métier. Cette page vérifie seulement que l'interface
        parle à l'API.
      </p>
      <div className="cards">
        <article className="card">
          <h2>API</h2>
          {health.isPending ? <p>Vérification…</p> : null}
          {health.isSuccess ? (
            <p className="ok">
              {health.data.service} · {health.data.status}
            </p>
          ) : null}
          {health.isError ? (
            <p className="warn" role="alert">
              API injoignable. Démarrez le backend et PostgreSQL.
            </p>
          ) : null}
          <a href="/swagger-ui.html">Documentation OpenAPI</a>
        </article>
        <article className="card">
          <h2>Périmètre de ce sprint</h2>
          <ul>
            <li>Monolithe modulaire, sans règle métier</li>
            <li>Erreurs au format problem+json</li>
            <li>Migrations Flyway</li>
            <li>Routes métier fermées tant que l'identité n'est pas branchée</li>
          </ul>
        </article>
      </div>
    </section>
  );
}
