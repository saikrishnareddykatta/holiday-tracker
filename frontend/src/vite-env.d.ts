/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Optional absolute backend origin for deployed builds, e.g. https://api.example.com. Empty in dev (proxy). */
  readonly VITE_API_URL?: string;
}
