# 프론트 운영 이미지. Vue를 빌드해서 Caddy(웹 서버)에 담는다.
# Caddy 가 화면 파일을 주고, /api 요청은 백엔드로 넘기고, HTTPS 인증서도 알아서 받는다.

# 1단계: Vue 빌드
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# 카카오 JS 키는 빌드할 때 화면 코드에 들어간다 (.env.local 은 이미지에 넣지 않는다)
ARG VITE_KAKAO_JS_KEY
ENV VITE_KAKAO_JS_KEY=$VITE_KAKAO_JS_KEY
RUN npm run build

# 2단계: Caddy 로 서비스
FROM caddy:2-alpine
COPY Caddyfile /etc/caddy/Caddyfile
COPY --from=build /app/dist /srv