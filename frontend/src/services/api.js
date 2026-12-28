let csrf;
async function request(path, method = "GET", data) {
  const headers = {};
  if (method !== "GET") {
    csrf ??= (await request("/auth/csrf")).token;
    headers["X-CSRF-TOKEN"] = csrf;
    headers["Content-Type"] = "application/json";
  }
  const res = await fetch("/api" + path, {
    method,
    headers,
    body: JSON.stringify(data),
    credentials: "same-origin",
  });
  if (["/auth/login", "/logout"].includes(path) || [401, 403].includes(res.status)) csrf = null;
  if (res.status === 401 && !path.startsWith("/auth/")) window.dispatchEvent(new Event("expired"));
  const body = await res.json().catch(() => null);
  if (!res.ok)
    throw Error(
      Object.values(body?.errors || {}).join(" · ") ||
        body?.detail ||
        {
          401: "Check your login and password or activate your account.",
          403: "Access denied. Refresh and try again.",
          429: "Too many attempts. Try again in one minute.",
        }[res.status] ||
        "Request failed. Try again.",
    );
  return body;
}
export const api = {
  get: (path) => request(path),
  post: (path, data) => request(path, "POST", data),
  put: (path, data) => request(path, "PUT", data),
  patch: (path, data) => request(path, "PATCH", data),
  remove: (path) => request(path, "DELETE"),
};
export async function load(user) {
  const own = user.role === "EMPLOYEE",
    admin = user.role === "ADMIN";
  const get = api.get;
  const [policy, notices, people, depts, leaves, punches, events, accounts] = await Promise.all([
    get("/self/policy"),
    get("/self/notices"),
    own ? get("/self/profile").then((x) => [x]) : directory(),
    own ? [] : get("/departments"),
    get(own ? "/self/leaves" : "/leaves"),
    get(own ? "/self/attendance" : "/attendance"),
    admin ? get("/admin/events") : [],
    admin ? get("/admin/accounts") : [],
  ]);
  const normalize = (x) => Object.fromEntries(Object.entries(x).map(([k, v]) => [k.toLowerCase(), v]));
  return {
    policy: normalize(policy),
    notices: notices.map(normalize),
    people,
    depts,
    leaves,
    punches: punches.map(normalize),
    events: events.map(normalize),
    accounts: accounts.map(normalize),
  };
}
async function directory() {
  const items = [];
  for (let page = 0; ; page++) {
    const result = await api.get("/employees?size=100&page=" + page);
    items.push(...result.content);
    if (page + 1 >= result.totalPages) return items;
  }
}
