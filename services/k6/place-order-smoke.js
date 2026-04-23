import http from "k6/http";
import { check, sleep } from "k6";
import { buildPlaceOrderPayload } from "./lib/payload.js";

const baseUrl = __ENV.BASE_URL || "http://localhost:8081";

export const options = {
  vus: 2,
  duration: "30s",
  thresholds: {
    http_req_failed: ["rate<0.05"],
    http_req_duration: ["p(95)<5000"],
  },
};

export default function () {
  const url = `${baseUrl}/orders`;
  const payload = buildPlaceOrderPayload(__ENV);
  const params = {
    headers: { "Content-Type": "application/json" },
    tags: { name: "PlaceOrder" },
  };

  const res = http.post(url, payload, params);

  check(res, {
    "status is 201": (r) => r.status === 201,
    "has orderId": (r) => {
      if (r.status !== 201) return false;
      try {
        const body = JSON.parse(r.body);
        return body.orderId != null;
      } catch {
        return false;
      }
    },
  });

  sleep(0.5);
}
