FROM node:22-alpine AS frontend-build
WORKDIR /app
COPY frontend/package*.json ./
RUN npm install
COPY frontend ./
RUN npm run build
FROM node:22-alpine AS frontend-run
WORKDIR /app
ENV NODE_ENV=production
COPY --from=frontend-build /app/.next/standalone ./
COPY --from=frontend-build /app/.next/static ./.next/static
EXPOSE 3000
CMD ["node","server.js"]
