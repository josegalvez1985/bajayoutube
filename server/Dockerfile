FROM node:24-slim

RUN apt-get update \
  && apt-get install -y --no-install-recommends ffmpeg ca-certificates curl \
  && curl -fL -o /usr/local/bin/yt-dlp https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp_linux \
  && chmod +x /usr/local/bin/yt-dlp \
  && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY server.js .
# Render cachea la capa del RUN de arriba: sin esto yt-dlp queda viejo y YouTube lo rompe seguido.
CMD ["sh", "-c", "yt-dlp -U || true; exec node server.js"]
