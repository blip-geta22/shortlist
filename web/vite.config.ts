import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// The API runs on 8080 in Docker Compose; the dev server proxies /api so
// the browser only ever talks to one origin.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: { "/api": "http://localhost:8080", "/health": "http://localhost:8080" },
  },
  preview: {
    port: 4173,
    proxy: { "/api": "http://localhost:8080", "/health": "http://localhost:8080" },
  },
});
