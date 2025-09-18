package com.bd.biniyog360.helper;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.util.Log;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.bd.biniyog360.controller.MyControl;
import com.bd.biniyog360.controller.MyMethods;

import java.net.URISyntaxException;

public class HelloWebViewClient extends WebViewClient {

    private final Activity activity;
    private final MyHelper myHelper;
    private static final String TAG = "HelloWebViewClient";

    public HelloWebViewClient(Activity activity, MyHelper myHelper) {
        this.activity = activity;
        this.myHelper = myHelper;
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, String url) {
        if (view == null || url == null) return false;

        try {
            // Network check
            Context context = activity != null ? activity : view.getContext();
            if (!MyMethods.isConnected(context)) {
                if (myHelper != null) myHelper.finishLoading();
            } else {
                if (myHelper != null) myHelper.loading();
            }

            // WhatsApp links handling
            if (url.startsWith("whatsapp://") || url.contains("wa.me")) {
                try {
                    Intent waIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    if (activity != null && waIntent.resolveActivity(activity.getPackageManager()) != null) {
                        activity.startActivity(waIntent);
                        return true; // prevent WebView loading
                    }
                } catch (Exception ignored) {}
            }

            // Normal web links in WebView
            if (url.startsWith("http://") || url.startsWith("https://")) {
                return false; // load in WebView
            }

            // Handle intent:// links for other apps
            if (url.startsWith("intent://") && activity != null) {
                try {
                    Intent intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);

                    // Open app if installed
                    if (intent.resolveActivity(activity.getPackageManager()) != null) {
                        activity.startActivity(intent);
                        return true;
                    }

                    // Fallback URL
                    String fallbackUrl = intent.getStringExtra("browser_fallback_url");
                    if (fallbackUrl != null && myHelper != null) {
                        myHelper.webLoadUrl(fallbackUrl);
                        return true;
                    }

                    // Play Store install
                    String pkg = intent.getPackage();
                    if (pkg != null) {
                        Intent marketIntent = new Intent(Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=" + pkg));
                        if (marketIntent.resolveActivity(activity.getPackageManager()) != null) {
                            activity.startActivity(marketIntent);
                            return true;
                        }
                    }
                } catch (URISyntaxException e) {
                    Log.e(TAG, "Invalid intent URI: " + e.getMessage());
                } catch (Exception e) {
                    Log.e(TAG, "Intent handling error: " + e.getMessage());
                }
            }

        } catch (Exception e) {
            Log.e(TAG, "shouldOverrideUrlLoading Exception: " + e.getMessage());
        }

        return true; // Prevent WebView from loading unknown schemes
    }

    @Override
    public void onReceivedError(WebView view, int errorCode, String description, String url) {
        try {
            MyControl.LOAD_ERROR_REASON = description;
            if (MyControl.NETWORK_AVAILABLE) {
                MyControl.FAILED_FOR_OTHER_REASON = true;
            }
            if (myHelper != null) myHelper.errorLoading();
        } catch (Exception e) {
            Log.e(TAG, "onReceivedError Exception: " + e.getMessage());
        }
    }

    @Override
    public void onPageStarted(WebView view, String url, Bitmap favicon) {
        try {
            MyControl.FAILED_FOR_OTHER_REASON = false;
            if (myHelper != null) myHelper.loading();
        } catch (Exception e) {
            Log.e(TAG, "onPageStarted Exception: " + e.getMessage());
        }
        super.onPageStarted(view, url, favicon);
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        try {
            if (myHelper != null) myHelper.finishLoading();
        } catch (Exception e) {
            Log.e(TAG, "onPageFinished Exception: " + e.getMessage());
        }
        super.onPageFinished(view, url);
    }
}
