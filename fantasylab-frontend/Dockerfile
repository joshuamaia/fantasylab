# syntax=docker/dockerfile:1

# ---------- Build stage: production Angular bundle ----------
FROM node:24-alpine AS build
WORKDIR /app

# Optional extra root CAs (certs/*.crt) for networks where HTTPS is intercepted by an antivirus or proxy.
# They are trusted only in this build stage; the runtime image does not receive them.
COPY certs/ /tmp/extra-certs/
RUN cat /tmp/extra-certs/*.crt > /tmp/extra-ca.pem 2>/dev/null || true
ENV NODE_EXTRA_CA_CERTS=/tmp/extra-ca.pem

COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .
RUN npx ng build --configuration production

# ---------- Runtime stage: Nginx serves the SPA and proxies the API ----------
FROM nginx:1.29-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/fantasylab-frontend/browser /usr/share/nginx/html

EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --start-period=10s --retries=6 \
  CMD wget -qO- http://127.0.0.1/healthz || exit 1
