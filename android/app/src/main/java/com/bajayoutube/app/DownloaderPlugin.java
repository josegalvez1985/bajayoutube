package com.bajayoutube.app;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaMuxer;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Log;
import android.webkit.MimeTypeMap;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PermissionState;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException;
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException;
import org.schabi.newpipe.extractor.exceptions.PrivateContentException;
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException;
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException;
import org.schabi.newpipe.extractor.services.youtube.ItagItem;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.AudioTrackType;
import org.schabi.newpipe.extractor.stream.DeliveryMethod;
import org.schabi.newpipe.extractor.stream.Stream;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.VideoStream;

/**
 * Extracción (NewPipeExtractor) y descarga de YouTube en el propio teléfono, sin servidor.
 * Contrato con la web: getInfo({ id }), download({ id, format, downloadId }), cancel({ downloadId })
 * y el evento "progress" { downloadId, loaded, total }.
 * readClipboard(): lee el portapapeles nativo porque el WebView de Fire OS deniega navigator.clipboard.readText.
 */
@CapacitorPlugin(
        name = "Downloader",
        permissions = @Permission(strings = {Manifest.permission.WRITE_EXTERNAL_STORAGE}, alias = "storage")
)
public class DownloaderPlugin extends Plugin {

    private static final int[] HEIGHTS = {2160, 1440, 1080, 720, 480, 360, 240, 144};
    // YouTube limita la velocidad de un pedido largo: se baja en bloques de 10 MB (parámetro range=).
    private static final long CHUNK = 10L * 1024 * 1024;
    private static final Pattern CLEN = Pattern.compile("[?&]clen=(\\d+)");
    private static final Pattern RES = Pattern.compile("^(\\d+)p");
    private static boolean initialized = false;

    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();
    private final Map<String, Job> jobs = new ConcurrentHashMap<>();

    private static final class Job {
        volatile boolean cancelled;
        volatile Call call;
    }

    private static final class CancelledException extends Exception {}

    private static final class FormatNotFoundException extends Exception {}

    private static synchronized void ensureInit() {
        if (!initialized) {
            NewPipe.init(DownloaderImpl.getInstance());
            initialized = true;
        }
    }

    private static StreamInfo fetchInfo(String id) throws Exception {
        ensureInit();
        return StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=" + id);
    }

    // ---------- Fuente de streams (NewPipe o, temporal, IOS_PRODUCER) ----------

    static final class Src {
        final String url;
        final long exact, size;
        final boolean videoOnly;

        Src(String url, long exact, long size, boolean videoOnly) {
            this.url = url;
            this.exact = exact;
            this.size = size;
            this.videoOnly = videoOnly;
        }
    }

    abstract static class Media {
        String title, author, thumbnail;
        long durationSec;

        abstract Src video(boolean webm, int h);

        abstract Src audio(boolean m4a);
    }

    private static Src src(Stream s, long dur, boolean videoOnly) {
        return s == null ? null : new Src(s.getContent(), exactLength(s), streamSize(s, dur), videoOnly);
    }

    private static Media mediaOf(StreamInfo info, String id) {
        final long dur = info.getDuration();
        final Media m = new Media() {
            @Override
            Src video(boolean webm, int h) {
                final VideoStream v = pickVideo(info, webm, h);
                return v == null ? null : src(v, dur, v.isVideoOnly());
            }

            @Override
            Src audio(boolean m4a) {
                return src(bestAudio(info, m4a), dur, false);
            }
        };
        m.title = info.getName();
        m.author = info.getUploaderName() != null ? info.getUploaderName() : "";
        m.thumbnail = thumbnail(info, id);
        m.durationSec = dur;
        return m;
    }

    // NewPipeExtractor 0.27.1: videos "para chicos" dan ContentNotAvailableException UNPLAYABLE (PR #1597/#1600).
    private static boolean isUnplayable(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t.getClass() == ContentNotAvailableException.class
                    && t.getMessage() != null && t.getMessage().contains("UNPLAYABLE")) return true;
        }
        return false;
    }

    // TEMPORAL (borrar con IosProducerFallback cuando NewPipeExtractor traiga el arreglo #1600).
    private Media load(String id) throws Exception {
        try {
            return mediaOf(fetchInfo(id), id);
        } catch (Exception e) {
            if (!isUnplayable(e)) throw e;
            try {
                return IosProducerFallback.fetch(http, id);
            } catch (Throwable t) {
                Log.e("bajarYoutube", "Reintento IOS_PRODUCER falló", t);
                throw e;
            }
        }
    }

    // ---------- getInfo ----------

    @PluginMethod
    public void getInfo(PluginCall call) {
        final String id = call.getString("id");
        if (id == null || id.isEmpty()) {
            call.reject("No se pudo procesar el video. Probá de nuevo en un rato.");
            return;
        }
        executor.execute(() -> {
            try {
                final Media info = load(id);
                final JSArray formats = new JSArray();

                for (final boolean webm : new boolean[]{false, true}) {
                    final String container = webm ? "webm" : "mp4";
                    final Src audio = info.audio(!webm);
                    boolean recommended = false;
                    for (final int h : HEIGHTS) {
                        final Src v = info.video(webm, h);
                        if (v == null || (v.videoOnly && audio == null)) continue;
                        final JSObject f = new JSObject();
                        f.put("id", container + "-" + h);
                        f.put("kind", "video");
                        f.put("container", container);
                        f.put("quality", h + "p");
                        f.put("note", note(h));
                        f.put("size", v.size + (v.videoOnly ? audio.size : 0));
                        if (!recommended && h <= 1080) {
                            f.put("recommended", true);
                            recommended = true;
                        }
                        formats.put(f);
                    }
                }

                final Src m4a = info.audio(true);
                if (m4a != null) {
                    final JSObject f = audioFormat("m4a-128", "m4a", "128 kbps", m4a.size);
                    f.put("recommended", true);
                    formats.put(f);
                }
                final Src opus = info.audio(false);
                if (opus != null) {
                    formats.put(audioFormat("opus-160", "opus", "160 kbps", opus.size));
                }

                final JSObject ret = new JSObject();
                ret.put("id", id);
                ret.put("title", info.title);
                ret.put("author", info.author);
                ret.put("thumbnail", info.thumbnail);
                ret.put("formats", formats);
                call.resolve(ret);
            } catch (Throwable e) {
                Log.e("bajarYoutube", "getInfo falló", e);
                call.reject(errorMessage(e));
            }
        });
    }

    private static JSObject audioFormat(String id, String container, String quality, long size) {
        final JSObject f = new JSObject();
        f.put("id", id);
        f.put("kind", "audio");
        f.put("container", container);
        f.put("quality", quality);
        f.put("note", "Original de YouTube");
        f.put("size", size);
        return f;
    }

    private static String note(int h) {
        switch (h) {
            case 2160: return "4K";
            case 1440: return "2K";
            case 1080: return "Full HD";
            case 720: return "HD";
            case 144: return "Ahorra datos";
            default: return "";
        }
    }

    private static String thumbnail(StreamInfo info, String id) {
        Image best = null;
        if (info.getThumbnails() != null) {
            for (final Image img : info.getThumbnails()) {
                if (best == null || (long) img.getWidth() * img.getHeight() > (long) best.getWidth() * best.getHeight()) {
                    best = img;
                }
            }
        }
        return best != null ? best.getUrl() : "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg";
    }

    // ---------- Elección de streams ----------

    private static boolean usable(Stream s) {
        return s.isUrl() && s.getDeliveryMethod() == DeliveryMethod.PROGRESSIVE_HTTP && s.getFormat() != null;
    }

    // "1080p" de YouTube, o el lado menor: así entran Shorts verticales (1080x1920) y panorámicos (1920x816).
    private static int heightOf(VideoStream v) {
        final Matcher m = RES.matcher(v.getResolution() != null ? v.getResolution() : "");
        if (m.find()) return Integer.parseInt(m.group(1));
        final int w = v.getWidth(), h = v.getHeight();
        return w > 0 && h > 0 ? Math.min(w, h) : h;
    }

    private static boolean matches(VideoStream v, boolean webm, int h) {
        if (!usable(v) || heightOf(v) != h) return false;
        final String codec = v.getCodec() != null ? v.getCodec().toLowerCase() : "";
        return webm
                ? v.getFormat() == MediaFormat.WEBM && (codec.startsWith("vp9") || codec.startsWith("vp09"))
                : v.getFormat() == MediaFormat.MPEG_4 && codec.startsWith("avc1");
    }

    // Prefiere SDR sobre HDR y, entre iguales, el de más bitrate.
    private static long videoScore(VideoStream v) {
        final String res = v.getResolution() != null ? v.getResolution() : "";
        final String codec = v.getCodec() != null ? v.getCodec() : "";
        final boolean hdr = res.contains("HDR") || codec.startsWith("vp09.02");
        return (hdr ? 0 : 1L << 40) + Math.max(0, v.getBitrate());
    }

    // Video solo (DASH) de esa altura; si no hay, un stream progresivo (video+audio) exacto.
    private static VideoStream pickVideo(StreamInfo info, boolean webm, int h) {
        VideoStream best = null;
        if (info.getVideoOnlyStreams() != null) {
            for (final VideoStream v : info.getVideoOnlyStreams()) {
                if (matches(v, webm, h) && (best == null || videoScore(v) > videoScore(best))) best = v;
            }
        }
        if (best == null && info.getVideoStreams() != null) {
            for (final VideoStream v : info.getVideoStreams()) {
                if (matches(v, webm, h) && (best == null || videoScore(v) > videoScore(best))) best = v;
            }
        }
        return best;
    }

    // m4a = AAC en MP4; si no, Opus en WebM. Prefiere la pista original (no doblada) y más bitrate.
    private static AudioStream bestAudio(StreamInfo info, boolean m4a) {
        AudioStream best = null;
        if (info.getAudioStreams() == null) return null;
        for (final AudioStream a : info.getAudioStreams()) {
            if (!usable(a)) continue;
            final MediaFormat f = a.getFormat();
            final String codec = a.getCodec() != null ? a.getCodec().toLowerCase() : "";
            final boolean match = m4a
                    ? f == MediaFormat.M4A
                    : f == MediaFormat.WEBMA_OPUS || (f == MediaFormat.WEBMA && codec.contains("opus"));
            if (match && (best == null || audioScore(a) > audioScore(best))) best = a;
        }
        return best;
    }

    private static long audioScore(AudioStream a) {
        final AudioTrackType t = a.getAudioTrackType();
        return (t == null || t == AudioTrackType.ORIGINAL ? 1L << 40 : 0) + Math.max(0, a.getAverageBitrate());
    }

    // Bytes exactos del stream (contentLength o clen= de la URL), 0 si no se sabe.
    private static long exactLength(Stream s) {
        final ItagItem it = s.getItagItem();
        if (it != null && it.getContentLength() > 0) return it.getContentLength();
        final Matcher m = CLEN.matcher(s.getContent());
        return m.find() ? Long.parseLong(m.group(1)) : 0;
    }

    // Exactos si se saben; si no, bitrate × duración / 8.
    private static long streamSize(Stream s, long durationSec) {
        final long exact = exactLength(s);
        if (exact > 0) return exact;
        final ItagItem it = s.getItagItem();
        long bps = it != null ? it.getBitrate() : 0;
        if (bps <= 0 && s instanceof VideoStream) bps = ((VideoStream) s).getBitrate();
        if (bps <= 0 && s instanceof AudioStream) bps = ((AudioStream) s).getAverageBitrate() * 1000L;
        return bps > 0 && durationSec > 0 ? bps * durationSec / 8 : 0;
    }

    // ---------- download / cancel ----------

    @PluginMethod
    public void download(PluginCall call) {
        final String id = call.getString("id");
        final String format = call.getString("format");
        final Object downloadId = call.getData().opt("downloadId");
        if (id == null || id.isEmpty() || format == null) {
            call.reject("Ese formato no está disponible para este video. Probá con otra calidad.");
            return;
        }
        // Android 9 (Fire OS 7): sin MediaStore.Downloads hace falta el permiso de almacenamiento.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && getPermissionState("storage") != PermissionState.GRANTED) {
            requestPermissionForAlias("storage", call, "storagePermission");
            return;
        }
        final String key = String.valueOf(downloadId);
        final Job job = new Job();
        jobs.put(key, job);

        executor.execute(() -> {
            File tmpVideo = null, tmpAudio = null, tmpOut = null;
            try {
                final Media info = load(id);
                checkCancelled(job);
                final File cache = getContext().getCacheDir();
                final File result;
                final String ext;

                if (format.equals("m4a-128") || format.equals("opus-160")) {
                    final boolean m4a = format.equals("m4a-128");
                    final Src a = info.audio(m4a);
                    if (a == null) throw new FormatNotFoundException();
                    final Progress p = new Progress(downloadId, a.size);
                    tmpAudio = File.createTempFile("baja-a", ".tmp", cache);
                    fetch(job, a, tmpAudio, p);
                    p.emit();
                    if (m4a) {
                        // El m4a de YouTube es MP4 fragmentado (DASH): se reempaqueta, sin recodificar,
                        // para que todos los reproductores lean bien la duración. Si falla, va tal cual.
                        tmpOut = File.createTempFile("baja-o", ".tmp", cache);
                        File r;
                        try {
                            mux(job, null, tmpAudio, tmpOut, false);
                            r = tmpOut;
                        } catch (CancelledException e) {
                            throw e;
                        } catch (Exception e) {
                            r = tmpAudio;
                        }
                        result = r;
                        ext = "m4a";
                    } else {
                        result = tmpAudio;
                        ext = "webm";
                    }
                } else {
                    final String[] parts = format.split("-");
                    final int h = parts.length == 2 && parts[1].matches("\\d{1,4}") ? Integer.parseInt(parts[1]) : -1;
                    final boolean webm = parts[0].equals("webm");
                    if (!(webm || parts[0].equals("mp4")) || !isKnownHeight(h)) throw new FormatNotFoundException();
                    final Src v = info.video(webm, h);
                    if (v == null) throw new FormatNotFoundException();
                    ext = webm ? "webm" : "mp4";

                    if (!v.videoOnly) {
                        final Progress p = new Progress(downloadId, v.size);
                        tmpVideo = File.createTempFile("baja-v", ".tmp", cache);
                        fetch(job, v, tmpVideo, p);
                        p.emit();
                        result = tmpVideo;
                    } else {
                        final Src a = info.audio(!webm);
                        if (a == null) throw new FormatNotFoundException();
                        final Progress p = new Progress(downloadId, v.size + a.size);
                        tmpVideo = File.createTempFile("baja-v", ".tmp", cache);
                        tmpAudio = File.createTempFile("baja-a", ".tmp", cache);
                        fetch(job, v, tmpVideo, p);
                        fetch(job, a, tmpAudio, p);
                        p.emit();
                        tmpOut = File.createTempFile("baja-o", ".tmp", cache);
                        mux(job, tmpVideo, tmpAudio, tmpOut, webm);
                        result = tmpOut;
                    }
                }

                checkCancelled(job);
                call.resolve(save(job, result, info.title, ext));
            } catch (CancelledException e) {
                call.reject("Cancelado", "CANCELLED");
            } catch (Throwable e) {
                if (job.cancelled) call.reject("Cancelado", "CANCELLED");
                else {
                    Log.e("bajarYoutube", "download falló", e);
                    call.reject(errorMessage(e));
                }
            } finally {
                for (final File f : new File[]{tmpVideo, tmpAudio, tmpOut}) {
                    if (f != null) f.delete();
                }
                jobs.remove(key);
            }
        });
    }

    @PermissionCallback
    private void storagePermission(PluginCall call) {
        if (getPermissionState("storage") == PermissionState.GRANTED) {
            download(call);
        } else {
            call.reject("Sin permiso para guardar en Descargas. Activalo en Ajustes > Apps > bajarYoutube > Permisos.");
        }
    }

    @PluginMethod
    public void cancel(PluginCall call) {
        final Job job = jobs.get(String.valueOf(call.getData().opt("downloadId")));
        if (job != null) {
            job.cancelled = true;
            final Call c = job.call;
            if (c != null) c.cancel();
        }
        call.resolve();
    }

    @PluginMethod
    public void readClipboard(final PluginCall call) {
        getActivity().runOnUiThread(() -> {
            try {
                final ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                String text = "";
                final ClipData clip = cm == null ? null : cm.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0) {
                    final CharSequence cs = clip.getItemAt(0).coerceToText(getContext());
                    if (cs != null) text = cs.toString();
                }
                final JSObject res = new JSObject();
                res.put("text", text);
                call.resolve(res);
            } catch (Exception e) {
                Log.e("bajarYoutube", "readClipboard falló", e);
                call.reject("No se pudo leer el portapapeles.");
            }
        });
    }

    private static boolean isKnownHeight(int h) {
        for (final int x : HEIGHTS) if (x == h) return true;
        return false;
    }

    private static void checkCancelled(Job job) throws CancelledException {
        if (job.cancelled) throw new CancelledException();
    }

    // Avance acumulado de todos los streams de una descarga; como mucho 4 eventos por segundo.
    private final class Progress {
        final Object downloadId;
        final long total;
        long loaded;
        long last;

        Progress(Object downloadId, long total) {
            this.downloadId = downloadId;
            this.total = total;
        }

        void add(long n) {
            loaded += n;
            final long now = SystemClock.elapsedRealtime();
            if (now - last >= 250) {
                last = now;
                emit();
            }
        }

        void emit() {
            final JSObject d = new JSObject();
            d.put("downloadId", downloadId);
            d.put("loaded", loaded);
            d.put("total", total);
            notifyListeners("progress", d);
        }
    }

    private void fetch(Job job, Src s, File file, Progress p) throws Exception {
        final String url = s.url;
        final String sep = url.contains("?") ? "&" : "?";
        final long len = s.exact;
        final byte[] buf = new byte[64 * 1024];
        long got = 0;
        try (FileOutputStream out = new FileOutputStream(file)) {
            while (true) {
                checkCancelled(job);
                final Request req = new Request.Builder()
                        .url(url + sep + "range=" + got + "-" + (got + CHUNK - 1))
                        .build();
                final Call c = http.newCall(req);
                job.call = c;
                if (job.cancelled) c.cancel();
                long chunkGot = 0;
                try (Response resp = c.execute()) {
                    if (resp.code() == 416) break;
                    final ResponseBody body = resp.body();
                    if (!resp.isSuccessful() || body == null) {
                        throw new IllegalStateException("HTTP " + resp.code());
                    }
                    try (InputStream in = body.byteStream()) {
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                            got += n;
                            chunkGot += n;
                            p.add(n);
                        }
                    }
                } catch (IOException e) {
                    if (job.cancelled) throw new CancelledException();
                    throw e;
                } finally {
                    job.call = null;
                }
                if (chunkGot != CHUNK || (len > 0 && got >= len)) break;
            }
        }
    }

    // ---------- Combinación (sin recodificar) ----------

    private static int findTrack(MediaExtractor ex, String prefix) {
        for (int i = 0; i < ex.getTrackCount(); i++) {
            final String mime = ex.getTrackFormat(i).getString(android.media.MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith(prefix)) return i;
        }
        return -1;
    }

    /** Une video (puede ser null: solo audio) y audio en un MP4 o WebM, intercalando por tiempo. */
    private static void mux(Job job, File video, File audio, File out, boolean webm) throws Exception {
        final MediaExtractor ve = video != null ? new MediaExtractor() : null;
        final MediaExtractor ae = new MediaExtractor();
        MediaMuxer muxer = null;
        try {
            ae.setDataSource(audio.getAbsolutePath());
            final int at = findTrack(ae, "audio/");
            if (at < 0) throw new IllegalStateException("Sin pista de audio");
            ae.selectTrack(at);
            int vt = -1;
            if (ve != null) {
                ve.setDataSource(video.getAbsolutePath());
                vt = findTrack(ve, "video/");
                if (vt < 0) throw new IllegalStateException("Sin pista de video");
                ve.selectTrack(vt);
            }

            muxer = new MediaMuxer(out.getAbsolutePath(), webm
                    ? MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
                    : MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            final int vo = ve != null ? muxer.addTrack(ve.getTrackFormat(vt)) : -1;
            final int ao = muxer.addTrack(ae.getTrackFormat(at));
            muxer.start();

            final ByteBuffer buf = ByteBuffer.allocateDirect(8 * 1024 * 1024);
            final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean vDone = ve == null, aDone = false;
            while (!vDone || !aDone) {
                checkCancelled(job);
                final boolean useVideo = !vDone && (aDone || ve.getSampleTime() <= ae.getSampleTime());
                final MediaExtractor ex = useVideo ? ve : ae;
                final int size = ex.readSampleData(buf, 0);
                if (size < 0) {
                    if (useVideo) vDone = true;
                    else aDone = true;
                    continue;
                }
                final int flags = (ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                        ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0;
                info.set(0, size, ex.getSampleTime(), flags);
                muxer.writeSampleData(useVideo ? vo : ao, buf, info);
                ex.advance();
            }
            muxer.stop();
        } finally {
            if (ve != null) ve.release();
            ae.release();
            if (muxer != null) {
                try {
                    muxer.release();
                } catch (Exception ignored) {
                }
            }
        }
    }

    // ---------- Guardado en Descargas/bajarYoutube ----------

    private static String safeName(String title) {
        String name = (title != null ? title : "").replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        name = name.replaceAll("^\\.+|\\.+$", "").trim();
        if (name.length() > 150) {
            name = name.substring(0, Character.isHighSurrogate(name.charAt(149)) ? 149 : 150).trim();
        }
        // Límite de 255 bytes del sistema de archivos (títulos con emojis o alfabetos no latinos).
        while (name.getBytes(StandardCharsets.UTF_8).length > 240) {
            name = name.substring(0, name.offsetByCodePoints(0, name.codePointCount(0, name.length()) - 1));
        }
        return name.isEmpty() ? "video" : name;
    }

    private JSObject save(Job job, File file, String title, String ext) throws Exception {
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        if (mime == null) mime = "application/octet-stream";
        final String fallbackName = safeName(title) + "." + ext;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return saveLegacy(job, file, safeName(title), ext, mime);
        final ContentResolver resolver = getContext().getContentResolver();
        final ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, fallbackName);
        values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/bajarYoutube");
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        final Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IllegalStateException("No se pudo crear el archivo");

        boolean ok = false;
        try {
            try (OutputStream os = resolver.openOutputStream(uri); InputStream is = new FileInputStream(file)) {
                if (os == null) throw new IllegalStateException("No se pudo escribir el archivo");
                final byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = is.read(buf)) > 0) {
                    checkCancelled(job);
                    os.write(buf, 0, n);
                }
            } catch (IOException e) {
                // Disco lleno o similar: no es un problema de conexión.
                throw new IllegalStateException(e);
            }
            values.clear();
            values.put(MediaStore.MediaColumns.IS_PENDING, 0);
            resolver.update(uri, values, null, null);

            // MediaStore renombra si ya existe ("titulo (1).mp4"): se informa el nombre real.
            String name = fallbackName;
            try (Cursor c = resolver.query(uri, new String[]{MediaStore.MediaColumns.DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst() && c.getString(0) != null) name = c.getString(0);
            }
            final JSObject ret = new JSObject();
            ret.put("name", name);
            ret.put("size", file.length());
            ret.put("uri", uri.toString());
            ok = true;
            return ret;
        } finally {
            if (!ok) resolver.delete(uri, null, null);
        }
    }

    // Android 9: se escribe directo en Descargas/bajarYoutube y se avisa al escáner de medios.
    @SuppressWarnings("deprecation")
    private JSObject saveLegacy(Job job, File file, String base, String ext, String mime) throws Exception {
        final File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "bajarYoutube");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IllegalStateException("No se pudo crear la carpeta");
        File dest = new File(dir, base + "." + ext);
        for (int i = 1; dest.exists(); i++) dest = new File(dir, base + " (" + i + ")." + ext);

        boolean ok = false;
        try {
            try (OutputStream os = new FileOutputStream(dest); InputStream is = new FileInputStream(file)) {
                final byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = is.read(buf)) > 0) {
                    checkCancelled(job);
                    os.write(buf, 0, n);
                }
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            MediaScannerConnection.scanFile(getContext(), new String[]{dest.getAbsolutePath()}, new String[]{mime}, null);
            final JSObject ret = new JSObject();
            ret.put("name", dest.getName());
            ret.put("size", file.length());
            ret.put("uri", Uri.fromFile(dest).toString());
            ok = true;
            return ret;
        } finally {
            if (!ok) dest.delete();
        }
    }

    // ---------- Errores ----------

    private static boolean has(Throwable e, Class<?> type) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (type.isInstance(t)) return true;
        }
        return false;
    }

    private static String errorMessage(Throwable e) {
        if (has(e, PrivateContentException.class)) return "El video es privado.";
        if (has(e, AgeRestrictedContentException.class)) return "El video tiene restricción de edad.";
        if (has(e, ReCaptchaException.class) || has(e, SignInConfirmNotBotException.class)) {
            return "YouTube pidió una verificación. Probá de nuevo más tarde.";
        }
        // NewPipeExtractor 0.27.1: videos "para chicos" devuelven UNPLAYABLE aunque son públicos (PR #1597/#1600).
        if (isUnplayable(e)) {
            return "YouTube no deja bajar este video por ahora. Pasa con algunos videos para chicos; probá con otro.";
        }
        if (has(e, ContentNotAvailableException.class)) {
            return "El video no está disponible. Puede haber sido eliminado.";
        }
        if (has(e, FormatNotFoundException.class)) {
            return "Ese formato no está disponible para este video. Probá con otra calidad.";
        }
        if (e instanceof IOException) return "No hay conexión. Revisá internet y probá de nuevo.";
        // Sin USB no hay logcat: se agrega la causa más profunda para poder reportar el error real.
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        String msg = root.getMessage() != null ? root.getMessage().replace('\n', ' ') : "";
        if (msg.length() > 150) msg = msg.substring(0, 150);
        return "No se pudo procesar el video. Probá de nuevo en un rato. (Detalle: "
                + root.getClass().getSimpleName() + ": " + msg + ")";
    }
}
