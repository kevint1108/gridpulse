/**
 * Typed, validated access to build-time environment variables.
 *
 * - Read once, in one place: the rest of the app imports `env`, never `import.meta.env`.
 * - Fail fast: a missing value throws at startup with a fix-it message,
 *   instead of surfacing later as a blank map or a vague 401.
 *
 * Note: VITE_* values are embedded in the public JS bundle. They are
 * configuration, not secrets. Protect the ArcGIS key with referrer and
 * privilege restrictions, not by hiding it.
 */

/** Only keys starting with VITE_ are exposed to client code by Vite. */
type ClienEnvKey = Extract<keyof ImportMetaEnv, `VITE_${string}`>;

function requireEnv(name: ClienEnvKey): string {
    const value = import.meta.env[name];

    if (typeof value !== 'string' || value.trim() === '') {
        throw new Error(
            `Missing environment variable ${name}.` +
            'Copy frontend/ .env.example to frontend/.env.local, set a value, ' + 'then restart the dev server.'
        );
    }

    return value.trim();
}

export const env = Object.freeze({
    arcgisApiKey: requireEnv('VITE_ARCGIS_API_KEY'),
})