export const BACKEND_ORIGIN =
  (import.meta.env.VITE_BACKEND_ORIGIN as string | undefined)?.replace(/\/+$/, '') ||
  'http://localhost/MindBridge_backend';

/**
 * Resolves relative media/upload paths returned by PHP (e.g. "uploads/photos/...")
 * into full browser-accessible URLs while preserving absolute/data URLs.
 */
export function resolveMediaUrl(path?: string | null): string | undefined {
  if (!path) return undefined;
  const trimmed = path.trim();
  if (!trimmed) return undefined;
  if (/^(https?:|data:|blob:)/i.test(trimmed)) {
    return trimmed;
  }
  return `${BACKEND_ORIGIN}/${trimmed.replace(/^\/+/, '')}`;
}
