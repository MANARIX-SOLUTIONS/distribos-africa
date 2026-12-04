import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useMemo, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { apiGet, apiSend } from "../api/client";
import type {
  Customer,
  Delivery,
  Order,
  OrderLine,
  Page,
  Permissions,
  Product,
} from "../api/types";
import { orderStatusLabels } from "../api/types";
import { Button, TextField } from "../components/FormControls";
import { Empty, ErrorText, Loading } from "../components/Feedback";

const preparable = new Set(["APPROVED", "PREPARING", "PARTIALLY_DELIVERED"]);

export function PreparationPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [selectedId, setSelectedId] = useState<string>("");
  const [quantities, setQuantities] = useState<Record<string, string>>({});
  const [error, setError] = useState<unknown>(null);
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const canWrite =
    permissions.data?.permissions.includes("DELIVERIES_WRITE") ?? false;
  const canRead =
    permissions.data?.permissions.includes("DELIVERIES_READ") ?? false;
  const orders = useQuery({
    queryKey: ["orders", "preparation"],
    enabled: canRead,
    queryFn: async () => {
      const pages = await Promise.all(
        ["APPROVED", "PREPARING", "PARTIALLY_DELIVERED"].map((status) =>
          apiGet<Page<Order>>(`/api/v1/orders?page=0&size=50&status=${status}`),
        ),
      );
      return pages.flatMap((page) => page.items);
    },
  });
  const draftHolds = useQuery({
    queryKey: ["deliveries", "draft-holds"],
    enabled: canRead,
    queryFn: () =>
      apiGet<Page<Delivery>>("/api/v1/deliveries?page=0&size=100&status=DRAFT"),
  });
  const heldByOrderLine = useMemo(() => {
    const held = new Map<string, number>();
    for (const delivery of draftHolds.data?.items ?? []) {
      for (const line of delivery.lines) {
        const key = `${delivery.orderId}:${line.orderLineId}`;
        held.set(key, (held.get(key) ?? 0) + Number(line.plannedBaseQuantity));
      }
    }
    return held;
  }, [draftHolds.data]);
  const customers = useQuery({
    queryKey: ["customers", "lookup"],
    queryFn: () => apiGet<Page<Customer>>("/api/v1/customers?size=100"),
  });
  const products = useQuery({
    queryKey: ["products", "lookup"],
    queryFn: () => apiGet<Page<Product>>("/api/v1/products?size=100"),
  });
  const queue = useMemo(
    () =>
      (orders.data ?? []).filter(
        (order) =>
          preparable.has(order.status) &&
          order.lines.some(
            (line) => availableBase(order.id, line, heldByOrderLine) > 0,
          ),
      ),
    [orders.data, heldByOrderLine],
  );
  const selected =
    queue.find((order) => order.id === selectedId) ?? queue[0] ?? null;

  const create = useMutation({
    mutationFn: (order: Order) =>
      apiSend<Delivery>("POST", "/api/v1/deliveries", {
        orderId: order.id,
        lines: order.lines
          .map((line) => {
            const remaining = availableQty(order.id, line, heldByOrderLine);
            const planned = quantities[line.id] ?? String(remaining);
            return {
              orderLineId: line.id,
              plannedQuantity: planned,
            };
          })
          .filter((line) => Number(line.plannedQuantity) > 0),
      }),
    onSuccess: async (delivery) => {
      await queryClient.invalidateQueries({ queryKey: ["orders"] });
      await queryClient.invalidateQueries({ queryKey: ["deliveries"] });
      navigate(`/livraisons/${delivery.id}`);
    },
    onError: setError,
  });

  const customerName = (customerId: string) =>
    customers.data?.items.find((item) => item.id === customerId)?.name ??
    customerId;
  const productName = (productId: string) =>
    products.data?.items.find((item) => item.id === productId)?.name ??
    productId;

  if (permissions.data && !canRead) {
    return (
      <section className="page">
        <h1>Préparation</h1>
        <Empty title="Accès refusé">
          Ce module est réservé aux rôles dépôt et administration.
        </Empty>
      </section>
    );
  }

  return (
    <section className="page">
      <p className="eyebrow">Opérations</p>
      <h1>Préparation</h1>
      <p className="lede">
        File des commandes confirmées avec un reliquat à livrer (hors brouillons
        déjà préparés).
      </p>
      <ErrorText error={error ?? orders.error ?? draftHolds.error} />
      {orders.isPending || draftHolds.isPending ? <Loading /> : null}
      {!orders.isPending && !draftHolds.isPending && queue.length === 0 ? (
        <Empty title="Rien à préparer">
          Les commandes confirmées avec un reliquat libre apparaîtront ici.
        </Empty>
      ) : null}
      {queue.length > 0 ? (
        <div className="split-pane">
          <table className="table">
            <thead>
              <tr>
                <th>Commande</th>
                <th>Client</th>
                <th>Statut</th>
              </tr>
            </thead>
            <tbody>
              {queue.map((order) => (
                <tr
                  key={order.id}
                  className={
                    (selected?.id ?? "") === order.id
                      ? "is-selected"
                      : undefined
                  }
                  onClick={() => {
                    setSelectedId(order.id);
                    setQuantities({});
                  }}
                >
                  <td>
                    <button type="button" className="linkish">
                      {order.orderNumber}
                    </button>
                  </td>
                  <td>{customerName(order.customerId)}</td>
                  <td>{orderStatusLabels[order.status] ?? order.status}</td>
                </tr>
              ))}
            </tbody>
          </table>
          {selected ? (
            <div className="panel">
              <h2>{selected.orderNumber}</h2>
              <p>
                <Link to={`/commandes/${selected.id}`}>Voir la commande</Link>
                {" · "}
                <Link to="/livraisons">Brouillons ouverts</Link>
              </p>
              <table className="table">
                <thead>
                  <tr>
                    <th>Produit</th>
                    <th>Reliquat libre</th>
                    <th>À préparer</th>
                  </tr>
                </thead>
                <tbody>
                  {selected.lines
                    .filter(
                      (line) =>
                        availableBase(selected.id, line, heldByOrderLine) > 0,
                    )
                    .map((line) => {
                      const remaining = availableQty(
                        selected.id,
                        line,
                        heldByOrderLine,
                      );
                      return (
                        <tr key={line.id}>
                          <td>{productName(line.productId)}</td>
                          <td>
                            {remaining} {line.unitCode}
                          </td>
                          <td>
                            <TextField
                              label="Quantité"
                              inputMode="decimal"
                              value={quantities[line.id] ?? String(remaining)}
                              onChange={(event) =>
                                setQuantities((current) => ({
                                  ...current,
                                  [line.id]: event.target.value,
                                }))
                              }
                            />
                          </td>
                        </tr>
                      );
                    })}
                </tbody>
              </table>
              {canWrite ? (
                <Button
                  type="button"
                  disabled={create.isPending}
                  onClick={() => create.mutate(selected)}
                >
                  Créer la livraison
                </Button>
              ) : (
                <p>Lecture seule — création réservée au dépôt.</p>
              )}
            </div>
          ) : null}
        </div>
      ) : null}
    </section>
  );
}

function remainingBase(line: OrderLine) {
  return Number(line.baseQuantity) - Number(line.deliveredBaseQuantity ?? 0);
}

function availableBase(
  orderId: string,
  line: OrderLine,
  heldByOrderLine: Map<string, number>,
) {
  const held = heldByOrderLine.get(`${orderId}:${line.id}`) ?? 0;
  return remainingBase(line) - held;
}

function availableQty(
  orderId: string,
  line: OrderLine,
  heldByOrderLine: Map<string, number>,
) {
  const factor = Number(line.conversionFactor) || 1;
  return Number(
    (availableBase(orderId, line, heldByOrderLine) / factor).toFixed(3),
  );
}
