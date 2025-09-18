package com.bd.biniyog360;

import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.airbnb.lottie.LottieAnimationView;
import com.bd.biniyog360.controller.MyControl;
import com.bd.biniyog360.controller.MyMethods;
import com.bd.biniyog360.helper.ChromeClient;
import com.bd.biniyog360.helper.HelloWebViewClient;
import com.bd.biniyog360.helper.MyHelper;
import com.bd.biniyog360.network.NetworkStateReceiver;

public class MainActivity extends AppCompatActivity implements NetworkStateReceiver.NetworkStateReceiverListener {

    private WebView webView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private LottieAnimationView progressLoading;
    private LinearLayout noInternet;
    private TextView nonetTitle, nonetDescription;

    private static final String TAG = "MainActivity";
    private static final int TIME_INTERVAL = 2000;
    private long mBackPressed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            EdgeToEdge.enable(this);
            setContentView(R.layout.activity_main);

            // Handle Window Insets
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });

            // Initialize Views
            webView = findViewById(R.id.webView);
            swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
            progressLoading = findViewById(R.id.progress_loading);
            noInternet = findViewById(R.id.No_Internet);
            nonetTitle = findViewById(R.id.nonetTitle);
            nonetDescription = findViewById(R.id.nonetDescription);

            // Start network broadcast
            MyMethods.startNetworkBroadcastReceiver(this);

            setupWebView();
            setupSwipeRefresh();

            // Load website
            String url = getString(R.string.Website_Link);
            if (url != null && webView != null) webView.loadUrl(url);

        } catch (Exception e) {
            Log.e(TAG, "onCreate Exception: " + e.getMessage());
        }
    }

    private void setupWebView() {
        if (webView == null) return;

        try {
            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setLoadsImagesAutomatically(true);
            settings.setDomStorageEnabled(true);
            settings.setLoadWithOverviewMode(true);
            settings.setUseWideViewPort(true);
            settings.setMediaPlaybackRequiresUserGesture(false);
            settings.setAllowContentAccess(true);
            settings.setLayoutAlgorithm(WebSettings.LayoutAlgorithm.NARROW_COLUMNS);
            settings.setCacheMode(WebSettings.LOAD_DEFAULT);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                webView.setWebContentsDebuggingEnabled(true);
            }

            CookieManager.getInstance().setAcceptCookie(true);
            if (Build.VERSION.SDK_INT >= 21) {
                CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);
            }

            // WebViewClient handles WhatsApp and external apps
            webView.setWebViewClient(new HelloWebViewClient(this, new MyHelper() {
                @Override public void loading() { if(progressLoading != null) progressLoading.setVisibility(View.VISIBLE); }
                @Override public void finishLoading() { if(progressLoading != null) progressLoading.setVisibility(View.GONE); }
                @Override public void webGoBack() { if(webView != null && webView.canGoBack()) webView.goBack(); }
                @Override public void webLoadUrl(String url) { if(url != null && webView != null) webView.loadUrl(url); }
                @Override public void errorLoading() {
                    if(noInternet != null) noInternet.setVisibility(View.VISIBLE);
                    if(nonetTitle != null) nonetTitle.setText("Website Load Failed");
                    if(nonetDescription != null)
                        nonetDescription.setText("Error Reason:\n" + MyControl.LOAD_ERROR_REASON);
                }
            }));

            webView.setWebChromeClient(new ChromeClient(new MyHelper() {
                @Override public void loading() { if(progressLoading != null) progressLoading.setVisibility(View.VISIBLE); }
                @Override public void finishLoading() { if(progressLoading != null) progressLoading.setVisibility(View.GONE); }
                @Override public void webGoBack() { }
                @Override public void webLoadUrl(String url) { }
                @Override public void errorLoading() { }
            }));

        } catch (Exception e) {
            Log.e(TAG, "setupWebView Exception: " + e.getMessage());
        }
    }

    private void setupSwipeRefresh() {
        if (swipeRefreshLayout == null) return;
        swipeRefreshLayout.setOnRefreshListener(this::refreshWebView);
        swipeRefreshLayout.setColorSchemeColors(
                getResources().getColor(android.R.color.holo_blue_dark),
                getResources().getColor(android.R.color.holo_orange_dark),
                getResources().getColor(android.R.color.holo_green_dark),
                getResources().getColor(android.R.color.holo_red_dark)
        );
    }

    private void refreshWebView() {
        try {
            if (!MyMethods.isConnected(this)) {
                if(swipeRefreshLayout != null) swipeRefreshLayout.setVisibility(View.GONE);
                if(webView != null) webView.setVisibility(View.GONE);
                if(noInternet != null) noInternet.setVisibility(View.VISIBLE);
            } else {
                if(swipeRefreshLayout != null) swipeRefreshLayout.setVisibility(View.VISIBLE);
                if(webView != null) webView.setVisibility(View.VISIBLE);
                if(swipeRefreshLayout != null) swipeRefreshLayout.setRefreshing(true);
                if(noInternet != null) noInternet.setVisibility(View.GONE);
                new Handler().postDelayed(() -> {
                    if(swipeRefreshLayout != null) swipeRefreshLayout.setRefreshing(false);
                    if(webView != null) webView.reload();
                }, 1500);
            }
        } catch (Exception e) {
            Log.e(TAG, "refreshWebView Exception: " + e.getMessage());
        }
    }

    @Override
    public void networkAvailable() {
        MyControl.NETWORK_AVAILABLE = true;
        if(noInternet != null) noInternet.setVisibility(View.GONE);
    }

    @Override
    public void networkUnavailable() {
        MyControl.NETWORK_AVAILABLE = false;
        if(noInternet != null) noInternet.setVisibility(View.VISIBLE);
        if(nonetTitle != null) nonetTitle.setText("No Internet");
        if(nonetDescription != null) nonetDescription.setText("Please Check Internet Connection and Try Again.");
    }

    @Override
    protected void onPause() {
        MyMethods.unregisterNetworkBroadcastReceiver(this);
        super.onPause();
    }

    @Override
    protected void onResume() {
        MyMethods.registerNetworkBroadcastReceiver(this);
        super.onResume();
    }

    @Override
    public void onBackPressed() {
        if(webView != null && webView.canGoBack()){
            webView.goBack();
        } else {
            if(mBackPressed + TIME_INTERVAL > System.currentTimeMillis()){
                finish();
            } else {
                Toast.makeText(this, "Press again to exit", Toast.LENGTH_SHORT).show();
                mBackPressed = System.currentTimeMillis();
            }
        }
    }
}
