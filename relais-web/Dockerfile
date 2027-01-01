# Image du tableau de bord : construction Angular, puis fichiers statiques servis par nginx.
FROM node:24-alpine AS construction
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:1.29-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=construction /app/dist/relais-web/browser /usr/share/nginx/html
EXPOSE 80
