package ci.vhsipim4.fiche;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {

    private static final String HOTE = "appassets.androidplatform.net";
    private static final String ACCUEIL = "https://" + HOTE + "/assets/www/index.html";
    private static final int CHOIX_FICHIER = 41;

    private WebView web;
    private ValueCallback<Uri[]> rappelFichier;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        setContentView(web);

        final WebViewAssetLoader chargeur = new WebViewAssetLoader.Builder()
                .setDomain(HOTE)
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setTextZoom(100);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return chargeur.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if (HOTE.equals(u.getHost())) return false;
                ouvrirAilleurs(u);
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (rappelFichier != null) rappelFichier.onReceiveValue(null);
                rappelFichier = callback;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                try {
                    startActivityForResult(Intent.createChooser(i, "Choisir la sauvegarde"), CHOIX_FICHIER);
                } catch (ActivityNotFoundException e) {
                    rappelFichier = null;
                    return false;
                }
                return true;
            }
        });

        web.addJavascriptInterface(new Pont(), "Android");

        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl(ACCUEIL);
    }

    private void ouvrirAilleurs(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Aucune application pour ouvrir ce lien.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CHOIX_FICHIER && rappelFichier != null) {
            Uri[] r = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) r = new Uri[]{data.getData()};
            rappelFichier.onReceiveValue(r);
            rappelFichier = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    /** Fonctions appelées depuis la page (window.Android). */
    private class Pont {

        @JavascriptInterface
        public String saveFile(String nom, String mime, String base64) {
            try {
                byte[] octets = Base64.decode(base64, Base64.DEFAULT);
                String propre = nom.replaceAll("[\\\\/:*?\"<>|]", "_");

                // 1) Copie dans « Téléchargements » (Android 10+) ou dans le dossier de l'application.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentResolver cr = getContentResolver();
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.MediaColumns.DISPLAY_NAME, propre);
                    cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                    cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Fiche culte VH SIPIM 4");
                    Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (uri != null) {
                        try (OutputStream os = cr.openOutputStream(uri)) {
                            if (os != null) os.write(octets);
                        }
                    }
                } else {
                    File dossier = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                    if (dossier != null) {
                        dossier.mkdirs();
                        try (FileOutputStream fos = new FileOutputStream(new File(dossier, propre))) {
                            fos.write(octets);
                        }
                    }
                }

                // 2) Proposer de l'ouvrir ou de l'envoyer (WhatsApp, Drive…).
                File partage = new File(getCacheDir(), "partage");
                partage.mkdirs();
                File f = new File(partage, propre);
                try (FileOutputStream fos = new FileOutputStream(f)) {
                    fos.write(octets);
                }
                final Uri lien = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".fichiers", f);
                final Intent envoi = new Intent(Intent.ACTION_SEND);
                envoi.setType(mime);
                envoi.putExtra(Intent.EXTRA_STREAM, lien);
                envoi.setClipData(ClipData.newRawUri(propre, lien));
                envoi.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                runOnUiThread(() -> {
                    try {
                        startActivity(Intent.createChooser(envoi, "Envoyer ou ouvrir « " + propre + " »"));
                    } catch (ActivityNotFoundException ignored) {
                    }
                });
                return "ok";
            } catch (Exception e) {
                return "erreur:" + e.getMessage();
            }
        }

        @JavascriptInterface
        public void copyText(String texte) {
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Fiche de culte", texte));
            });
        }
    }
}
