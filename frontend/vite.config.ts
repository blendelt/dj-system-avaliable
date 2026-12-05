import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Em desenvolvimento, /api e as rotas de login OAuth2 vão para o backend Java (porta 8090).
// changeOrigin: false mantém o Host localhost:5173, então o retorno do login volta para cá.
const backend = { target: "http://localhost:8090", changeOrigin: false };
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: { "/api": backend, "/oauth2": backend, "/login/oauth2": backend },
  },
});
