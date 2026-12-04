package com.distribos.shared.security;

import java.util.EnumSet;
import java.util.Set;

public final class RolePermissions {

  private RolePermissions() {
  }

  public static Set<Permission> of(Role role) {
    EnumSet<Permission> permissions = EnumSet.of(
        Permission.COMPANY_READ,
        Permission.WAREHOUSES_READ,
        Permission.CUSTOMERS_READ,
        Permission.CATALOG_READ,
        Permission.ORDERS_READ);
    switch (role) {
      case ADMIN -> permissions.addAll(EnumSet.of(
          Permission.COMPANY_WRITE,
          Permission.USERS_READ,
          Permission.USERS_WRITE,
          Permission.WAREHOUSES_WRITE,
          Permission.CUSTOMERS_WRITE,
          Permission.CATALOG_WRITE,
          Permission.ORDERS_WRITE,
          Permission.STOCK_READ,
          Permission.STOCK_WRITE,
          Permission.STOCK_RESERVE,
          Permission.DELIVERIES_READ,
          Permission.DELIVERIES_WRITE,
          Permission.DELIVERIES_VALIDATE));
      case DIRECTION -> permissions.addAll(EnumSet.of(
          Permission.CUSTOMERS_WRITE,
          Permission.CATALOG_WRITE,
          Permission.ORDERS_WRITE,
          Permission.STOCK_READ,
          Permission.DELIVERIES_READ));
      case SALES -> permissions.addAll(EnumSet.of(
          Permission.CUSTOMERS_WRITE,
          Permission.ORDERS_WRITE,
          Permission.DELIVERIES_READ));
      case FINANCE -> permissions.addAll(EnumSet.of(
          Permission.CUSTOMERS_WRITE,
          Permission.STOCK_READ,
          Permission.DELIVERIES_READ));
      case WAREHOUSE -> permissions.addAll(EnumSet.of(
          Permission.STOCK_READ,
          Permission.STOCK_WRITE,
          Permission.STOCK_RESERVE,
          Permission.DELIVERIES_READ,
          Permission.DELIVERIES_WRITE,
          Permission.DELIVERIES_VALIDATE));
      case DRIVER -> permissions.addAll(EnumSet.of(
          Permission.DELIVERIES_READ,
          Permission.DELIVERIES_VALIDATE));
    }
    return Set.copyOf(permissions);
  }

  public static boolean allows(Role role, Permission permission) {
    return of(role).contains(permission);
  }
}
