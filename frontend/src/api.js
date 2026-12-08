export const CARROS = import.meta.env.VITE_API_CARROS_URL || 'http://localhost:8080/carro';

export const USUARIOS = import.meta.env.VITE_API_USUARIOS_URL || 'http://localhost:8081';

export async function api(url, { token, body, ...options } = {}) {
  const headers = new Headers(options.headers);

  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  if (body && !(body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
    body = JSON.stringify(body);
  }

  const r = await fetch(url, { ...options, headers, body });

  if (!r.ok) {
    const data = await r.json().catch(() => ({}));

    throw new Error([
      data.erro || (
        r.status === 401
          ? 'Sessão inválida ou expirada. Entre novamente.'
          : r.status === 403
            ? 'Acesso negado.'
            : `Erro HTTP ${r.status}`
      ),
      ...Object.values(data.campos || {})
    ].join(' '));
  }

  if (r.status === 204) {
    return null;
  }

  return r.json();
}