# Clear EMS 2.0 implementation status

**GO for local evaluation. NO-GO for live employee data pending staging and security checks.**

- [x] Preserve original Downloads checkout and its uncommitted changes in place. Upgrade a separate working copy.
- [x] Replace Basic auth with database accounts, session checks, CSRF, rate controls, recovery and activation. Isolate the read-only browser preview.
- [x] Implement responsive role workspaces, search, themes, employee profiles, departments, reporting lines, accounts and deactivation.
- [x] Implement leave decisions, allowance checks, attendance, notifications, audit, policy, chart navigation and client-side exports.
- [x] Verify JDK 21 build, 10 backend tests, 4 UI model tests, browser workflows, H2 restart, migration SQL on MySQL, Docker build and demo health.
- [ ] Validate real SMTP and reset timing, mail retry, privileged account recovery and account reactivation policy. Add MFA before privileged production use.
- [ ] Test Flyway and Hibernate together on a restored MySQL 8.4 staging copy. Stress-test simultaneous requests, policy changes and manager edits. No production database was accessed.
- [ ] Add aggregate queries and server filters for large reports. The UI loads directory pages and all historical leave and punch rows. Notifications and audit display the latest 200. Other users' updates require refresh.
- [ ] Add organization-specific work calendars, overnight shifts, split-year leave, manual allowance adjustments and policy history if required. Review HR salary access. Bootstrap roles are fixed.
- [ ] Review proxy-aware rate limits, security headers, accessibility, audit retention and backups. Exercise Render staging and rollback before release. No live deployment was performed.
