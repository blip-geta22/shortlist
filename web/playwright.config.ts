import { defineConfig } from "@playwright/test";

// Smoke test runs against the Vite dev server with the API mocked at the
// network layer, so it needs no database. The real API is covered by the
// Java integration tests.
export default defineConfig({
  testDir: "./e2e",
  timeout: 30_000,
  use: { baseURL: "http://localhost:5173" },
  webServer: {
    command: "npm run dev",
    url: "http://localhost:5173",
    reuseExistingServer: true,
    timeout: 60_000,
  },
});
