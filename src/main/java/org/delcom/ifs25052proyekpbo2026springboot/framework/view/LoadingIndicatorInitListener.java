package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import com.vaadin.flow.server.communication.IndexHtmlResponse;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

/**
 * Mengaktifkan indikator loading Vaadin secara cepat, mengoptimalkan metrik
 * FCP/LCP/TBT/CLS, caching aset statis, serta menyertakan atribut SEO dan
 * aksesibilitas pada dokumen HTML awal PilahPintar.
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener, Filter {

    private static final String DEFAULT_TITLE = "PilahPintar - Klasifikasi Sampah Berbasis AI";
    private static final String DEFAULT_DESCRIPTION =
            "PilahPintar membantu mengenali jenis sampah (organik, anorganik, B3, residu) dan langkah pembuangannya.";

    private static final Map<String, RouteMeta> ROUTE_META = Map.ofEntries(
            Map.entry("/login", new RouteMeta(
                    "Masuk - PilahPintar",
                    "Masuk ke akun PilahPintar untuk memindai sampah, melihat riwayat pilah, dan membuka kamus sampah.")),
            Map.entry("/register", new RouteMeta(
                    "Daftar - PilahPintar",
                    "Buat akun PilahPintar baru untuk mulai memilah sampah secara tepat dan mencatat riwayat pindai.")),
            Map.entry("/guide", new RouteMeta(
                    "Panduan Pilah Sampah - PilahPintar",
                    "Panduan lengkap pemilahan sampah Organik, Anorganik, B3, dan Residu beserta cara pembuangan aman.")),
            Map.entry("/", new RouteMeta(
                    "Beranda - PilahPintar",
                    "Ringkasan statistik pemilahan sampah pribadi, tips harian, dan akses cepat ke pemindai AI.")),
            Map.entry("/scan", new RouteMeta(
                    "Pindai Sampah - PilahPintar",
                    "Unggah foto atau ketik nama sampah untuk mengenali kategori dan panduan pembuangannya.")),
            Map.entry("/history", new RouteMeta(
                    "Riwayat Pindai - PilahPintar",
                    "Lihat, saring, dan kelola riwayat klasifikasi sampah milikmu di PilahPintar.")),
            Map.entry("/dictionary", new RouteMeta(
                    "Kamus Sampah - PilahPintar",
                    "Cari jenis sampah umum di Indonesia beserta kategori dan tips pemilahannya.")),
            Map.entry("/profile", new RouteMeta(
                    "Profil Pengguna - PilahPintar",
                    "Perbarui nama lengkap, kata sandi, dan foto profil akun PilahPintar.")),
            Map.entry("/admin", new RouteMeta(
                    "Dashboard Admin - PilahPintar",
                    "Pantau statistik global, akurasi klasifikasi AI, dan koreksi pengguna di PilahPintar.")),
            Map.entry("/admin/dictionary", new RouteMeta(
                    "Kelola Kamus - PilahPintar",
                    "Tambah, ubah, dan hapus entri kamus sampah PilahPintar.")),
            Map.entry("/users", new RouteMeta(
                    "Daftar Pengguna - PilahPintar",
                    "Daftar pengguna terdaftar dan jumlah pindai di PilahPintar."))
    );

    private static final String INLINE_CUSTOM_CSS = loadCustomCss();

    private static String loadCustomCss() {
        try (InputStream in = LoadingIndicatorInitListener.class.getResourceAsStream("/META-INF/resources/styles.css")) {
            if (in == null) {
                return "";
            }
            String raw = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return raw.replaceAll("/\\*[^*]*\\*+(?:[^/*][^*]*\\*+)*/", "")
                    .replaceAll("\\s+", " ")
                    .trim();
        } catch (IOException e) {
            return "";
        }
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        if (req instanceof HttpServletRequest httpReq && res instanceof HttpServletResponse httpRes) {
            String uri = httpReq.getRequestURI();
            if (uri != null && isCacheableStaticAsset(uri)) {
                String cacheValue = "public, max-age=31536000, immutable";
                httpRes.setHeader("Cache-Control", cacheValue);
                HttpServletResponseWrapper wrapper = new HttpServletResponseWrapper(httpRes) {
                    @Override
                    public void setHeader(String name, String value) {
                        if (isCacheHeader(name)) {
                            return;
                        }
                        super.setHeader(name, value);
                    }

                    @Override
                    public void addHeader(String name, String value) {
                        if (isCacheHeader(name)) {
                            return;
                        }
                        super.addHeader(name, value);
                    }

                    @Override
                    public void setDateHeader(String name, long date) {
                        if (isCacheHeader(name)) {
                            return;
                        }
                        super.setDateHeader(name, date);
                    }

                    @Override
                    public void addDateHeader(String name, long date) {
                        if (isCacheHeader(name)) {
                            return;
                        }
                        super.addDateHeader(name, date);
                    }
                };
                chain.doFilter(req, wrapper);
                httpRes.setHeader("Cache-Control", cacheValue);
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private static boolean isCacheHeader(String name) {
        return "Cache-Control".equalsIgnoreCase(name)
                || "Pragma".equalsIgnoreCase(name)
                || "Expires".equalsIgnoreCase(name);
    }

    private static boolean isCacheableStaticAsset(String uri) {
        return uri.startsWith("/uploads/")
                || uri.startsWith("/lumo/")
                || uri.startsWith("/VAADIN/build/")
                || uri.startsWith("/VAADIN/static/")
                || uri.startsWith("/icons/")
                || uri.equals("/styles.css")
                || uri.equals("/favicon.ico");
    }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(this::configureIndexHtml);
        event.getSource().addUIInitListener(uiEvent -> {
            uiEvent.getUI().setLocale(Locale.forLanguageTag("id-ID"));
            LoadingIndicatorConfiguration conf = uiEvent.getUI().getLoadingIndicatorConfiguration();
            conf.setApplyDefaultTheme(false);
            conf.setFirstDelay(80);
            conf.setSecondDelay(1200);
            conf.setThirdDelay(4000);
        });
    }

    private void configureIndexHtml(IndexHtmlResponse response) {
        Document document = response.getDocument();
        Element html = document.selectFirst("html");
        if (html != null) {
            html.attr("lang", "id");
        }

        String rawPath = response.getVaadinRequest() != null && response.getVaadinRequest().getPathInfo() != null
                ? response.getVaadinRequest().getPathInfo()
                : "/";
        String normalizedPath = normalizePath(rawPath);
        RouteMeta meta = ROUTE_META.getOrDefault(normalizedPath, new RouteMeta(DEFAULT_TITLE, DEFAULT_DESCRIPTION));

        Element head = document.head();
        Element titleEl = head.selectFirst("title");
        if (titleEl == null) {
            head.appendElement("title").text(meta.title());
        } else {
            titleEl.text(meta.title());
        }
        Element descEl = head.selectFirst("meta[name=description]");
        if (descEl == null) {
            head.appendElement("meta")
                    .attr("name", "description")
                    .attr("content", meta.description());
        } else {
            descEl.attr("content", meta.description());
        }
        if (head.selectFirst("meta[name=theme-color]") == null) {
            head.appendElement("meta")
                    .attr("name", "theme-color")
                    .attr("content", "#0F766E");
        }
        if (head.selectFirst("link[rel=icon]") == null) {
            head.appendElement("link")
                    .attr("rel", "icon")
                    .attr("href", "/icons/favicon.svg")
                    .attr("type", "image/svg+xml");
        }

        // Hapus elemen Copilot/DevTools agar tidak membebani main-thread & CLS
        document.select("vaadin-dev-tools, copilot-main").remove();
        document.select("link[href*=copilot], link[href*=early-project-state], link[href*=section-panel-ui-state], link[href*=track-active-mode-event], script[src*=copilot]").remove();
        for (Element inlineScript : head.select("script:not([src])")) {
            String scriptData = inlineScript.data();
            if (scriptData.contains("devToolsConf") && scriptData.contains("\"enable\":true")) {
                inlineScript.empty();
                inlineScript.appendChild(new DataNode(scriptData.replace("\"enable\":true", "\"enable\":false")));
            }
        }

        // Hilangkan render-blocking CSS & JS di <head>
        for (Element link : head.select("link[rel=stylesheet]")) {
            String href = link.attr("href");
            if (href.contains("styles.css")) {
                link.remove();
            } else if (href.contains("lumo.css")) {
                link.attr("media", "print");
                link.attr("onload", "this.media='all'");
                Element noscript = new Element("noscript");
                noscript.appendElement("link")
                        .attr("rel", "stylesheet")
                        .attr("href", href);
                head.appendChild(noscript);
            }
        }

        for (Element script : document.select("script[src]")) {
            String type = script.attr("type");
            if (!"module".equalsIgnoreCase(type)) {
                script.attr("defer", "");
            }
        }

        if (!INLINE_CUSTOM_CSS.isEmpty() && head.selectFirst("#app-custom-styles") == null) {
            Element customStyle = new Element("style")
                    .attr("id", "app-custom-styles")
                    .appendChild(new DataNode(INLINE_CUSTOM_CSS));
            head.appendChild(customStyle);
        }

        Element criticalStyle = new Element("style").attr("id", "app-critical-shell").appendChild(new DataNode(
                "html,body{margin:0;padding:0;background:#F6F8F7;font-family:system-ui,-apple-system,\"Segoe UI\",Roboto,sans-serif;}"
                        + "#app-fcp-shell{position:fixed;inset:0;display:flex;align-items:center;justify-content:center;background:#F6F8F7;z-index:0;pointer-events:none;contain:layout paint style;}"
                        + "#app-fcp-card{width:420px;max-width:92vw;min-height:340px;background:#FFFFFF;border:1px solid #E2E8F0;border-radius:12px;padding:28px 24px;box-sizing:border-box;display:flex;flex-direction:column;gap:12px;}"
                        + "#app-fcp-title{color:#0F172A;margin:0;font-size:1.35rem;font-weight:700;line-height:1.3;}"
                        + ".app-fcp-field{height:52px;border-radius:8px;background:#F8FAFC;border:1px solid #E2E8F0;}"
                        + ".app-fcp-btn{height:44px;margin-top:4px;border-radius:8px;background:#0F766E;color:#FFFFFF;display:flex;align-items:center;justify-content:center;font-weight:600;font-size:0.95rem;}"
                        + "#app-fcp-sub{color:#475569;margin:0;font-size:0.9rem;line-height:1.4;}"
                        + "#outlet{position:relative;z-index:1;min-height:100vh;}"
        ));
        head.appendChild(criticalStyle);

        Element body = document.body();
        Element outlet = body.selectFirst("#outlet");
        if (outlet != null) {
            outlet.removeAttr("role");
            outlet.removeAttr("aria-label");
        }
        if (body.selectFirst("#app-status-landmark") == null) {
            Element statusLandmark = new Element("div")
                    .attr("id", "app-status-landmark")
                    .attr("role", "region")
                    .attr("aria-label", "Status koneksi aplikasi")
                    .attr("style", "position:fixed;inset:0 auto auto 0;width:100%;height:0;z-index:999999;pointer-events:none;");
            body.prependChild(statusLandmark);
        }
        if (body.selectFirst("#app-fcp-shell") == null) {
            Element shell = new Element("div")
                    .attr("id", "app-fcp-shell")
                    .attr("role", "main")
                    .attr("aria-label", "Memuat Aplikasi PilahPintar");
            Element card = shell.appendElement("div").attr("id", "app-fcp-card");
            card.appendElement("h1").attr("id", "app-fcp-title").text(meta.title());
            card.appendElement("div").attr("class", "app-fcp-field");
            card.appendElement("div").attr("class", "app-fcp-field");
            card.appendElement("div").attr("class", "app-fcp-btn").text("Memuat...");
            card.appendElement("p").attr("id", "app-fcp-sub").text(meta.description());
            body.prependChild(shell);
        }
        Element a11yScript = new Element("script").attr("type", "text/javascript").appendChild(new DataNode(
                "(function(){"
                        + "function ensureStatusLandmark(){"
                        + "var region=document.getElementById('app-status-landmark');"
                        + "if(!region&&document.body){"
                        + "region=document.createElement('div');"
                        + "region.id='app-status-landmark';"
                        + "region.setAttribute('role','region');"
                        + "region.setAttribute('aria-label','Status koneksi aplikasi');"
                        + "region.style.cssText='position:fixed;inset:0 auto auto 0;width:100%;height:0;z-index:999999;pointer-events:none;';"
                        + "document.body.insertBefore(region,document.body.firstChild);"
                        + "}"
                        + "return region;"
                        + "}"
                        + "function syncLandmarks(){"
                        + "var docEl=document.documentElement;"
                        + "if(docEl&&docEl.getAttribute('lang')!=='id'){docEl.setAttribute('lang','id');}"
                        + "if(!document.title||!document.title.trim()){document.title='" + DEFAULT_TITLE + "';}"
                        + "var outlet=document.getElementById('outlet');"
                        + "var fcpShell=document.getElementById('app-fcp-shell');"
                        + "if(outlet){"
                        + "if(outlet.hasAttribute('role')){outlet.removeAttribute('role');}"
                        + "if(outlet.hasAttribute('aria-label')){outlet.removeAttribute('aria-label');}"
                        + "var innerMain=outlet.querySelector('main, [role=\"main\"]');"
                        + "if(fcpShell&&fcpShell.parentNode&&(innerMain||outlet.querySelector('h1'))){"
                        + "fcpShell.parentNode.removeChild(fcpShell);"
                        + "fcpShell=null;"
                        + "}"
                        + "if(innerMain&&!fcpShell){"
                        + "var srH1=document.getElementById('app-sr-h1');"
                        + "var hasH1=outlet.querySelector('h1');"
                        + "if(hasH1&&srH1&&hasH1!==srH1){srH1.parentNode.removeChild(srH1);}"
                        + "else if(!hasH1&&!srH1){"
                        + "var h=document.createElement('h1');"
                        + "h.id='app-sr-h1';"
                        + "h.style.cssText='position:absolute;width:1px;height:1px;padding:0;margin:-1px;overflow:hidden;clip:rect(0,0,0,0);white-space:nowrap;border:0;';"
                        + "h.textContent='PilahPintar - Klasifikasi Sampah Berbasis AI';"
                        + "innerMain.insertBefore(h,innerMain.firstChild);"
                        + "}"
                        + "}"
                        + "}"
                        + "var region=ensureStatusLandmark();"
                        + "var conn=document.querySelectorAll('vaadin-connection-indicator');"
                        + "for(var i=0;i<conn.length;i++){"
                        + "var ci=conn[i];"
                        + "if(ci.getAttribute('role')==='status'){ci.removeAttribute('role');}"
                        + "if(region&&ci.parentNode!==region){region.appendChild(ci);}"
                        + "var bars=ci.getElementsByClassName('v-loading-indicator');"
                        + "for(var b=0;b<bars.length;b++){bars[b].setAttribute('aria-hidden','true');}"
                        + "}"
                        + "}"
                        + "function patchAvatars(){"
                        + "var avatars=document.getElementsByTagName('vaadin-avatar');"
                        + "for(var k=0;k<avatars.length;k++){"
                        + "var sr=avatars[k].shadowRoot;"
                        + "if(sr){"
                        + "var aimg=sr.querySelector('img');"
                        + "if(aimg&&!aimg.hasAttribute('decoding')){"
                        + "aimg.setAttribute('width','36');aimg.setAttribute('height','36');aimg.setAttribute('decoding','async');"
                        + "}"
                        + "}"
                        + "}"
                        + "}"
                        + "syncLandmarks();"
                        + "var timer=0;"
                        + "var outlet=document.getElementById('outlet');"
                        + "var outletObs=null;"
                        + "function onMutate(){"
                        + "var shell=document.getElementById('app-fcp-shell');"
                        + "if(shell){syncLandmarks();if(!document.getElementById('app-fcp-shell')&&outletObs){outletObs.disconnect();}}"
                        + "if(!timer){timer=setTimeout(function(){timer=0;syncLandmarks();patchAvatars();},60);}"
                        + "}"
                        + "if(outlet&&document.getElementById('app-fcp-shell')){"
                        + "outletObs=new MutationObserver(onMutate);"
                        + "outletObs.observe(outlet,{childList:true,subtree:true});"
                        + "}"
                        + "if(document.body){new MutationObserver(onMutate).observe(document.body,{childList:true,subtree:false});}"
                        + "})();"
        ));
        body.appendChild(a11yScript);
    }

    private static String normalizePath(String pathInfo) {
        if (pathInfo == null || pathInfo.isBlank() || "/".equals(pathInfo)) {
            return "/";
        }
        return pathInfo.startsWith("/") ? pathInfo : "/" + pathInfo;
    }

    private record RouteMeta(String title, String description) {
    }
}
