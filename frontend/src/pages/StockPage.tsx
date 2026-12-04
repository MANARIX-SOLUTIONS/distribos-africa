import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { apiGet, apiSend } from "../api/client";
import type {
  Page,
  Permissions,
  Product,
  StockItem,
  StockMovement,
  Warehouse,
} from "../api/types";
import { movementTypeLabels } from "../api/types";
import { Button, SelectField, TextField } from "../components/FormControls";
import { Empty, ErrorText, Loading } from "../components/Feedback";
import { Pager } from "../components/Pager";

export function StockPage() {
  const queryClient = useQueryClient();
  const [warehouseId, setWarehouseId] = useState("");
  const [page, setPage] = useState(0);
  const [movementPage, setMovementPage] = useState(0);
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const warehouses = useQuery({
    queryKey: ["warehouses"],
    queryFn: () => apiGet<Page<Warehouse>>("/api/v1/warehouses?size=100"),
  });
  const products = useQuery({
    queryKey: ["products", "lookup"],
    queryFn: () => apiGet<Page<Product>>("/api/v1/products?size=100"),
  });
  const activeWarehouses = warehouses.data?.items.filter((item) => item.isActive) ?? [];
  const selectedWarehouse = warehouseId || activeWarehouses[0]?.id || "";
  const canWrite = permissions.data?.permissions.includes("STOCK_WRITE") ?? false;
  const stock = useQuery({
    queryKey: ["stock", selectedWarehouse, page],
    enabled: selectedWarehouse.length > 0,
    queryFn: () =>
      apiGet<Page<StockItem>>(
        `/api/v1/warehouses/${selectedWarehouse}/stock?page=${page}&size=20`,
      ),
  });
  const movements = useQuery({
    queryKey: ["stock-movements", selectedWarehouse, movementPage],
    enabled: selectedWarehouse.length > 0,
    queryFn: () =>
      apiGet<Page<StockMovement>>(
        `/api/v1/stock/movements?warehouseId=${selectedWarehouse}&page=${movementPage}&size=20`,
      ),
  });
  const names = new Map(products.data?.items.map((item) => [item.id, item.name]));

  return (
    <section className="page">
      <p className="eyebrow">Opérations</p>
      <h1>Stock</h1>
      <p className="lede">Le disponible est le physique moins le réservé.</p>
      <SelectField
        label="Dépôt"
        value={selectedWarehouse}
        onChange={(event) => {
          setWarehouseId(event.target.value);
          setPage(0);
          setMovementPage(0);
        }}
      >
        {activeWarehouses.map((warehouse) => (
          <option key={warehouse.id} value={warehouse.id}>
            {warehouse.code} — {warehouse.name}
          </option>
        ))}
      </SelectField>
      {activeWarehouses.length === 0 && warehouses.data ? (
        <Empty title="Aucun dépôt">Ajoutez un dépôt avant de tenir le stock.</Empty>
      ) : null}
      <ErrorText error={stock.error ?? movements.error ?? warehouses.error} />
      {canWrite && selectedWarehouse ? (
        <StockForms
          warehouseId={selectedWarehouse}
          products={products.data?.items.filter((item) => item.isActive) ?? []}
          onSaved={async () => {
            await queryClient.invalidateQueries({ queryKey: ["stock"] });
            await queryClient.invalidateQueries({ queryKey: ["stock-movements"] });
          }}
        />
      ) : null}
      {stock.isPending && selectedWarehouse ? <Loading /> : null}
      {stock.data && stock.data.items.length === 0 ? (
        <Empty title="Aucun stock">Enregistrez une entrée pour ce dépôt.</Empty>
      ) : null}
      {stock.data && stock.data.items.length > 0 ? (
        <table className="table">
          <thead>
            <tr>
              <th>Produit</th>
              <th>Physique</th>
              <th>Réservé</th>
              <th>Disponible</th>
            </tr>
          </thead>
          <tbody>
            {stock.data.items.map((item) => (
              <tr key={item.productId}>
                <td>{names.get(item.productId) ?? item.productId}</td>
                <td>{item.physical}</td>
                <td>{item.reserved}</td>
                <td>{item.available}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
      <Pager page={stock.data?.page ?? 0} totalPages={stock.data?.totalPages ?? 0} onPage={setPage} />
      <h2>Mouvements</h2>
      {movements.data && movements.data.items.length === 0 ? (
        <Empty title="Aucun mouvement">Les entrées et réservations apparaîtront ici.</Empty>
      ) : null}
      {movements.data && movements.data.items.length > 0 ? (
        <table className="table">
          <thead>
            <tr>
              <th>Date</th>
              <th>Type</th>
              <th>Produit</th>
              <th>Quantité</th>
              <th>Motif</th>
            </tr>
          </thead>
          <tbody>
            {movements.data.items.map((movement) => (
              <tr key={movement.id}>
                <td>{new Date(movement.createdAt).toLocaleString("fr-FR")}</td>
                <td>{movementTypeLabels[movement.movementType] ?? movement.movementType}</td>
                <td>{names.get(movement.productId) ?? movement.productId}</td>
                <td>{movement.quantity}</td>
                <td>{movement.reason ?? "—"}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
      <Pager
        page={movements.data?.page ?? 0}
        totalPages={movements.data?.totalPages ?? 0}
        onPage={setMovementPage}
      />
    </section>
  );
}

function StockForms({
  warehouseId,
  products,
  onSaved,
}: {
  warehouseId: string;
  products: Product[];
  onSaved: () => Promise<void>;
}) {
  const [productId, setProductId] = useState("");
  const [quantity, setQuantity] = useState("100");
  const [adjustment, setAdjustment] = useState("");
  const [reason, setReason] = useState("");
  const selectedProduct = productId || products[0]?.id || "";
  const receive = useMutation({
    mutationFn: () =>
      apiSend("POST", "/api/v1/stock/receipts", {
        warehouseId,
        productId: selectedProduct,
        quantity,
      }),
    onSuccess: async () => {
      setQuantity("100");
      await onSaved();
    },
  });
  const adjust = useMutation({
    mutationFn: () =>
      apiSend("POST", "/api/v1/stock/adjustments", {
        warehouseId,
        productId: selectedProduct,
        quantity: adjustment,
        reason,
      }),
    onSuccess: async () => {
      setAdjustment("");
      setReason("");
      await onSaved();
    },
  });

  return (
    <>
      <form
        className="toolbar"
        onSubmit={(event) => {
          event.preventDefault();
          receive.mutate();
        }}
      >
        <SelectField
          label="Produit"
          required
          value={selectedProduct}
          onChange={(event) => setProductId(event.target.value)}
        >
          {products.map((product) => (
            <option key={product.id} value={product.id}>
              {product.sku} — {product.name}
            </option>
          ))}
        </SelectField>
        <TextField
          label="Entrée (unité de base)"
          required
          inputMode="decimal"
          value={quantity}
          onChange={(event) => setQuantity(event.target.value)}
        />
        <Button type="submit" disabled={receive.isPending || !selectedProduct}>
          Entrer le stock
        </Button>
      </form>
      <form
        className="toolbar"
        onSubmit={(event) => {
          event.preventDefault();
          adjust.mutate();
        }}
      >
        <TextField
          label="Ajustement"
          required
          inputMode="decimal"
          placeholder="-1 ou 2"
          value={adjustment}
          onChange={(event) => setAdjustment(event.target.value)}
        />
        <TextField
          label="Motif"
          required
          maxLength={240}
          value={reason}
          onChange={(event) => setReason(event.target.value)}
        />
        <Button
          type="submit"
          className="secondary"
          disabled={adjust.isPending || !selectedProduct || !reason.trim()}
        >
          Ajuster
        </Button>
      </form>
      <ErrorText error={receive.error ?? adjust.error} />
    </>
  );
}
