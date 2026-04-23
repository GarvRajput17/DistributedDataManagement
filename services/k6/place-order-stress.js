import http from "k6/http";
import { check, sleep } from "k6";
import { buildPlaceOrderPayload } from "./lib/payload.js";

const baseUrl = __ENV.BASE_URL || "http://localhost:8081";

/**
 * Ramping VUs: warm up, push load, then cool down.
 * Tune stages for your machine; order flow is heavy (multiple HTTP hops per order).
 */
export const options = {
  stages: [
    { duration: "1m", target: 10 },
    { duration: "2m", target: 30 },
    { duration: "1m", target: 50 },
    { duration: "2m", target: 0 },
  ],
  thresholds: {
    http_req_failed: ["rate<0.15"],
    http_req_duration: ["p(95)<15000"],
  },
};

export default function () {
  const url = `${baseUrl}/orders`;
  const payload = buildPlaceOrderPayload(__ENV);
  const params = {
    headers: { "Content-Type": "application/json" },
    tags: { name: "PlaceOrderStress" },
  };

  const res = http.post(url, payload, params);

  check(res, {
    "2xx or 4xx/5xx (no transport error)": (r) => r.status > 0,
    "201 on success path": (r) => r.status === 201 || r.status >= 400,
  });

  sleep(0.2);
}
