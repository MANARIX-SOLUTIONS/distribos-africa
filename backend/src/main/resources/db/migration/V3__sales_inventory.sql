-- Sprint 2: sales orders and warehouse stock.
-- Quantities on stock rows are in the product base unit.

CREATE TABLE order_numbers (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  year integer NOT NULL,
  last_value integer NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT order_numbers_company_year_unique UNIQUE (company_id, year),
  CONSTRAINT order_numbers_last_value_non_negative CHECK (last_value >= 0)
);

CREATE TABLE sales_orders (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  order_number varchar(32) NOT NULL,
  customer_id uuid NOT NULL REFERENCES customers (id),
  warehouse_id uuid NOT NULL REFERENCES warehouses (id),
  status varchar(32) NOT NULL,
  requested_delivery_date date,
  currency_code varchar(3) NOT NULL,
  subtotal_amount numeric(19, 4) NOT NULL,
  discount_amount numeric(19, 4) NOT NULL,
  total_amount numeric(19, 4) NOT NULL,
  version integer NOT NULL,
  submitted_at timestamptz,
  approved_at timestamptz,
  cancelled_at timestamptz,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT sales_orders_company_number_unique UNIQUE (company_id, order_number),
  CONSTRAINT sales_orders_subtotal_non_negative CHECK (subtotal_amount >= 0),
  CONSTRAINT sales_orders_discount_non_negative CHECK (discount_amount >= 0),
  CONSTRAINT sales_orders_total_non_negative CHECK (total_amount >= 0)
);

CREATE INDEX sales_orders_company_idx ON sales_orders (company_id);
CREATE INDEX sales_orders_customer_idx ON sales_orders (customer_id);
CREATE INDEX sales_orders_warehouse_idx ON sales_orders (warehouse_id);

CREATE TABLE sales_order_lines (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  order_id uuid NOT NULL REFERENCES sales_orders (id),
  line_index integer NOT NULL,
  product_id uuid NOT NULL REFERENCES products (id),
  product_unit_id uuid NOT NULL REFERENCES product_units (id),
  unit_code varchar(40) NOT NULL,
  quantity numeric(19, 4) NOT NULL,
  conversion_factor numeric(19, 4) NOT NULL,
  base_quantity numeric(19, 4) NOT NULL,
  reserved_base_quantity numeric(19, 4) NOT NULL,
  backordered_base_quantity numeric(19, 4) NOT NULL,
  unit_price numeric(19, 4) NOT NULL,
  discount_amount numeric(19, 4) NOT NULL,
  line_total numeric(19, 4) NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT sales_order_lines_quantity_positive CHECK (quantity > 0),
  CONSTRAINT sales_order_lines_factor_positive CHECK (conversion_factor > 0),
  CONSTRAINT sales_order_lines_base_positive CHECK (base_quantity > 0),
  CONSTRAINT sales_order_lines_reserved_non_negative CHECK (reserved_base_quantity >= 0),
  CONSTRAINT sales_order_lines_backordered_non_negative CHECK (
    backordered_base_quantity >= 0
  ),
  CONSTRAINT sales_order_lines_reservation_balance CHECK (
    (
      reserved_base_quantity = 0
      AND backordered_base_quantity = 0
    )
    OR reserved_base_quantity + backordered_base_quantity = base_quantity
  ),
  CONSTRAINT sales_order_lines_price_non_negative CHECK (unit_price >= 0),
  CONSTRAINT sales_order_lines_discount_non_negative CHECK (discount_amount >= 0),
  CONSTRAINT sales_order_lines_total_non_negative CHECK (line_total >= 0)
);

CREATE INDEX sales_order_lines_company_idx ON sales_order_lines (company_id);
CREATE INDEX sales_order_lines_order_idx ON sales_order_lines (order_id);

CREATE TABLE stock_balances (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  warehouse_id uuid NOT NULL REFERENCES warehouses (id),
  product_id uuid NOT NULL REFERENCES products (id),
  physical_qty numeric(19, 4) NOT NULL,
  reserved_qty numeric(19, 4) NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT stock_balances_location_unique UNIQUE (company_id, warehouse_id, product_id),
  CONSTRAINT stock_balances_physical_non_negative CHECK (physical_qty >= 0),
  CONSTRAINT stock_balances_reserved_non_negative CHECK (reserved_qty >= 0),
  CONSTRAINT stock_balances_reserved_within_physical CHECK (reserved_qty <= physical_qty)
);

CREATE INDEX stock_balances_company_idx ON stock_balances (company_id);

CREATE TABLE stock_movements (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  warehouse_id uuid NOT NULL REFERENCES warehouses (id),
  product_id uuid NOT NULL REFERENCES products (id),
  movement_type varchar(32) NOT NULL,
  quantity numeric(19, 4) NOT NULL,
  reason varchar(240),
  order_id uuid,
  order_line_id uuid,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT stock_movements_quantity_not_zero CHECK (quantity <> 0)
);

CREATE INDEX stock_movements_company_idx ON stock_movements (company_id);
CREATE INDEX stock_movements_warehouse_idx ON stock_movements (warehouse_id, created_at);
