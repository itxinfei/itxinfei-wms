package com.itxinfei.wms.pda;

import android.content.Context;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 把 APK 内置的 assets/www 以 http://127.0.0.1:<port>/ 提供出来。
 *
 * <p>WebView 直接加载 file:// 会因 ES Module 的 origin=null 限制而白屏，所以这里起一个
 * 只监听回环地址的极简 HTTP 服务。仅支持 GET/HEAD，且路径固定落在 assets/www 内。</p>
 */
final class LocalServer {

    private static final Map<String, String> MIME = new HashMap<>();

    static {
        MIME.put("html", "text/html; charset=utf-8");
        MIME.put("js", "text/javascript; charset=utf-8");
        MIME.put("mjs", "text/javascript; charset=utf-8");
        MIME.put("css", "text/css; charset=utf-8");
        MIME.put("json", "application/json; charset=utf-8");
        MIME.put("png", "image/png");
        MIME.put("jpg", "image/jpeg");
        MIME.put("jpeg", "image/jpeg");
        MIME.put("gif", "image/gif");
        MIME.put("svg", "image/svg+xml");
        MIME.put("ico", "image/x-icon");
        MIME.put("woff", "font/woff");
        MIME.put("woff2", "font/woff2");
        MIME.put("ttf", "font/ttf");
        MIME.put("map", "application/json; charset=utf-8");
        MIME.put("txt", "text/plain; charset=utf-8");
    }

    private final Context context;
    private final int requestedPort;
    private volatile boolean running;
    private ServerSocket serverSocket;
    private Thread acceptThread;

    LocalServer(Context context, int requestedPort) {
        this.context = context.getApplicationContext();
        this.requestedPort = requestedPort;
    }

    int getPort() {
        return serverSocket == null ? 0 : serverSocket.getLocalPort();
    }

    void start() throws IOException {
        serverSocket = new ServerSocket(requestedPort, 16, InetAddress.getByName("127.0.0.1"));
        running = true;
        acceptThread = new Thread(() -> {
            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    Thread worker = new Thread(() -> handle(socket));
                    worker.setDaemon(true);
                    worker.start();
                } catch (IOException ignored) {
                    if (running) {
                        // accept 在 close 时抛异常，属正常退出路径。
                    }
                }
            }
        }, "wms-asset-server");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    void stop() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        serverSocket = null;
    }

    private void handle(Socket socket) {
        try (Socket s = socket) {
            s.setSoTimeout(15000);
            InputStream in = new BufferedInputStream(s.getInputStream());
            String requestLine = readLine(in);
            if (requestLine == null || requestLine.isEmpty()) {
                return;
            }
            String[] parts = requestLine.split(" ");
            if (parts.length < 2) {
                writeText(s, 400, "Bad Request");
                return;
            }
            String method = parts[0];
            if (!"GET".equals(method) && !"HEAD".equals(method)) {
                writeText(s, 405, "Method Not Allowed");
                return;
            }
            // 读完请求头，避免某些 WebView 因连接未消费而阻塞。
            String line;
            do {
                line = readLine(in);
            } while (line != null && !line.isEmpty());

            String rawPath = parts[1];
            int query = rawPath.indexOf('?');
            if (query >= 0) {
                rawPath = rawPath.substring(0, query);
            }
            String path = URLDecoder.decode(rawPath, StandardCharsets.UTF_8.name());
            if (path.equals("/")) {
                path = "/index.html";
            }
            if (path.contains("..") || !path.startsWith("/")) {
                writeText(s, 403, "Forbidden");
                return;
            }

            String assetPath = "www" + path;
            byte[] body;
            try {
                body = readAsset(assetPath);
            } catch (IOException notFound) {
                // H5 hash 路由不会走到这里；仍然给一个 404，避免浏览器把目录当文件。
                writeText(s, 404, "Not Found");
                return;
            }

            String mime = mimeOf(path);
            OutputStream out = s.getOutputStream();
            String head = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: " + mime + "\r\n"
                    + "Content-Length: " + body.length + "\r\n"
                    + "Cache-Control: no-cache\r\n"
                    + "Connection: close\r\n\r\n";
            out.write(head.getBytes(StandardCharsets.UTF_8));
            if ("GET".equals(method)) {
                out.write(body);
            }
            out.flush();
        } catch (Exception ignored) {
            // 单个请求失败不应影响后续页面加载。
        }
    }

    private byte[] readAsset(String path) throws IOException {
        try (InputStream input = context.getAssets().open(path);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }

    private static String mimeOf(String path) {
        int dot = path.lastIndexOf('.');
        if (dot < 0 || dot == path.length() - 1) {
            return "application/octet-stream";
        }
        String ext = path.substring(dot + 1).toLowerCase(Locale.ROOT);
        String mime = MIME.get(ext);
        return mime == null ? "application/octet-stream" : mime;
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') {
                break;
            }
            if (c != '\r') {
                out.write(c);
            }
            if (out.size() > 8192) {
                break;
            }
        }
        if (c == -1 && out.size() == 0) {
            return null;
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static void writeText(Socket socket, int code, String text) throws IOException {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        OutputStream out = socket.getOutputStream();
        out.write(("HTTP/1.1 " + code + " " + text + "\r\n"
                + "Content-Type: text/plain; charset=utf-8\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Connection: close\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(body);
        out.flush();
    }
}
