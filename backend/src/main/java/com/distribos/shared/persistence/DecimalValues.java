package com.distribos.shared.persistence;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class DecimalValues {

  private DecimalValues() {
  }

  public static BigDecimal money(BigDecimal value) {
    return value.setScale(2, RoundingMode.HALF_UP);
  }

  public static BigDecimal quantity(BigDecimal value) {
    return value.setScale(3, RoundingMode.HALF_UP);
  }

  public static BigDecimal stock(BigDecimal value) {
    return value.setScale(4, RoundingMode.HALF_UP);
  }

  public static BigDecimal baseQuantity(BigDecimal quantity, BigDecimal factor) {
    return quantity.multiply(factor).setScale(4, RoundingMode.HALF_UP);
  }

  public static String moneyText(BigDecimal value) {
    return money(value).toPlainString();
  }

  public static String quantityText(BigDecimal value) {
    return quantity(value).toPlainString();
  }
}
