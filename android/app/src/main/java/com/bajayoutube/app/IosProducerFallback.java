package com.bajayoutube.app;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * TEMPORAL: reintento con el cliente innertube IOS_PRODUCER para los videos "hechos para ninos",
 * que NewPipeExtractor 0.27.1 rechaza con ContentNotAvailableException "UNPLAYABLE" (VISIONOS).
 * Basado en TeamNewPipe/NewPipeExtractor PR #1600 (GPL-3.0). Cuando salga una release de
 * NewPipeExtractor con ese arreglo, se sube la version y se borra este archivo (y sus usos en
 * DownloaderPlugin: load() / isUnplayable()).
 *
 * Constantes de ClientsConstants / InnertubeClientRequestInfo.ofIosProducerClient del PR
 * (a su vez del perfil ios_producer de yt-dlp). visitorData: igual que el PR, con un POST a
 * youtubei/v1/visitor_id usando el mismo cliente y headers (el extractor no lo expone).
 */
final class IosProducerFallback {

    private static final String CLIENT_ID = "92";
    private static final String CLIENT_NAME = "IOS_PRODUCER";
    private static final String CLIENT_VERSION = "0.147.945";
    private static final String DEVICE_MODEL = "iPhone16,2";
    private static final String OS_VERSION = "18.3.2.22D82";
    private static final String USER_AGENT = "com.google.ios.youtubeproducer/" + CLIENT_VERSION
            + " (" + DEVICE_MODEL + "; U; CPU iOS 18_3_2 like Mac OS X;)";
    private static final String BASE = "https://www.youtube.com/youtubei/v1/";
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
    private static final MediaType JSON = MediaType.parse("application/json");
    private static final Pattern RES = Pattern.compile("^(\\d+)p");
    private static final Random RANDOM = new Random();

    private IosProducerFallback() {}

    private static final class Fmt {
        String url, mime, codec;
        int height;
        boolean hdr, defaultTrack = true, videoOnly, video;
        long len, bps;
    }

    private static final class IosMedia extends DownloaderPlugin.Media {
        final List<Fmt> fmts = new ArrayList<>();

        private DownloaderPlugin.Src src(Fmt f) {
            final long size = f.len > 0 ? f.len : (f.bps > 0 && durationSec > 0 ? f.bps * durationSec / 8 : 0);
            return new DownloaderPlugin.Src(f.url, f.len, size, f.videoOnly);
        }

        private static long score(Fmt f) {
            return (f.video ? (f.hdr ? 0 : 1L << 40) : (f.defaultTrack ? 1L << 40 : 0)) + Math.max(0, f.bps);
        }

        private Fmt best(boolean videoOnly, boolean webm, int h) {
            Fmt best = null;
            for (final Fmt f : fmts) {
                if (!f.video || f.videoOnly != videoOnly || f.height != h) continue;
                final boolean ok = webm
                        ? f.mime.equals("video/webm") && (f.codec.startsWith("vp9") || f.codec.startsWith("vp09"))
                        : f.mime.equals("video/mp4") && f.codec.startsWith("avc1");
                if (ok && (best == null || score(f) > score(best))) best = f;
            }
            return best;
        }

        @Override
        DownloaderPlugin.Src video(boolean webm, int h) {
            Fmt f = best(true, webm, h);
            if (f == null) f = best(false, webm, h);
            return f != null ? src(f) : null;
        }

        @Override
        DownloaderPlugin.Src audio(boolean m4a) {
            Fmt best = null;
            for (final Fmt f : fmts) {
                if (f.video) continue;
                final boolean ok = m4a ? f.mime.equals("audio/mp4") : f.mime.equals("audio/webm") && f.codec.contains("opus");
                if (ok && (best == null || score(f) > score(best))) best = f;
            }
            return best != null ? src(best) : null;
        }
    }

    private static String random(int n) {
        final StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return sb.toString();
    }

    private static JSONObject context(String visitorData) throws Exception {
        final JSONObject client = new JSONObject()
                .put("clientName", CLIENT_NAME)
                .put("clientVersion", CLIENT_VERSION)
                .put("clientScreen", "WATCH")
                .put("platform", "MOBILE");
        if (visitorData != null) client.put("visitorData", visitorData);
        client.put("deviceMake", "Apple")
                .put("deviceModel", DEVICE_MODEL)
                .put("osName", "iPhone")
                .put("osVersion", OS_VERSION)
                .put("hl", "en-GB")
                .put("gl", "GB")
                .put("utcOffsetMinutes", 0);
        return new JSONObject()
                .put("context", new JSONObject()
                        .put("client", client)
                        .put("request", new JSONObject().put("internalExperimentFlags", new JSONArray()).put("useSsl", true))
                        .put("user", new JSONObject().put("lockedSafetyMode", false)));
    }

    private static JSONObject post(OkHttpClient http, String url, JSONObject body) throws Exception {
        final Request req = new Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("X-Goog-Api-Format-Version", "2")
                .post(RequestBody.create(body.toString().getBytes(StandardCharsets.UTF_8), JSON))
                .build();
        try (Response resp = http.newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) throw new IOException("HTTP " + resp.code());
            return new JSONObject(resp.body().string());
        }
    }

    static DownloaderPlugin.Media fetch(OkHttpClient http, String videoId) throws Exception {
        final String visitorData = post(http, BASE + "visitor_id?prettyPrint=false", context(null))
                .getJSONObject("responseContext").optString("visitorData", "");
        if (visitorData.isEmpty()) throw new IllegalStateException("IOS_PRODUCER: sin visitorData");

        final JSONObject body = context(visitorData)
                .put("videoId", videoId)
                .put("cpn", random(16))
                .put("contentCheckOk", true)
                .put("racyCheckOk", true);
        final JSONObject r = post(http, BASE + "player?prettyPrint=false&t=" + random(12) + "&id=" + videoId, body);

        final JSONObject ps = r.optJSONObject("playabilityStatus");
        final String status = ps != null ? ps.optString("status", "") : "";
        if (!status.equalsIgnoreCase("OK")) {
            throw new IllegalStateException("IOS_PRODUCER: playabilityStatus " + status + " " + (ps != null ? ps.optString("reason", "") : ""));
        }
        final JSONObject vd = r.getJSONObject("videoDetails");
        if (!videoId.equals(vd.optString("videoId"))) throw new IllegalStateException("IOS_PRODUCER: videoId distinto");

        final IosMedia m = new IosMedia();
        m.title = vd.getString("title");
        m.author = vd.optString("author", "");
        m.durationSec = vd.optLong("lengthSeconds", 0);
        String thumb = "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg";
        final JSONArray th = vd.optJSONObject("thumbnail") != null ? vd.getJSONObject("thumbnail").optJSONArray("thumbnails") : null;
        if (th != null && th.length() > 0) thumb = th.getJSONObject(th.length() - 1).optString("url", thumb);
        m.thumbnail = thumb;

        final JSONObject sd = r.optJSONObject("streamingData");
        if (sd == null) throw new IllegalStateException("IOS_PRODUCER: sin streamingData");
        for (final String key : new String[]{"formats", "adaptiveFormats"}) {
            final JSONArray arr = sd.optJSONArray(key);
            if (arr == null) continue;
            for (int i = 0; i < arr.length(); i++) {
                final JSONObject j = arr.getJSONObject(i);
                final String url = j.optString("url", "");
                final String mimeFull = j.optString("mimeType", "");
                if (url.isEmpty() || mimeFull.isEmpty()) continue;
                final Fmt f = new Fmt();
                f.url = url;
                f.mime = mimeFull.split(";")[0].trim().toLowerCase(Locale.ROOT);
                final int q = mimeFull.indexOf("codecs=\"");
                f.codec = q < 0 ? "" : mimeFull.substring(q + 8).split("\"")[0].toLowerCase(Locale.ROOT);
                f.video = f.mime.startsWith("video/");
                f.videoOnly = f.video && key.equals("adaptiveFormats");
                f.len = j.optLong("contentLength", 0);
                f.bps = j.optLong("bitrate", 0);
                final String label = j.optString("qualityLabel", "");
                final Matcher mm = RES.matcher(label);
                if (mm.find()) f.height = Integer.parseInt(mm.group(1));
                else f.height = Math.min(j.optInt("width", 0), j.optInt("height", 0));
                f.hdr = label.contains("HDR") || f.codec.startsWith("vp09.02");
                final JSONObject at = j.optJSONObject("audioTrack");
                if (at != null && !at.optBoolean("audioIsDefault", true)) f.defaultTrack = false;
                m.fmts.add(f);
            }
        }
        Log.i("bajarYoutube", "Reintento IOS_PRODUCER OK para " + videoId + " (" + m.fmts.size() + " formatos)");
        return m;
    }
}
