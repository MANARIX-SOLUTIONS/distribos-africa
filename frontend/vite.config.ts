import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": "https://distribos-africa-be.onrender.com",
      "/actuator": "https://distribos-africa-be.onrender.com",
      "/v3": "https://distribos-africa-be.onrender.com",
      "/swagger-ui": "https://distribos-africa-be.onrender.com",
    },
    host: true,
    allowedHosts: [
      "localhost",
      "127.0.0.1",
      "https://distribos-africa-be.onrender.com",
    ],
    cors: true,
    headers: {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, PUT, DELETE, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization",
    },
  },
});
