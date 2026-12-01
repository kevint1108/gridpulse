/// <reference types="vite/client" />

/**
 * Type declarations for Vite environment variables.
 * Every VITE_* variable the app reads must be declared here.
 */

interface ViteTypeOptions {
  // Makes import.meta.env reject unknown keys, so a typo is a compile error.
  strictImportMetaEnv: unknown;
}

interface ImportMetaEnv {
  readonly VITE_ARCGIS_API_KEY: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}