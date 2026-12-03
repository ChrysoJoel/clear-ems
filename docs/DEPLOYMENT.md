# Deployment for recruiters

First verify the app locally and pass CI. Public hosting is not included or already provisioned. Providers may charge for resources; check their current plans.

## One public URL (recommended)

1. Create a new GitHub repository named `clear-ems`. Push the root folder; exclude `.env`, database files and credentials. Check GitHub Actions.
2. Use a container hosting provider supporting long-running Java apps (e.g., Railway or Render). Import the repository and select Dockerfile at the repository root.
3. Set `APP_DEMO_ONLY=true` and `APP_SEED_DATA=true`. This is essential: only the fictional read-only demo account will exist. Do not connect a database containing real data.
4. The app listens on `${PORT:8080}`. Set the health check path to `/actuator/health` and allow the provider to assign the port.
5. For a disposable demo, H2 can run with ephemeral disk; it resets on redeployment and seeds fictional records again. For persistence, mount writable storage at `/app/data` (container UID 10001), or use a private managed MySQL database with `DB_URL`, `DB_USER`, `DB_PASSWORD`. If your hosting service does not allow writing to `/app/data`, use `DB_URL=jdbc:h2:mem:clear-ems;MODE=MySQL;DB_CLOSE_DELAY=-1` for a disposable demo.
6. Generate a public HTTPS domain. Visit it and use Explore recruiter demo. Test that the employee list works, and that POST/DELETE with demo credentials return 403. Confirm admin login is denied.
7. Add the verified public URL and repository to your resume.

## Optional Vercel frontend

This is unnecessary with the combined Docker image, but supported as a separate arrangement. Deploy the backend first as above. Vercel: import the same repository, set Root Directory to `frontend`, Framework to Vite, Build Command to `npm run build`, Output Directory to `dist`. Before deployment create `frontend/vercel.json`:

```json
{"rewrites":[{"source":"/api/:path*","destination":"https://YOUR-ACTUAL-BACKEND-DOMAIN/api/:path*"}]}
```

Replace the placeholder with the HTTPS backend URL. This routes relative `/api` requests through the Vercel domain without changing the JavaScript client. Navigation uses React state, not URL paths, so no SPA fallback is required. Verify Authorization headers are forwarded and demo login works; if the proxy does not forward them, use the combined deployment instead. Do not place database secrets in frontend environment variables. Vercel by itself does not host this long-running backend and database stack.
