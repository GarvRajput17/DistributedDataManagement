import http from "k6/http";
import { check } from "k6";
import { buildPlaceOrderPayload } from "./lib/payload.js";

const baseUrl = __ENV.BASE_URL || "http://localhost:8081";

/**
 * Fixed RPS — useful for "can we sustain N orders/sec?"
 * Adjust `rate` and `preAllocatedVUs` if you see executor warnings.
 */
export const options = {
  scenarios: {
    steady_orders: {
      executor: "constant-arrival-rate",
      rate: 5,
      timeUnit: "1s",
      duration: "2m",
      preAllocatedVUs: 50,
      maxVUs: 100,
    },
  },
  thresholds: {
    http_req_failed: ["rate<0.20"],
    http_req_duration: ["p(95)<20000"],
  },
};

export default function () {
  const url = `${baseUrl}/orders`;
  const payload = buildPlaceOrderPayload(__ENV);
  const params = {
    headers: { "Content-Type": "application/json" },
    tags: { name: "PlaceOrderArrivalRate" },
  };

  const res = http.post(url, payload, params);

  check(res, {
    "status is 201": (r) => r.status === 201,
  });
}
