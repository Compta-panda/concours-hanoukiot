package com.comptapanda.hanoukiot;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.core.content.FileProvider;

import java.io.File;

/** Appli du concours de Hanoukiot : ouvre le site directement sur l'espace direction (ajout rapide). */
public class MainActivity extends Activity {
    private static final String HOTE = "compta-panda.github.io";
    private static final String SITE = "https://" + HOTE + "/concours-hanoukiot/?appli=1";
    private static final int CHOIX_PHOTO = 1;

    private WebView web;
    private ValueCallback<Uri[]> retour;
    private Uri photo;

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        web = new WebView(this);
        setContentView(web);
        WebSettings reglages = web.getSettings();
        reglages.setJavaScriptEnabled(true);
        reglages.setDomStorageEnabled(true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView vue, WebResourceRequest requete) {
                Uri adresse = requete.getUrl();
                if (HOTE.equals(adresse.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, adresse)); } catch (ActivityNotFoundException e) { /* pas de navigateur */ }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView vue, ValueCallback<Uri[]> rappel, FileChooserParams params) {
                if (retour != null) retour.onReceiveValue(null);
                retour = rappel;
                Intent camera = intentionCamera();
                Intent lancer;
                if (params.isCaptureEnabled() && camera != null) {
                    lancer = camera;
                } else {
                    Intent galerie = new Intent(Intent.ACTION_GET_CONTENT);
                    galerie.addCategory(Intent.CATEGORY_OPENABLE);
                    galerie.setType("image/*");
                    lancer = Intent.createChooser(galerie, "Choisir une photo");
                    if (camera != null) lancer.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{camera});
                }
                try {
                    startActivityForResult(lancer, CHOIX_PHOTO);
                } catch (ActivityNotFoundException e) {
                    retour = null;
                    rappel.onReceiveValue(null);
                }
                return true;
            }
        });

        if (etat == null) web.loadUrl(SITE); else web.restoreState(etat);
    }

    private Intent intentionCamera() {
        try {
            File dossier = new File(getCacheDir(), "photos");
            dossier.mkdirs();
            File fichier = File.createTempFile("hanoukia_", ".jpg", dossier);
            photo = FileProvider.getUriForFile(this, getPackageName() + ".fichiers", fichier);
            Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            camera.putExtra(MediaStore.EXTRA_OUTPUT, photo);
            camera.setClipData(ClipData.newRawUri("photo", photo));
            camera.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            return camera;
        } catch (Exception e) {
            photo = null;
            return null;
        }
    }

    @Override
    protected void onActivityResult(int demande, int resultat, Intent donnees) {
        super.onActivityResult(demande, resultat, donnees);
        if (demande != CHOIX_PHOTO || retour == null) return;
        Uri[] choisies = null;
        if (resultat == RESULT_OK) {
            if (donnees != null && donnees.getData() != null) choisies = new Uri[]{donnees.getData()};
            else if (photo != null) choisies = new Uri[]{photo};
        }
        retour.onReceiveValue(choisies);
        retour = null;
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        super.onSaveInstanceState(etat);
        web.saveState(etat);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
