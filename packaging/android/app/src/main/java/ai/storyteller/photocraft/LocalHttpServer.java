package ai.storyteller.photocraft;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LocalHttpServer {
    private static final String TAG = "LocalHttpServer";
    private final AssetManager assetManager;
    private ServerSocket serverSocket;
    private ExecutorService threadPool;
    private volatile boolean isRunning = false;
    private int port = -1;

    public LocalHttpServer(AssetManager assetManager) {
        this.assetManager = assetManager;
    }

    public static final int PREFERRED_PORT = 8990;

    public synchronized int start() throws IOException {
        if (isRunning) {
            return port;
        }
        InetAddress bindAddr = InetAddress.getByName("127.0.0.1");
        try {
            // Attempt to bind to fixed preferred port first to maintain stable web origin for localStorage
            serverSocket = new ServerSocket(PREFERRED_PORT, 50, bindAddr);
        } catch (IOException e) {
            Log.w(TAG, "Preferred port " + PREFERRED_PORT + " in use or unavailable, falling back to random port", e);
            serverSocket = new ServerSocket(0, 50, bindAddr);
        }
        serverSocket.setReceiveBufferSize(64 * 1024);
        port = serverSocket.getLocalPort();
        isRunning = true;
        threadPool = Executors.newCachedThreadPool();

        threadPool.execute(() -> {
            while (isRunning) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    clientSocket.setTcpNoDelay(true);
                    clientSocket.setSendBufferSize(256 * 1024);
                    threadPool.execute(() -> handleClient(clientSocket));
                } catch (IOException e) {
                    if (!isRunning) {
                        break;
                    }
                    Log.e(TAG, "Error accepting client connection", e);
                }
            }
        });

        Log.i(TAG, "Local HTTP server started on 127.0.0.1:" + port);
        return port;
    }

    public synchronized void stop() {
        isRunning = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {}
            serverSocket = null;
        }
        if (threadPool != null) {
            threadPool.shutdownNow();
            threadPool = null;
        }
        port = -1;
        Log.i(TAG, "Local HTTP server stopped");
    }

    public int getPort() {
        return port;
    }

    private void handleClient(Socket socket) {
        try (
            InputStream in = new BufferedInputStream(socket.getInputStream(), 16384);
            OutputStream out = socket.getOutputStream()
        ) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.US_ASCII), 4096);
            String requestLine = reader.readLine();
            if (requestLine == null || requestLine.isEmpty()) {
                return;
            }

            String[] parts = requestLine.split("\\s+");
            if (parts.length < 2) {
                return;
            }

            String method = parts[0].toUpperCase();
            String uri = parts[1];

            // Consume remaining headers
            String header;
            while ((header = reader.readLine()) != null && !header.isEmpty()) {
                // Header consumption
            }

            if ("OPTIONS".equals(method)) {
                sendOptionsResponse(out);
                out.flush();
                return;
            }

            if (!"GET".equals(method) && !"HEAD".equals(method)) {
                sendErrorResponse(out, 405, "Method Not Allowed");
                out.flush();
                return;
            }

            // Strip query & hash
            int qIdx = uri.indexOf('?');
            if (qIdx != -1) uri = uri.substring(0, qIdx);
            int hIdx = uri.indexOf('#');
            if (hIdx != -1) uri = uri.substring(0, hIdx);

            String decodedPath = URLDecoder.decode(uri, "UTF-8");
            while (decodedPath.startsWith("/")) {
                decodedPath = decodedPath.substring(1);
            }
            if (decodedPath.isEmpty()) {
                decodedPath = "index.html";
            }

            // Path traversal guard
            if (decodedPath.contains("..")) {
                sendErrorResponse(out, 403, "Forbidden");
                out.flush();
                return;
            }

            String assetPath = "web/" + decodedPath;
            serveAsset(out, assetPath, method);
            out.flush();
        } catch (IOException e) {
            // Socket errors are normal when browser closes connection
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }

    private void serveAsset(OutputStream out, String assetPath, String method) throws IOException {
        InputStream stream = null;
        long length = -1;

        try {
            AssetFileDescriptor afd = assetManager.openFd(assetPath);
            length = afd.getLength();
            afd.close();
        } catch (Exception ignored) {}

        try {
            stream = assetManager.open(assetPath);
        } catch (IOException notFound) {
            sendErrorResponse(out, 404, "Not Found");
            return;
        }

        try {
            String mime = getMimeType(assetPath);
            String encoding = getEncoding(assetPath);
            String contentType = (encoding != null) ? (mime + "; charset=" + encoding) : mime;

            StringBuilder headers = new StringBuilder(256);
            headers.append("HTTP/1.1 200 OK\r\n");
            headers.append("Content-Type: ").append(contentType).append("\r\n");
            if (length >= 0) {
                headers.append("Content-Length: ").append(length).append("\r\n");
            }
            headers.append("Access-Control-Allow-Origin: *\r\n");
            headers.append("Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n");
            headers.append("Access-Control-Allow-Headers: *\r\n");
            headers.append("Cross-Origin-Opener-Policy: same-origin\r\n");
            headers.append("Cross-Origin-Embedder-Policy: require-corp\r\n");
            headers.append("Cache-Control: no-cache, no-store, must-revalidate\r\n");
            headers.append("Connection: close\r\n\r\n");

            out.write(headers.toString().getBytes(StandardCharsets.US_ASCII));

            if (!"HEAD".equals(method)) {
                byte[] buf = new byte[131072]; // 128 KB buffer for fast transfer
                int len;
                while ((len = stream.read(buf)) != -1) {
                    out.write(buf, 0, len);
                }
            }
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException ignored) {}
            }
        }
    }

    private void sendOptionsResponse(OutputStream out) throws IOException {
        String res = "HTTP/1.1 204 No Content\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: *\r\n" +
                "Connection: close\r\n\r\n";
        out.write(res.getBytes(StandardCharsets.US_ASCII));
    }

    private void sendErrorResponse(OutputStream out, int code, String msg) throws IOException {
        byte[] body = (code + " " + msg).getBytes(StandardCharsets.UTF_8);
        String res = "HTTP/1.1 " + code + " " + msg + "\r\n" +
                "Content-Type: text/plain; charset=utf-8\r\n" +
                "Content-Length: " + body.length + "\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Connection: close\r\n\r\n";
        out.write(res.getBytes(StandardCharsets.US_ASCII));
        out.write(body);
    }

    public static String getMimeType(String path) {
        String lower = path.toLowerCase();
        if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html";
        if (lower.endsWith(".js") || lower.endsWith(".mjs")) return "application/javascript";
        if (lower.endsWith(".wasm")) return "application/wasm";
        if (lower.endsWith(".css")) return "text/css";
        if (lower.endsWith(".json")) return "application/json";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".txt")) return "text/plain";
        if (lower.endsWith(".ttf")) return "font/ttf";
        if (lower.endsWith(".otf")) return "font/otf";
        if (lower.endsWith(".woff")) return "font/woff";
        if (lower.endsWith(".woff2")) return "font/woff2";
        return "application/octet-stream";
    }

    public static String getEncoding(String path) {
        String lower = path.toLowerCase();
        if (lower.endsWith(".html") || lower.endsWith(".htm")
                || lower.endsWith(".js") || lower.endsWith(".mjs")
                || lower.endsWith(".css") || lower.endsWith(".json")
                || lower.endsWith(".txt") || lower.endsWith(".svg")) {
            return "utf-8";
        }
        return null;
    }
}
