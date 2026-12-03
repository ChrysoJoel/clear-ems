// All REST requests pass through this module. No localhost URL in production.
export function createApi(username, password) {
    // UTF-8 support for Basic credentials. The header lives only in memory.
    const bytes = new TextEncoder().encode(`${username}:${password}`);
    const authorization = `Basic ${btoa(String.fromCharCode(...bytes))}`;
    async function request(path, method = 'GET', body) {
        const response = await fetch(`/api${path}`, {
            method, credentials: 'omit', headers: {
                Authorization: authorization, ...(body ? { 'Content-Type': 'application/json' } : {})
            }, ...(body ? { body: JSON.stringify(body) } : {})
        });
        if (!response.ok) {
            const problem = await response.json().catch(() => ({}));
            const fields = Object.entries(problem.errors || {}).map(([key, value]) => `${key}: ${value}`).join('; ');
            throw new Error(fields || problem.detail || `Request failed (${response.status})`);
        }
        return response.status === 204 ? null : response.json();
    }
    return { get: path => request(path), post: (path, data) => request(path, 'POST', data),
        put: (path, data) => request(path, 'PUT', data), patch: (path, data) => request(path, 'PATCH', data),
        remove: path => request(path, 'DELETE') };
}
