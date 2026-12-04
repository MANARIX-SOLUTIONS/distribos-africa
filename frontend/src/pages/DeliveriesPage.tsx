import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Link } from "react-router-dom";
import { apiGet } from "../api/client";
import type { Delivery, Driver, Order, Page, Permissions } from "../api/types";
import { deliveryStatusLabels } from "../api/types";
import { Button, SelectField, TextField } from "../components/FormControls";
import { Empty, ErrorText, Loading } from "../components/Feedback";
import { Pager } from "../components/Pager";

export function DeliveriesPage() {
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState("");
  const [submitted, setSubmitted] = useState("");
  const [status, setStatus] = useState("");
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const isDriver = permissions.data?.role === "DRIVER";
  const deliveries = useQuery({
    queryKey: ["deliveries", page, submitted, status],
    queryFn: () =>
      apiGet<Page<Delivery>>(
        `/api/v1/deliveries?page=${page}&size=20&q=${encodeURIComponent(submitted)}&status=${encodeURIComponent(status)}`,
      ),
  });
  const drivers = useQuery({
    queryKey: ["drivers"],
    queryFn: () => apiGet<Driver[]>("/api/v1/drivers"),
    enabled: !isDriver,
  });
  const orders = useQuery({
    queryKey: ["orders", "lookup"],
    queryFn: () => apiGet<Page<Order>>("/api/v1/orders?size=100"),
  });
  const driverName = (userId?: string) => {
    if (!userId) {
      return "Non assigné";
    }
    const driver = drivers.data?.find((item) => item.userId === userId);
    return driver?.displayName ?? driver?.email ?? userId;
  };
  const orderNumber = (orderId: string) =>
    orders.data?.items.find((item) => item.id === orderId)?.orderNumber ??
    orderId;

  return (
    <section className="page">
      <p className="eyebrow">Opérations</p>
      <h1>{isDriver ? "Mes livraisons" : "Livraisons"}</h1>
      <form
        className="toolbar"
        onSubmit={(event) => {
          event.preventDefault();
          setPage(0);
          setSubmitted(query);
        }}
      >
        <TextField
          label="Numéro"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="LIV-2026-"
        />
        <SelectField
          label="Statut"
          value={status}
          onChange={(event) => {
            setStatus(event.target.value);
            setPage(0);
          }}
        >
          <option value="">Tous</option>
          {Object.entries(deliveryStatusLabels).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </SelectField>
        <Button type="submit">Rechercher</Button>
      </form>
      <ErrorText error={deliveries.error} />
      {deliveries.isPending ? <Loading /> : null}
      {deliveries.data && deliveries.data.items.length === 0 ? (
        <Empty title="Aucune livraison">
          {isDriver
            ? "Les livraisons qui vous sont assignées apparaîtront ici."
            : "Créez une livraison depuis la préparation."}
        </Empty>
      ) : null}
      {deliveries.data && deliveries.data.items.length > 0 ? (
        <table className="table">
          <thead>
            <tr>
              <th>Numéro</th>
              <th>Commande</th>
              <th>Statut</th>
              {!isDriver ? <th>Livreur</th> : null}
            </tr>
          </thead>
          <tbody>
            {deliveries.data.items.map((delivery) => (
              <tr key={delivery.id}>
                <td>
                  <Link to={`/livraisons/${delivery.id}`}>
                    {delivery.deliveryNumber}
                  </Link>
                </td>
                <td>
                  <Link to={`/commandes/${delivery.orderId}`}>
                    {orderNumber(delivery.orderId)}
                  </Link>
                </td>
                <td>
                  {deliveryStatusLabels[delivery.status] ?? delivery.status}
                </td>
                {!isDriver ? (
                  <td>{driverName(delivery.assignedDriverUserId)}</td>
                ) : null}
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
      <Pager
        page={deliveries.data?.page ?? 0}
        totalPages={deliveries.data?.totalPages ?? 0}
        onPage={setPage}
      />
    </section>
  );
}
