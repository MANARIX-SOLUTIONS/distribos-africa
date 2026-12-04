import { useQuery } from "@tanstack/react-query";
import { apiGet } from "../api/client";
import type { Me } from "../api/types";
import { roleLabels } from "../api/types";
import { ErrorText, Loading } from "../components/Feedback";

export function FoundationPage() {
  const me = useQuery({
    queryKey: ["me"],
    queryFn: () => apiGet<Me>("/api/v1/me"),
  });

  return (
    <section className="page">
      <p className="eyebrow">Tableau de bord</p>
      <h1>{me.data?.activeCompany.tradeName ?? "Votre espace"}</h1>
      <p className="lede">
        Les indicateurs commerciaux, opérationnels et financiers arrivent avec
        les commandes, les stocks et la finance. Les données de référence de
        l'entreprise sont déjà disponibles.
      </p>
      {me.isPending ? <Loading /> : null}
      <ErrorText error={me.error} />
      {me.data ? (
        <div className="cards">
          <article className="card">
            <h2>Session</h2>
            <p className="ok">{me.data.displayName}</p>
            <p>{roleLabels[me.data.role] ?? me.data.role}</p>
            <p>
              {me.data.activeCompany.currencyCode} · {me.data.activeCompany.timeZone}
            </p>
          </article>
          <article className="card">
            <h2>À configurer</h2>
            <ul>
              <li>Clients et conditions de paiement</li>
              <li>Produits, unités et prix</li>
              <li>Dépôts de l'entreprise</li>
            </ul>
          </article>
        </div>
      ) : null}
    </section>
  );
}
