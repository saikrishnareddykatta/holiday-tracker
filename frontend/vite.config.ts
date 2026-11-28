import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// In dev, /api is proxied to the Spring Boot backend so the browser sees one origin.
// Override the target with API_PROXY_TARGET, e.g. API_PROXY_TARGET=http://localhost:8081 npm run dev
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": process.env.API_PROXY_TARGET ?? "http://localhost:8080",
    },
  },
});
