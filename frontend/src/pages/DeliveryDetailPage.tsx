import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { apiGet, apiSend } from "../api/client";
import type {
  Delivery,
  DeliveryValidationResult,
  Driver,
  Order,
  Page,
  Permissions,
  Product,
} from "../api/types";
import { deliveryStatusLabels } from "../api/types";
import { Button, SelectField, TextField } from "../components/FormControls";
import { ErrorText, Loading } from "../components/Feedback";

export function DeliveryDetailPage() {
  const { deliveryId = "" } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const delivery = useQuery({
    queryKey: ["delivery", deliveryId],
    queryFn: () => apiGet<Delivery>(`/api/v1/deliveries/${deliveryId}`),
  });
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const drivers = useQuery({
    queryKey: ["drivers"],
    queryFn: () => apiGet<Driver[]>("/api/v1/drivers"),
    enabled: permissions.data?.role !== "DRIVER",
  });
  const order = useQuery({
    queryKey: ["order", delivery.data?.orderId],
    queryFn: () => apiGet<Order>(`/api/v1/orders/${delivery.data?.orderId}`),
    enabled: Boolean(delivery.data?.orderId),
  });
  const products = useQuery({
    queryKey: ["products", "lookup"],
    queryFn: () => apiGet<Page<Product>>("/api/v1/products?size=100"),
  });
  const current = delivery.data;
  const rights = permissions.data?.permissions ?? [];
  const canWrite = rights.includes("DELIVERIES_WRITE");
  const canValidate = rights.includes("DELIVERIES_VALIDATE");
  const isDriver = permissions.data?.role === "DRIVER";
  const productName = (productId: string) =>
    products.data?.items.find((item) => item.id === productId)?.name ??
    productId;

  return (
    <section className={`page ${isDriver ? "delivery-driver" : ""}`}>
      <p className="eyebrow">{isDriver ? "Terrain" : "Livraisons"}</p>
      <h1>{current?.deliveryNumber ?? "Livraison"}</h1>
      <p>
        <Link to="/livraisons">Retour à la liste</Link>
        {!isDriver && order.data ? (
          <>
            {" · "}
            <Link to={`/commandes/${order.data.id}`}>
              {order.data.orderNumber}
            </Link>
          </>
        ) : null}
      </p>
      {delivery.isPending ? <Loading /> : null}
      <ErrorText error={delivery.error} />
      {current ? (
        <DeliveryBody
          key={`${current.id}-${current.version}-${current.status}`}
          delivery={current}
          drivers={drivers.data ?? []}
          canWrite={canWrite}
          canValidate={canValidate}
          isDriver={isDriver}
          productName={productName}
          onRefresh={async () => {
            await queryClient.invalidateQueries({
              queryKey: ["delivery", deliveryId],
            });
            await queryClient.invalidateQueries({ queryKey: ["deliveries"] });
            await queryClient.invalidateQueries({ queryKey: ["orders"] });
            await queryClient.invalidateQueries({ queryKey: ["stock"] });
          }}
          onSaved={(saved) => {
            queryClient.setQueryData(["delivery", deliveryId], saved);
          }}
          onBack={() => navigate("/livraisons")}
        />
      ) : null}
    </section>
  );
}

function DeliveryBody({
  delivery,
  drivers,
  canWrite,
  canValidate,
  isDriver,
  productName,
  onRefresh,
  onSaved,
  onBack,
}: {
  delivery: Delivery;
  drivers: Driver[];
  canWrite: boolean;
  canValidate: boolean;
  isDriver: boolean;
  productName: (productId: string) => string;
  onRefresh: () => Promise<void>;
  onSaved: (delivery: Delivery) => void;
  onBack: () => void;
}) {
  const [driverId, setDriverId] = useState(delivery.assignedDriverUserId ?? "");
  const [receivedByName, setReceivedByName] = useState(
    delivery.receivedByName ?? "",
  );
  const [podObjectKey, setPodObjectKey] = useState(delivery.podObjectKey ?? "");
  const [plannedQty, setPlannedQty] = useState<Record<string, string>>(
    Object.fromEntries(
      delivery.lines.map((line) => [line.id, line.plannedQuantity]),
    ),
  );
  const [deliveredQty, setDeliveredQty] = useState<Record<string, string>>(
    Object.fromEntries(
      delivery.lines.map((line) => [
        line.id,
        line.deliveredQuantity ?? line.plannedQuantity,
      ]),
    ),
  );
  const isDraft = delivery.status === "DRAFT";

  const saveDraft = useMutation({
    mutationFn: () =>
      apiSend<Delivery>("PATCH", `/api/v1/deliveries/${delivery.id}`, {
        ...(driverId ? { assignedDriverUserId: driverId } : {}),
        lines: delivery.lines.map((line) => ({
          orderLineId: line.orderLineId,
          plannedQuantity: plannedQty[line.id] ?? line.plannedQuantity,
        })),
        expectedVersion: delivery.version,
      }),
    onSuccess: async (saved) => {
      onSaved(saved);
      await onRefresh();
    },
  });

  const cancel = useMutation({
    mutationFn: () =>
      apiSend<Delivery>("POST", `/api/v1/deliveries/${delivery.id}/cancel`, {
        expectedVersion: delivery.version,
      }),
    onSuccess: async (saved) => {
      onSaved(saved);
      await onRefresh();
    },
  });

  const validate = useMutation({
    mutationFn: () =>
      apiSend<DeliveryValidationResult>(
        "POST",
        `/api/v1/deliveries/${delivery.id}/validate`,
        {
          deliveredAt: new Date().toISOString(),
          receivedByName: receivedByName || undefined,
          proofOfDelivery: podObjectKey
            ? { objectKey: podObjectKey }
            : undefined,
          expectedVersion: delivery.version,
          lines: delivery.lines.map((line) => ({
            deliveryLineId: line.id,
            deliveredQuantity: deliveredQty[line.id] ?? line.plannedQuantity,
          })),
        },
      ),
    onSuccess: async () => {
      await onRefresh();
    },
  });

  return (
    <>
      <ErrorText error={saveDraft.error ?? cancel.error ?? validate.error} />
      <p className="status-pill">
        {deliveryStatusLabels[delivery.status] ?? delivery.status}
        {delivery.invoiceEligible ? " · éligible facture" : ""}
      </p>
      <table className="table">
        <thead>
          <tr>
            <th>Produit</th>
            <th>Prévu</th>
            <th>{isDraft ? "Livré" : "Confirmé"}</th>
          </tr>
        </thead>
        <tbody>
          {delivery.lines.map((line) => (
            <tr key={line.id}>
              <td>{productName(line.productId)}</td>
              <td>
                {isDraft && canWrite && !isDriver ? (
                  <TextField
                    label="Quantité prévue"
                    inputMode="decimal"
                    value={plannedQty[line.id] ?? line.plannedQuantity}
                    onChange={(event) =>
                      setPlannedQty((state) => ({
                        ...state,
                        [line.id]: event.target.value,
                      }))
                    }
                  />
                ) : (
                  `${line.plannedQuantity} ${line.unitCode}`
                )}
              </td>
              <td>
                {isDraft && canValidate ? (
                  <TextField
                    label="Quantité livrée"
                    inputMode="decimal"
                    value={deliveredQty[line.id] ?? line.plannedQuantity}
                    onChange={(event) =>
                      setDeliveredQty((state) => ({
                        ...state,
                        [line.id]: event.target.value,
                      }))
                    }
                  />
                ) : (
                  `${line.deliveredQuantity ?? "—"} ${line.unitCode}`
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      {isDraft && canWrite && !isDriver ? (
        <form
          className="form-grid"
          onSubmit={(event) => {
            event.preventDefault();
            saveDraft.mutate();
          }}
        >
          <h2>Préparation et affectation</h2>
          <SelectField
            label="Livreur"
            value={driverId}
            onChange={(event) => setDriverId(event.target.value)}
          >
            <option value="">Non assigné</option>
            {drivers.map((driver) => (
              <option key={driver.userId} value={driver.userId}>
                {driver.displayName ?? driver.email}
              </option>
            ))}
          </SelectField>
          <Button type="submit" disabled={saveDraft.isPending}>
            Enregistrer le brouillon
          </Button>
        </form>
      ) : null}

      {isDraft && canValidate ? (
        <form
          className="form-grid delivery-confirm"
          onSubmit={(event) => {
            event.preventDefault();
            validate.mutate();
          }}
        >
          <h2>Confirmation</h2>
          <TextField
            label="Reçu par"
            value={receivedByName}
            onChange={(event) => setReceivedByName(event.target.value)}
            placeholder="M. Ndiaye"
          />
          <TextField
            label="Preuve (référence fichier)"
            value={podObjectKey}
            onChange={(event) => setPodObjectKey(event.target.value)}
            placeholder="deliveries/2026/12/POD-00045.jpg"
          />
          <Button
            type="submit"
            className="primary-action"
            disabled={validate.isPending}
          >
            Valider la livraison
          </Button>
        </form>
      ) : null}

      {isDraft && canWrite ? (
        <div className="toolbar">
          <Button
            type="button"
            className="secondary"
            disabled={cancel.isPending}
            onClick={() => cancel.mutate()}
          >
            Annuler le brouillon
          </Button>
        </div>
      ) : null}

      {delivery.status === "VALIDATED" ? (
        <div className="panel">
          <p>
            Validée le{" "}
            {delivery.validatedAt
              ? new Date(delivery.validatedAt).toLocaleString("fr-FR")
              : "—"}
          </p>
          {delivery.receivedByName ? (
            <p>Reçu par {delivery.receivedByName}</p>
          ) : null}
          {delivery.podObjectKey ? (
            <p>Preuve : {delivery.podObjectKey}</p>
          ) : null}
          <Button type="button" className="secondary" onClick={onBack}>
            Retour
          </Button>
        </div>
      ) : null}
    </>
  );
}
