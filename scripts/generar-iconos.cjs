// Genera los íconos de Android (launcher, adaptativo, redondo, monocromo), los splash y los maestros de assets/
// a partir de la flecha de descarga del favicon: fondo cobalto, flecha blanca y línea base en sun.
// Uso: npm i --no-save sharp && node scripts/generar-iconos.cjs
const sharp = require("sharp");
const fs = require("fs");
const path = require("path");

const ROOT = path.resolve(__dirname, "..");
const RES = `${ROOT}/android/app/src/main/res`;

const COBALT = "#3046FF";
const COBALT_DEEP = "#1F33D6";
const SUN = "#FFC53D";
const FOG = "#E7EAF1";

// Flecha del favicon (viewBox 32) centrada en el origen: ocupa 17 x 21 unidades con el trazo.
const ARROW = "M0 -9v13m-6 -6 6 6 6 -6";
const BASE = "M-7 9h14";
const glyph = (scale, cx, cy, base = SUN, arrow = "#fff") =>
  `<g transform="translate(${cx} ${cy}) scale(${scale})" fill="none" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">` +
  `<path d="${ARROW}" stroke="${arrow}"/><path d="${BASE}" stroke="${base}"/></g>`;

const GRAD = `<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${COBALT}"/><stop offset="1" stop-color="${COBALT_DEEP}"/></linearGradient></defs>`;
const svg = (body, w = 1024, h = 1024, vb = "0 0 1024 1024") =>
  `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="${vb}">${body}</svg>`;

// Ícono completo: la flecha ocupa ~58% del lado (escala 28 sobre 1024).
const ICON_SCALE = 28;
const ICON = GRAD + `<rect width="1024" height="1024" fill="url(#g)"/>` + glyph(ICON_SCALE, 512, 512);
// Adaptativo: lienzo de 108 dp y visibles los 72 centrales, así que la flecha va a 2/3 para verse igual.
// Radio del dibujo: 13,5 u x 18,7 = 252 px de 1024 (= 26,6 dp), dentro del círculo seguro de 33 dp.
const FG_SCALE = ICON_SCALE * (72 / 108);
const FG = glyph(FG_SCALE, 512, 512);
const BG = `<rect width="1024" height="1024" fill="${COBALT}"/>`;

const clip = (body, mask) => {
  if (mask === "rounded")
    return `<clipPath id="c"><rect x="32" y="32" width="960" height="960" rx="216"/></clipPath><g clip-path="url(#c)">${body}</g>`;
  if (mask === "circle")
    return `<clipPath id="c"><circle cx="512" cy="512" r="480"/></clipPath><g clip-path="url(#c)">${body}</g>`;
  return body;
};
const render = (body, size, mask) =>
  sharp(Buffer.from(svg(clip(body, mask), size, size))).png({ compressionLevel: 9 }).toBuffer();

// Splash: fondo fog con el ícono redondeado centrado al 25% del lado menor.
const splash = (w, h) => {
  const s = Math.round(Math.min(w, h) * 0.25);
  const k = s / 1024;
  const body =
    `<rect width="${w}" height="${h}" fill="${FOG}"/>` +
    `<g transform="translate(${(w - s) / 2} ${(h - s) / 2}) scale(${k})">${clip(ICON, "rounded")}</g>`;
  return sharp(Buffer.from(svg(body, w, h, `0 0 ${w} ${h}`))).png({ compressionLevel: 9 }).toBuffer();
};

// Monocromo (íconos temáticos de Android 13+): solo la silueta, el sistema la tiñe.
const s = (FG_SCALE * 108) / 1024;
const MONO = `<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group android:translateX="54" android:translateY="54" android:scaleX="${s.toFixed(4)}" android:scaleY="${s.toFixed(4)}">
        <path android:pathData="M0,-9v13M-6,-2l6,6l6,-6M-7,9h14" android:strokeColor="#FFFFFFFF" android:strokeWidth="3"
            android:strokeLineCap="round" android:strokeLineJoin="round" />
    </group>
</vector>
`;

const ADAPTIVE = `<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background"/>
    <foreground android:drawable="@mipmap/ic_launcher_foreground"/>
    <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>
</adaptive-icon>
`;

const pngSize = (f) => {
  const b = fs.readFileSync(f);
  return [b.readUInt32BE(16), b.readUInt32BE(20)];
};

const DENS = { mdpi: 1, hdpi: 1.5, xhdpi: 2, xxhdpi: 3, xxxhdpi: 4 };

(async () => {
  fs.writeFileSync(`${ROOT}/assets/icon.svg`, svg(ICON) + "\n");
  fs.writeFileSync(`${ROOT}/assets/icon-foreground.svg`, svg(FG) + "\n");
  fs.writeFileSync(`${ROOT}/assets/icon-background.svg`, svg(BG) + "\n");
  fs.writeFileSync(`${ROOT}/assets/icon-512.png`, await render(ICON, 512));

  for (const [d, k] of Object.entries(DENS)) {
    const dir = `${RES}/mipmap-${d}`;
    fs.writeFileSync(`${dir}/ic_launcher.png`, await render(ICON, 48 * k, "rounded"));
    fs.writeFileSync(`${dir}/ic_launcher_round.png`, await render(ICON, 48 * k, "circle"));
    fs.writeFileSync(`${dir}/ic_launcher_foreground.png`, await render(FG, 108 * k));
  }
  fs.writeFileSync(`${RES}/mipmap-anydpi-v26/ic_launcher.xml`, ADAPTIVE);
  fs.writeFileSync(`${RES}/mipmap-anydpi-v26/ic_launcher_round.xml`, ADAPTIVE);
  fs.writeFileSync(`${RES}/drawable/ic_launcher_monochrome.xml`, MONO);

  // Splash: respeta las dimensiones de cada splash.png existente.
  for (const dir of fs.readdirSync(RES).filter((n) => /^drawable/.test(n))) {
    const f = `${RES}/${dir}/splash.png`;
    if (!fs.existsSync(f)) continue;
    const [w, h] = pngSize(f);
    fs.writeFileSync(f, await splash(w, h));
  }
  console.log("ok");
})();
