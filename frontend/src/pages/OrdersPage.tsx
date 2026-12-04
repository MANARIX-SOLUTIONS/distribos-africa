import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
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
import { Button, SelectField, TextField } from "../components/FormControls";
import { Empty, ErrorText, Loading } from "../components/Feedback";
import { Pager } from "../components/Pager";

export function OrdersPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState("");
  const [submitted, setSubmitted] = useState("");
  const [status, setStatus] = useState("");
  const [error, setError] = useState<unknown>(null);
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const orders = useQuery({
    queryKey: ["orders", page, submitted, status],
    queryFn: () =>
      apiGet<Page<Order>>(
        `/api/v1/orders?page=${page}&size=20&q=${encodeURIComponent(submitted)}&status=${encodeURIComponent(status)}`,
      ),
  });
  const customers = useQuery({
    queryKey: ["customers", "lookup"],
    queryFn: () => apiGet<Page<Customer>>("/api/v1/customers?size=100"),
  });
  const canWrite = permissions.data?.permissions.includes("ORDERS_WRITE") ?? false;
  const names = new Map(customers.data?.items.map((item) => [item.id, item.name]));

  return (
    <section className="page">
      <p className="eyebrow">Ventes</p>
      <h1>Commandes</h1>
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
          placeholder="CMD-2026-"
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
          {Object.entries(orderStatusLabels).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </SelectField>
        <Button type="submit">Rechercher</Button>
      </form>
      {canWrite ? (
        <OrderCreate
          onCreated={(id) => navigate(`/commandes/${id}`)}
          onError={setError}
        />
      ) : null}
      <ErrorText error={error ?? orders.error} />
      {orders.isPending ? <Loading /> : null}
      {orders.data && orders.data.items.length === 0 ? (
        <Empty title="Aucune commande">Créez un brouillon pour commencer.</Empty>
      ) : null}
      {orders.data && orders.data.items.length > 0 ? (
        <table className="table">
          <thead>
            <tr>
              <th>Numéro</th>
              <th>Client</th>
              <th>Statut</th>
              <th>Total</th>
            </tr>
          </thead>
          <tbody>
            {orders.data.items.map((order) => (
              <tr key={order.id}>
                <td>
                  <Link to={`/commandes/${order.id}`}>{order.orderNumber}</Link>
                </td>
                <td>{names.get(order.customerId) ?? order.customerId}</td>
                <td>{orderStatusLabels[order.status] ?? order.status}</td>
                <td>
                  {order.totalAmount} {order.currencyCode}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
      <Pager
        page={orders.data?.page ?? 0}
        totalPages={orders.data?.totalPages ?? 0}
        onPage={setPage}
      />
    </section>
  );
}

type DraftLine = {
  key: string;
  productId: string;
  productUnitId: string;
  quantity: string;
};

function OrderCreate({
  onCreated,
  onError,
}: {
  onCreated: (id: string) => void;
  onError: (error: unknown) => void;
}) {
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
  const [customerId, setCustomerId] = useState("");
  const [warehouseId, setWarehouseId] = useState("");
  const [lines, setLines] = useState<DraftLine[]>([blankLine()]);
  const [pending, setPending] = useState(false);
  const activeCustomers = customers.data?.items.filter((item) => item.isActive) ?? [];
  const activeWarehouses = warehouses.data?.items.filter((item) => item.isActive) ?? [];
  const activeProducts = products.data?.items.filter((item) => item.isActive) ?? [];
  const chosenCustomer = customerId || activeCustomers[0]?.id || "";
  const chosenWarehouse = warehouseId || activeWarehouses[0]?.id || "";

  function updateLine(key: string, next: Partial<DraftLine>) {
    setLines((current) =>
      current.map((line) => (line.key === key ? { ...line, ...next } : line)),
    );
  }

  return (
    <form
      className="form-grid"
      onSubmit={(event) => {
        event.preventDefault();
        setPending(true);
        apiSend<Order>("POST", "/api/v1/orders", {
          customerId: chosenCustomer,
          warehouseId: chosenWarehouse,
          lines: lines.map((line) => ({
            productId: line.productId,
            productUnitId: line.productUnitId,
            quantity: line.quantity,
          })),
        })
          .then((order) => onCreated(order.id))
          .catch(onError)
          .finally(() => setPending(false));
      }}
    >
      <h2>Nouveau brouillon</h2>
      <SelectField
        label="Client"
        required
        value={chosenCustomer}
        onChange={(event) => setCustomerId(event.target.value)}
      >
        {activeCustomers.map((customer) => (
          <option key={customer.id} value={customer.id}>
            {customer.customerCode} — {customer.name}
          </option>
        ))}
      </SelectField>
      <SelectField
        label="Dépôt"
        required
        value={chosenWarehouse}
        onChange={(event) => setWarehouseId(event.target.value)}
      >
        {activeWarehouses.map((warehouse) => (
          <option key={warehouse.id} value={warehouse.id}>
            {warehouse.code} — {warehouse.name}
          </option>
        ))}
      </SelectField>
      {lines.map((line, index) => (
        <LineFields
          key={line.key}
          index={index}
          line={line}
          products={activeProducts}
          onChange={(next) => updateLine(line.key, next)}
        />
      ))}
      <div className="toolbar">
        <Button
          type="button"
          className="secondary"
          onClick={() => setLines((current) => [...current, blankLine()])}
        >
          Ajouter une ligne
        </Button>
        <Button
          type="submit"
          disabled={
            pending
            || !chosenCustomer
            || !chosenWarehouse
            || lines.some((line) => !line.productUnitId || !line.quantity)
          }
        >
          Créer le brouillon
        </Button>
      </div>
    </form>
  );
}

function LineFields({
  index,
  line,
  products,
  onChange,
}: {
  index: number;
  line: DraftLine;
  products: Product[];
  onChange: (next: Partial<DraftLine>) => void;
}) {
  const product = products.find((item) => item.id === line.productId);
  const units = product?.units.filter((unit) => unit.isActive) ?? [];
  return (
    <div className="toolbar">
      <SelectField
        label={`Produit ${index + 1}`}
        required
        value={line.productId}
        onChange={(event) => {
          const next = products.find((item) => item.id === event.target.value);
          const unit = next?.units.find((item) => item.isBase) ?? next?.units[0];
          onChange({
            productId: event.target.value,
            productUnitId: unit?.id ?? "",
          });
        }}
      >
        <option value="">Choisir</option>
        {products.map((item) => (
          <option key={item.id} value={item.id}>
            {item.sku} — {item.name}
          </option>
        ))}
      </SelectField>
      <SelectField
        label="Unité"
        required
        value={line.productUnitId}
        onChange={(event) => onChange({ productUnitId: event.target.value })}
      >
        {units.map((unit) => (
          <option key={unit.id} value={unit.id}>
            {unit.code}
          </option>
        ))}
      </SelectField>
      <TextField
        label="Quantité"
        required
        inputMode="decimal"
        value={line.quantity}
        onChange={(event) => onChange({ quantity: event.target.value })}
      />
    </div>
  );
}

function blankLine(): DraftLine {
  return {
    key: crypto.randomUUID(),
    productId: "",
    productUnitId: "",
    quantity: "1",
  };
}
