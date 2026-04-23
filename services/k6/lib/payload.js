/**
 * Build PlaceOrder JSON body (matches order-service PlaceOrderRequest).
 * unitPrice is sent as a JSON number; Spring maps to BigDecimal.
 */
export function buildPlaceOrderPayload(env) {
  const email = env.CUSTOMER_EMAIL || "aarav@shop.com";
  const p1 = parseInt(env.PRODUCT_ID_A || "1", 10);
  const p2 = parseInt(env.PRODUCT_ID_B || "2", 10);

  return JSON.stringify({
    customerEmail: email,
    items: [
      {
        productId: p1,
        productName: "LoadTest Item A",
        quantity: 1,
        unitPrice: 12.99,
      },
      {
        productId: p2,
        productName: "LoadTest Item B",
        quantity: 1,
        unitPrice: 59.99,
      },
    ],
  });
}
