# ---- Build stage ----
FROM node:20-alpine AS build
WORKDIR /app

COPY package*.json ./
# Falls back to `npm install` rather than `npm ci`: this project was
# generated without ever running an actual `npm install` locally, so
# there's no package-lock.json committed yet. Once one exists, switch
# this to `npm ci` for fully reproducible, lockfile-pinned builds.
RUN npm install

COPY . .

# Vite bakes VITE_* variables in at BUILD time, not runtime — unlike a
# typical backend env var, this can't be changed after the image is
# built without rebuilding. Passed through as a build arg so
# docker-compose can still control it per-environment.
ARG VITE_API_BASE_URL=http://localhost:8080/api
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL

RUN npm run build

# ---- Runtime stage ----
FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
