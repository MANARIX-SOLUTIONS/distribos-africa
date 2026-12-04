import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { apiGet, apiSend } from "../api/client";
import type {
  Customer,
  Order,
  Page,
  Permissions,
  Product,
  Warehouse,
} from "../api/types";
import { orderStatusLabels } from "../api/types";
import { Button } from "../components/FormControls";
import { ErrorText, Loading } from "../components/Feedback";

export function OrderDetailPage() {
  const { orderId = "" } = useParams();
  const queryClient = useQueryClient();
  const order = useQuery({
    queryKey: ["order", orderId],
    queryFn: () => apiGet<Order>(`/api/v1/orders/${orderId}`),
  });
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const customers = useQuery({
    queryKey: ["customers", "lookup"],
    queryFn: () => apiGet<Page<Customer>>("/api/v1/customers?size=100"),
  });
  const warehouses = useQuery({
    queryKey: ["warehouses"],
    queryFn: () => apiGet<Page<Warehouse>>("/api/v1/warehouses?size=100"),
  });
  const products = useQuery({
    queryKey: ["products", "lookup"],
    queryFn: () => apiGet<Page<Product>>("/api/v1/products?size=100"),
  });
  const rights = permissions.data?.permissions ?? [];
  const canWrite = rights.includes("ORDERS_WRITE");
  const canReserve = rights.includes("STOCK_RESERVE");
  const current = order.data;
  const action = useMutation({
    mutationFn: (input: {
      path: "submit" | "approve" | "cancel";
      version: number;
    }) =>
      apiSend<Order>("POST", `/api/v1/orders/${orderId}/${input.path}`, {
        expectedVersion: input.version,
      }),
    onSuccess: async (saved) => {
      queryClient.setQueryData(["order", orderId], saved);
      await queryClient.invalidateQueries({ queryKey: ["orders"] });
      await queryClient.invalidateQueries({ queryKey: ["stock"] });
    },
  });
  const customer = customers.data?.items.find(
    (item) => item.id === current?.customerId,
  );
  const warehouse = warehouses.data?.items.find(
    (item) => item.id === current?.warehouseId,
  );
  const productName = (productId: string) =>
    products.data?.items.find((item) => item.id === productId)?.name ??
    productId;

  return (
    <section className="page">
      <p className="eyebrow">Commandes</p>
      <h1>{current?.orderNumber ?? "Commande"}</h1>
      <p>
        <Link to="/commandes">Retour à la liste</Link>
      </p>
      {order.isPending ? <Loading /> : null}
      <ErrorText error={order.error ?? action.error} />
      {current ? (
        <>
          <p>
            {orderStatusLabels[current.status] ?? current.status}
            {" · "}
            {customer?.name ?? current.customerId}
            {" · "}
            {warehouse?.name ?? current.warehouseId}
          </p>
          <p>
            Total {current.totalAmount} {current.currencyCode}
            {current.discountAmount !== "0.00"
              ? ` · remise ${current.discountAmount}`
              : ""}
          </p>
          <table className="table">
            <thead>
              <tr>
                <th>Produit</th>
                <th>Quantité</th>
                <th>Prix</th>
                <th>Total</th>
                <th>Réservé</th>
                <th>Livré</th>
                <th>Reliquat</th>
                <th>En attente</th>
              </tr>
            </thead>
            <tbody>
              {current.lines.map((line) => {
                const remaining = (
                  Number(line.baseQuantity) -
                  Number(line.deliveredBaseQuantity ?? 0)
                ).toFixed(3);
                return (
                  <tr key={line.id}>
                    <td>{productName(line.productId)}</td>
                    <td>
                      {line.quantity} {line.unitCode}
                    </td>
                    <td>{line.unitPrice}</td>
                    <td>{line.lineTotal}</td>
                    <td>{line.reservedBaseQuantity}</td>
                    <td>{line.deliveredBaseQuantity ?? "0.000"}</td>
                    <td>{remaining}</td>
                    <td>{line.backorderedBaseQuantity}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
          {["APPROVED", "PREPARING", "PARTIALLY_DELIVERED"].includes(
            current.status,
          ) ? (
            <p>
              <Link to="/preparation">Préparer une livraison</Link>
              {" · "}
              <Link to="/livraisons">Voir les livraisons</Link>
            </p>
          ) : null}
          <div className="toolbar">
            {current.status === "DRAFT" && canWrite ? (
              <Button
                type="button"
                disabled={action.isPending}
                onClick={() =>
                  action.mutate({ path: "submit", version: current.version })
                }
              >
                Soumettre
              </Button>
            ) : null}
            {current.status === "SUBMITTED" && canReserve ? (
              <Button
                type="button"
                disabled={action.isPending}
                onClick={() =>
                  action.mutate({ path: "approve", version: current.version })
                }
              >
                Confirmer
              </Button>
            ) : null}
            {canCancel(current.status, canWrite, canReserve) ? (
              <Button
                type="button"
                className="secondary"
                disabled={action.isPending}
                onClick={() =>
                  action.mutate({ path: "cancel", version: current.version })
                }
              >
                Annuler
              </Button>
            ) : null}
          </div>
        </>
      ) : null}
    </section>
  );
}

function canCancel(status: string, canWrite: boolean, canReserve: boolean) {
  if (status === "DRAFT" || status === "SUBMITTED") {
    return canWrite;
  }
  return status === "APPROVED" && canReserve;
}
