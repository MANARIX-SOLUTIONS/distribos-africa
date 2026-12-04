import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { apiGet, apiSend } from "../api/client";
import type { Page, Permissions, Product } from "../api/types";
import { Button, TextField } from "../components/FormControls";
import { Empty, ErrorText, Loading } from "../components/Feedback";
import { Pager } from "../components/Pager";

export function ProductsPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState("");
  const [submitted, setSubmitted] = useState("");
  const [error, setError] = useState<unknown>(null);
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const products = useQuery({
    queryKey: ["products", page, submitted],
    queryFn: () =>
      apiGet<Page<Product>>(
        `/api/v1/products?page=${page}&size=20&q=${encodeURIComponent(submitted)}`,
      ),
  });
  const canWrite = permissions.data?.permissions.includes("CATALOG_WRITE") ?? false;

  return (
    <section className="page">
      <p className="eyebrow">Opérations</p>
      <h1>Produits</h1>
      <form
        className="toolbar"
        onSubmit={(event) => {
          event.preventDefault();
          setPage(0);
          setSubmitted(query);
        }}
      >
        <TextField
          label="Recherche"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Nom ou référence"
        />
        <Button type="submit">Rechercher</Button>
      </form>
      {canWrite ? <ProductCreate onCreated={(id) => navigate(`/produits/${id}`)} onError={setError} /> : null}
      <ErrorText error={error ?? products.error} />
      {products.isPending ? <Loading /> : null}
      {products.data && products.data.items.length === 0 ? (
        <Empty title="Aucun produit">Créez le premier article du catalogue.</Empty>
      ) : null}
      {products.data && products.data.items.length > 0 ? (
        <table className="table">
          <thead>
            <tr>
              <th>Référence</th>
              <th>Nom</th>
              <th>Prix</th>
              <th>Unité</th>
              <th>Statut</th>
            </tr>
          </thead>
          <tbody>
            {products.data.items.map((product) => (
              <tr key={product.id}>
                <td>
                  <Link to={`/produits/${product.id}`}>{product.sku}</Link>
                </td>
                <td>{product.name}</td>
                <td>
                  {product.salePrice} {product.currencyCode}
                </td>
                <td>{product.baseUnit}</td>
                <td>{product.isActive ? "Actif" : "Inactif"}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
      <Pager
        page={products.data?.page ?? 0}
        totalPages={products.data?.totalPages ?? 0}
        onPage={setPage}
      />
    </section>
  );
}

function ProductCreate({
  onCreated,
  onError,
}: {
  onCreated: (id: string) => void;
  onError: (error: unknown) => void;
}) {
  const [sku, setSku] = useState("");
  const [name, setName] = useState("");
  const [price, setPrice] = useState("0.00");
  const [pending, setPending] = useState(false);

  return (
    <form
      className="toolbar"
      onSubmit={(event) => {
        event.preventDefault();
        setPending(true);
        apiSend<Product>("POST", "/api/v1/products", {
          sku,
          name,
          baseUnit: "UNITE",
          salePrice: price,
          stockAlertThreshold: "0",
        })
          .then((product) => onCreated(product.id))
          .catch(onError)
          .finally(() => setPending(false));
      }}
    >
      <TextField label="Référence" required value={sku} onChange={(event) => setSku(event.target.value)} />
      <TextField label="Nom" required value={name} onChange={(event) => setName(event.target.value)} />
      <TextField label="Prix" required value={price} onChange={(event) => setPrice(event.target.value)} />
      <Button type="submit" disabled={pending}>
        Créer
      </Button>
    </form>
  );
}
