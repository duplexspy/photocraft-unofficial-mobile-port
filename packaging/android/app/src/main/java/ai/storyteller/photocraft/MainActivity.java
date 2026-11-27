package ai.storyteller.photocraft;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.MimeTypeMap;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String TAG = "PhotoCraftApp";
    private static final int FILE_CHOOSER_REQUEST_CODE = 2001;

    private WebView webView;
    private LocalHttpServer server;
    private ValueCallback<Uri[]> filePathCallback;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    @Override
    @SuppressLint("SetJavaScriptEnabled")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Immersive full-screen
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        View decorView = getWindow().getDecorView();
        int uiOptions = View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        decorView.setSystemUiVisibility(uiOptions);

        FrameLayout rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(0xFF262626);
        setContentView(rootLayout);

        // Adjust padding for system navigation bars so bottom UI elements never overlap
        rootLayout.setOnApplyWindowInsetsListener((v, insets) -> {
            int bottomInset = 0;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets navInsets = insets.getInsets(
                    WindowInsets.Type.navigationBars() | WindowInsets.Type.displayCutout()
                );
                bottomInset = navInsets.bottom;
            } else {
                bottomInset = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(0, 0, 0, bottomInset);
            return insets;
        });

        webView = new WebView(this);
        webView.setBackgroundColor(0xFF262626);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);

        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void openDpiSettings() {
                runOnUiThread(() -> {
                    if (webView != null) {
                        webView.evaluateJavascript("window.openDpiModal && window.openDpiModal();", null);
                    }
                });
            }

            @JavascriptInterface
            public void saveBlobData(String base64Data, String filename, String mimetype) {
                ioExecutor.execute(() -> saveExportedBytes(base64Data, filename, mimetype));
            }

            @JavascriptInterface
            public String getSavedDpiScale() {
                android.content.SharedPreferences prefs = getSharedPreferences("photocraft_prefs", MODE_PRIVATE);
                return prefs.getString("dpi_scale", "");
            }

            @JavascriptInterface
            public void saveDpiScale(String scale) {
                android.content.SharedPreferences prefs = getSharedPreferences("photocraft_prefs", MODE_PRIVATE);
                prefs.edit().putString("dpi_scale", scale).apply();
            }

            @JavascriptInterface
            public String getSavedBottomOffset() {
                android.content.SharedPreferences prefs = getSharedPreferences("photocraft_prefs", MODE_PRIVATE);
                return prefs.getString("bottom_offset", "");
            }

            @JavascriptInterface
            public void saveBottomOffset(String offset) {
                android.content.SharedPreferences prefs = getSharedPreferences("photocraft_prefs", MODE_PRIVATE);
                prefs.edit().putString("bottom_offset", offset).apply();
            }
        }, "AndroidBridge");

        rootLayout.addView(webView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ));

        configureWebViewSettings();
        configureWebViewClients();

        // Start LocalHttpServer and load PhotoCraft WebGL
        try {
            server = new LocalHttpServer(getAssets());
            int port = server.start();
            String startUrl = "http://127.0.0.1:" + port + "/?webgl";
            Log.i(TAG, "Loading PhotoCraft from: " + startUrl);
            webView.clearCache(true);
            webView.loadUrl(startUrl);
        } catch (IOException e) {
            Log.e(TAG, "Failed to start local HTTP server", e);
            Toast.makeText(this, "Failed to start local web server: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void configureWebViewSettings() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setDisplayZoomControls(false);
        settings.setBuiltInZoomControls(false);
        settings.setSupportZoom(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(false);
        }
    }

    private void configureWebViewClients() {
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage msg) {
                Log.d(TAG, "[JS " + msg.messageLevel() + "] " + msg.message()
                        + " (" + msg.sourceId() + ":" + msg.lineNumber() + ")");
                return true;
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                request.grant(request.getResources());
            }

            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                    filePathCallback = null;
                }
                filePathCallback = callback;

                // Priority 1: Gallery picker with full visual photo previews and thumbnails
                Intent galleryIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                galleryIntent.setType("image/*");
                galleryIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);

                // Priority 2: Generic GET_CONTENT for file managers / all formats
                Intent getContentIntent = new Intent(Intent.ACTION_GET_CONTENT);
                getContentIntent.addCategory(Intent.CATEGORY_OPENABLE);
                getContentIntent.setType("image/*");
                getContentIntent.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {
                    "image/*",
                    "application/octet-stream",
                    "*/*"
                });
                getContentIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);

                // Chooser: lets user pick Gallery (photo grid previews) or Files
                Intent chooser = Intent.createChooser(galleryIntent, "Select Photo (Gallery Previews)");
                chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[] { getContentIntent });
                chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                try {
                    startActivityForResult(chooser, FILE_CHOOSER_REQUEST_CODE);
                } catch (Exception e) {
                    Log.e(TAG, "Failed to start chooser intent", e);
                    try {
                        startActivityForResult(getContentIntent, FILE_CHOOSER_REQUEST_CODE);
                    } catch (Exception e2) {
                        Log.e(TAG, "Fallback file chooser failed", e2);
                        if (filePathCallback != null) {
                            filePathCallback.onReceiveValue(null);
                            filePathCallback = null;
                        }
                        return false;
                    }
                }
                return true;
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                Log.i(TAG, "PhotoCraft page finished loading: " + url);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                Log.e(TAG, "WebView error: " + error.getDescription() + " url: " + request.getUrl());
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if ("127.0.0.1".equals(host) || "localhost".equals(host)) {
                    String path = uri.getPath();
                    if (path == null || path.isEmpty() || "/".equals(path)) {
                        path = "/index.html";
                    }
                    while (path.startsWith("/")) {
                        path = path.substring(1);
                    }
                    try {
                        String assetPath = "web/" + path;
                        InputStream is = getAssets().open(assetPath);
                        String mime = LocalHttpServer.getMimeType(assetPath);
                        String encoding = LocalHttpServer.getEncoding(assetPath);
                        Map<String, String> headers = new HashMap<>();
                        headers.put("Access-Control-Allow-Origin", "*");
                        headers.put("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS");
                        headers.put("Access-Control-Allow-Headers", "*");
                        headers.put("Cross-Origin-Opener-Policy", "same-origin");
                        headers.put("Cross-Origin-Embedder-Policy", "require-corp");
                        headers.put("Cache-Control", "no-cache, no-store, must-revalidate");
                        return new WebResourceResponse(mime, encoding, 200, "OK", headers, is);
                    } catch (IOException e) {
                        return null;
                    }
                }
                return super.shouldInterceptRequest(view, request);
            }
        });

        webView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) -> {
            try {
                if (url.startsWith("data:")) {
                    saveDataUrl(url, mimetype);
                } else if (url.startsWith("blob:")) {
                    saveBlobUrl(url, mimetype);
                } else {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setData(Uri.parse(url));
                    startActivity(intent);
                }
            } catch (Exception e) {
                Log.e(TAG, "Download error", e);
                Toast.makeText(this, "Download: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveBlobUrl(String blobUrl, String mimetype) {
        String js = "(async function() {" +
                "  try {" +
                "    const res = await fetch('" + blobUrl + "');" +
                "    const blob = await res.blob();" +
                "    let filename = window._lastDownloadFilename || ('export_' + Date.now());" +
                "    const reader = new FileReader();" +
                "    reader.onloadend = function() {" +
                "      const b64 = reader.result.split(',')[1];" +
                "      window.AndroidBridge && window.AndroidBridge.saveBlobData(b64, filename, blob.type || '" + (mimetype != null ? mimetype : "") + "');" +
                "    };" +
                "    reader.readAsDataURL(blob);" +
                "  } catch(e) {" +
                "    console.error('Failed to convert blob URL:', e);" +
                "  }" +
                "})();";
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript(js, null);
            }
        });
    }

    private void saveDataUrl(String dataUrl, String mimetype) {
        ioExecutor.execute(() -> {
            try {
                int comma = dataUrl.indexOf(',');
                if (comma == -1) return;
                String header = dataUrl.substring(0, comma);
                String data = dataUrl.substring(comma + 1);
                byte[] bytes = header.contains(";base64") ?
                        Base64.decode(data, Base64.DEFAULT) :
                        Uri.decode(data).getBytes();

                String resolvedMime = mimetype;
                if ((resolvedMime == null || resolvedMime.isEmpty() || "application/octet-stream".equals(resolvedMime)) && header.startsWith("data:")) {
                    int semi = header.indexOf(';');
                    if (semi != -1) {
                        resolvedMime = header.substring(5, semi);
                    }
                }
                saveBytesToDownloads(bytes, "photocraft_export_" + System.currentTimeMillis(), resolvedMime);
            } catch (Exception e) {
                Log.e(TAG, "Failed to save data URL", e);
            }
        });
    }

    private void saveExportedBytes(String base64Data, String filename, String mimetype) {
        try {
            byte[] bytes = Base64.decode(base64Data, Base64.DEFAULT);
            saveBytesToDownloads(bytes, filename, mimetype);
        } catch (Exception e) {
            Log.e(TAG, "Failed to save exported bytes", e);
        }
    }

    private void saveBytesToDownloads(byte[] bytes, String baseName, String mimetype) {
        try {
            String ext = "";
            String resolvedMime = mimetype != null ? mimetype.toLowerCase() : "";

            // Check magic bytes of the file content
            if (bytes != null && bytes.length >= 4) {
                // Photoshop PSD / PSB: '8BPS' (0x38 0x42 0x50 0x53)
                if (bytes[0] == 0x38 && bytes[1] == 0x42 && bytes[2] == 0x50 && bytes[3] == 0x53) {
                    ext = ".psd";
                    resolvedMime = "image/vnd.adobe.photoshop";
                }
                // PNG: 0x89 0x50 0x4E 0x47
                else if (bytes[0] == (byte) 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
                    ext = ".png";
                    resolvedMime = "image/png";
                }
                // JPEG: 0xFF 0xD8 0xFF
                else if (bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xD8 && bytes[2] == (byte) 0xFF) {
                    ext = ".jpg";
                    resolvedMime = "image/jpeg";
                }
                // GIF: 'GIF8'
                else if (bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8') {
                    ext = ".gif";
                    resolvedMime = "image/gif";
                }
                // WebP: RIFF....WEBP
                else if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F' &&
                         bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
                    ext = ".webp";
                    resolvedMime = "image/webp";
                }
            }

            // If magic bytes didn't determine, check original baseName extension
            if (ext.isEmpty()) {
                int lastDot = baseName.lastIndexOf('.');
                if (lastDot != -1 && lastDot < baseName.length() - 1) {
                    String existingExt = baseName.substring(lastDot).toLowerCase();
                    if (existingExt.equals(".psd") || existingExt.equals(".png") ||
                        existingExt.equals(".jpg") || existingExt.equals(".jpeg") ||
                        existingExt.equals(".webp") || existingExt.equals(".gif") ||
                        existingExt.equals(".svg") || existingExt.equals(".tiff") || existingExt.equals(".tif")) {
                        ext = existingExt;
                        if (ext.equals(".psd")) resolvedMime = "image/vnd.adobe.photoshop";
                        else if (ext.equals(".jpg") || ext.equals(".jpeg")) resolvedMime = "image/jpeg";
                        else if (ext.equals(".webp")) resolvedMime = "image/webp";
                        else if (ext.equals(".png")) resolvedMime = "image/png";
                        else if (ext.equals(".gif")) resolvedMime = "image/gif";
                    }
                }
            }

            // Fallback from MIME type if still unknown
            if (ext.isEmpty()) {
                if (resolvedMime.contains("photoshop") || resolvedMime.contains("psd")) {
                    ext = ".psd";
                    resolvedMime = "image/vnd.adobe.photoshop";
                } else if (resolvedMime.contains("jpeg") || resolvedMime.contains("jpg")) {
                    ext = ".jpg";
                    resolvedMime = "image/jpeg";
                } else if (resolvedMime.contains("webp")) {
                    ext = ".webp";
                    resolvedMime = "image/webp";
                } else if (resolvedMime.contains("gif")) {
                    ext = ".gif";
                    resolvedMime = "image/gif";
                } else {
                    ext = ".png";
                    resolvedMime = "image/png";
                }
            }

            String filename = baseName.endsWith(ext) ? baseName : (baseName + ext);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, filename);
                values.put(MediaStore.Downloads.MIME_TYPE, resolvedMime);
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                values.put(MediaStore.Downloads.IS_PENDING, 1);

                ContentResolver resolver = getContentResolver();
                Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (OutputStream os = resolver.openOutputStream(uri)) {
                        if (os != null) {
                            os.write(bytes);
                        }
                    }
                    values.clear();
                    values.put(MediaStore.Downloads.IS_PENDING, 0);
                    resolver.update(uri, values, null, null);

                    runOnUiThread(() -> Toast.makeText(this, "Saved to Downloads: " + filename, Toast.LENGTH_LONG).show());
                }
            } else {
                File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (!downloadsDir.exists()) downloadsDir.mkdirs();
                File dest = new File(downloadsDir, filename);
                try (FileOutputStream fos = new FileOutputStream(dest)) {
                    fos.write(bytes);
                }
                runOnUiThread(() -> Toast.makeText(this, "Saved to Downloads: " + dest.getName(), Toast.LENGTH_LONG).show());
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to write file to Downloads", e);
            runOnUiThread(() -> Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST_CODE) {
            if (filePathCallback == null) {
                return;
            }

            if (resultCode != Activity.RESULT_OK || data == null) {
                filePathCallback.onReceiveValue(null);
                filePathCallback = null;
                return;
            }

            Uri[] rawUris = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            if (rawUris == null || rawUris.length == 0) {
                if (data.getData() != null) {
                    rawUris = new Uri[]{data.getData()};
                } else if (data.getClipData() != null) {
                    ClipData clip = data.getClipData();
                    rawUris = new Uri[clip.getItemCount()];
                    for (int i = 0; i < clip.getItemCount(); i++) {
                        rawUris[i] = clip.getItemAt(i).getUri();
                    }
                }
            }

            if (rawUris == null || rawUris.length == 0) {
                filePathCallback.onReceiveValue(null);
                filePathCallback = null;
                return;
            }

            final Uri[] urisToProcess = rawUris;
            final ValueCallback<Uri[]> callback = filePathCallback;
            filePathCallback = null;

            ioExecutor.execute(() -> {
                File cacheDir = new File(getCacheDir(), "picked_files");
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs();
                } else {
                    // Clean up files older than 24 hours
                    long cutoff = System.currentTimeMillis() - 24 * 3600 * 1000L;
                    File[] oldFiles = cacheDir.listFiles();
                    if (oldFiles != null) {
                        for (File oldFile : oldFiles) {
                            if (oldFile.lastModified() < cutoff) {
                                oldFile.delete();
                            }
                        }
                    }
                }

                Uri[] finalUris = new Uri[urisToProcess.length];
                for (int i = 0; i < urisToProcess.length; i++) {
                    Uri srcUri = urisToProcess[i];
                    try {
                        String displayName = queryFileName(srcUri);
                        if (displayName == null || displayName.isEmpty()) {
                            displayName = "image_" + System.currentTimeMillis() + "_" + i + ".jpg";
                        }
                        displayName = displayName.replaceAll("[^a-zA-Z0-9._-]", "_");
                        if (!displayName.contains(".")) {
                            displayName += ".jpg";
                        }

                        File destFile = new File(cacheDir, displayName);
                        if (destFile.exists()) {
                            destFile = new File(cacheDir, System.currentTimeMillis() + "_" + displayName);
                        }

                        try (InputStream in = getContentResolver().openInputStream(srcUri);
                             FileOutputStream out = new FileOutputStream(destFile)) {
                            if (in != null) {
                                byte[] buffer = new byte[65536];
                                int len;
                                while ((len = in.read(buffer)) != -1) {
                                    out.write(buffer, 0, len);
                                }
                            }
                        }

                        if (destFile.exists() && destFile.length() > 0) {
                            Uri contentUri = Uri.parse("content://" + CacheFileProvider.AUTHORITY + "/picked_files/" + Uri.encode(destFile.getName()));
                            grantUriPermission(getPackageName(), contentUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            finalUris[i] = contentUri;
                        } else {
                            finalUris[i] = srcUri;
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error caching picked file: " + srcUri, e);
                        finalUris[i] = srcUri;
                    }
                }

                runOnUiThread(() -> callback.onReceiveValue(finalUris));
            });
        }
    }

    private String queryFileName(Uri uri) {
        String result = null;
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (col != -1) {
                        result = cursor.getString(col);
                    }
                }
            } catch (Exception ignored) {}
        }
        if (result == null || result.isEmpty()) {
            String path = uri.getPath();
            if (path != null) {
                int lastSlash = path.lastIndexOf('/');
                if (lastSlash != -1) {
                    result = path.substring(lastSlash + 1);
                } else {
                    result = path;
                }
            }
        }
        if (result != null && !result.contains(".")) {
            try {
                String mime = getContentResolver().getType(uri);
                if (mime != null) {
                    String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
                    if (ext != null && !ext.isEmpty()) {
                        result += "." + ext;
                    } else if (mime.contains("jpeg") || mime.contains("jpg")) {
                        result += ".jpg";
                    } else if (mime.contains("png")) {
                        result += ".png";
                    } else if (mime.contains("webp")) {
                        result += ".webp";
                    }
                }
            } catch (Exception ignored) {}
        }
        return result;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            event.startTracking();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (webView != null) {
                webView.evaluateJavascript("window.openDpiModal && window.openDpiModal();", null);
                return true;
            }
        }
        return super.onKeyLongPress(keyCode, event);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (server != null) {
            server.stop();
            server = null;
        }
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        ioExecutor.shutdown();
        super.onDestroy();
    }
}
