/**
 * Cabeçalhos para POST na API. O Spring Security manda o token CSRF no cookie XSRF-TOKEN
 * e espera de volta no cabeçalho X-XSRF-TOKEN (o cookie de sessão é HttpOnly e vai sozinho).
 */
export function apiHeaders(extra: Record<string, string> = {}): Record<string, string> {
  const token = readCookie("XSRF-TOKEN");
  return { ...extra, ...(token ? { "X-XSRF-TOKEN": token } : {}) };
}

function readCookie(name: string): string | null {
  for (const part of document.cookie.split(";")) {
    const [key, ...value] = part.trim().split("=");
    if (key === name) return decodeURIComponent(value.join("="));
  }
  return null;
}
