# FantasyLab — Frontend

Angular 20 + PrimeNG 20 single-page app. See the [main README](../README.md) for the full picture.

```bash
npm ci
npm start                 # http://localhost:4200, proxies /api to http://localhost:8080 (proxy.conf.json)
npm run build             # production bundle in dist/fantasylab-frontend/browser
npm test -- --watch=false --browsers=ChromeHeadless
```

- `src/app/core`: API gateway, auth (signals), JWT interceptor, guards, runtime i18n (pt-BR/en), fetch-based SSE client, theme.
- `src/app/shared`: generated SVG crest and avatar, pitch, badges, chart helpers.
- `src/app/layout`: sidebar and topbar shell.
- `src/app/features`: auth, dashboard, market, lineup, simulation (live), championship, ranking, history, rules, administration.
- `nginx.conf` + `Dockerfile`: production image (SPA + reverse proxy for `/api` and unbuffered SSE).
