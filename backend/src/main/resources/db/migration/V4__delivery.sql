-- Sprint 3: deliveries and order fulfillment quantities.

ALTER TABLE sales_order_lines
  ADD COLUMN delivered_base_quantity numeric(19, 4) NOT NULL DEFAULT 0;

ALTER TABLE sales_order_lines
  DROP CONSTRAINT sales_order_lines_reservation_balance;

ALTER TABLE sales_order_lines
  ADD CONSTRAINT sales_order_lines_delivered_non_negative CHECK (
    delivered_base_quantity >= 0
  );

ALTER TABLE sales_order_lines
  ADD CONSTRAINT sales_order_lines_delivered_within_base CHECK (
    delivered_base_quantity <= base_quantity
  );

ALTER TABLE sales_order_lines
  ADD CONSTRAINT sales_order_lines_fulfillment_balance CHECK (
    (
      reserved_base_quantity = 0
      AND backordered_base_quantity = 0
      AND delivered_base_quantity = 0
    )
    OR reserved_base_quantity
      + backordered_base_quantity
      + delivered_base_quantity = base_quantity
  );

ALTER TABLE stock_movements
  ADD COLUMN delivery_id uuid;

CREATE TABLE delivery_numbers (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  year integer NOT NULL,
  last_value integer NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT delivery_numbers_company_year_unique UNIQUE (company_id, year),
  CONSTRAINT delivery_numbers_last_value_non_negative CHECK (last_value >= 0)
);

CREATE TABLE deliveries (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  delivery_number varchar(32) NOT NULL,
  order_id uuid NOT NULL REFERENCES sales_orders (id),
  warehouse_id uuid NOT NULL REFERENCES warehouses (id),
  status varchar(32) NOT NULL,
  assigned_driver_user_id uuid REFERENCES users (id),
  delivered_at timestamptz,
  received_by_name varchar(160),
  pod_object_key varchar(512),
  validated_at timestamptz,
  cancelled_at timestamptz,
  version integer NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT deliveries_company_number_unique UNIQUE (company_id, delivery_number)
);

CREATE INDEX deliveries_company_idx ON deliveries (company_id);
CREATE INDEX deliveries_order_idx ON deliveries (order_id);
CREATE INDEX deliveries_warehouse_idx ON deliveries (warehouse_id);
CREATE INDEX deliveries_driver_idx ON deliveries (assigned_driver_user_id);

CREATE TABLE delivery_lines (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  delivery_id uuid NOT NULL REFERENCES deliveries (id),
  order_line_id uuid NOT NULL REFERENCES sales_order_lines (id),
  line_index integer NOT NULL,
  product_id uuid NOT NULL REFERENCES products (id),
  product_unit_id uuid NOT NULL REFERENCES product_units (id),
  unit_code varchar(40) NOT NULL,
  planned_quantity numeric(19, 4) NOT NULL,
  delivered_quantity numeric(19, 4),
  conversion_factor numeric(19, 4) NOT NULL,
  planned_base_quantity numeric(19, 4) NOT NULL,
  delivered_base_quantity numeric(19, 4),
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT delivery_lines_planned_positive CHECK (planned_quantity > 0),
  CONSTRAINT delivery_lines_factor_positive CHECK (conversion_factor > 0),
  CONSTRAINT delivery_lines_planned_base_positive CHECK (planned_base_quantity > 0),
  CONSTRAINT delivery_lines_delivered_non_negative CHECK (
    delivered_quantity IS NULL OR delivered_quantity >= 0
  ),
  CONSTRAINT delivery_lines_delivered_base_non_negative CHECK (
    delivered_base_quantity IS NULL OR delivered_base_quantity >= 0
  ),
  CONSTRAINT delivery_lines_order_line_unique UNIQUE (delivery_id, order_line_id)
);

CREATE INDEX delivery_lines_company_idx ON delivery_lines (company_id);
CREATE INDEX delivery_lines_delivery_idx ON delivery_lines (delivery_id);
