package com.me.ytapp;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.webkit.*;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends Activity {
    WebView web;
    FrameLayout root;
    View customView;
    WebChromeClient.CustomViewCallback customCb;

    static final String[] BLOCK = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "/pagead/", "/api/stats/ads", "/get_midroll_"
    };

    static final String EARLY_JS = """
(function(){
 window.__early=1;
 var KEYS=['adPlacements','playerAds','adSlots','adBreakHeartbeatParams'];
 function clean(o){
  try{
   if(o&&typeof o==='object'){
    for(var i=0;i<KEYS.length;i++){ if(o[KEYS[i]]!==undefined) delete o[KEYS[i]]; }
    if(o.playerResponse&&typeof o.playerResponse==='object'){
     for(var j=0;j<KEYS.length;j++){ if(o.playerResponse[KEYS[j]]!==undefined) delete o.playerResponse[KEYS[j]]; }
    }
   }
  }catch(e){}
  return o;
 }
 var pj=JSON.parse;
 JSON.parse=function(){ return clean(pj.apply(this,arguments)); };
 try{
  var rj=Response.prototype.json;
  Response.prototype.json=function(){ return rj.apply(this,arguments).then(clean); };
 }catch(e){}
 try{
  var v;
  Object.defineProperty(window,'ytInitialPlayerResponse',{configurable:true,get:function(){return v;},set:function(x){v=clean(x);}});
 }catch(e){}
})();
""";

    static final String JS = """
(function(){
 if(window.__ab) return 'dup'; window.__ab=1;
 var AD_CSS='ytd-ad-slot-renderer,ad-slot-renderer,ytm-promoted-sparkles-web-renderer,ytm-companion-ad-renderer,ytm-promoted-video-renderer,ytm-statement-banner-renderer,.ytp-ad-overlay-container,.ytp-ad-module,.video-ads,ytm-open-app-button,ytm-mealbar-promo-renderer,ytm-app-promo-renderer,.open-app-button{display:none!important}';
 var wasAd=false;
 function ensure(){
  if(!document.head||!document.body) return false;
  if(!document.getElementById('sehstyle')){
   var st=document.createElement('style'); st.id='sehstyle'; st.textContent=AD_CSS; document.head.appendChild(st);
  }
  return true;
 }
 function hideOpenApp(){
  var w=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT,null,false), n;
  while((n=w.nextNode())){
   if(n.nodeValue.trim()==='Open App'){
    var e=n.parentElement;
    for(var k=0;k<4&&e;k++){
     if(e.tagName==='A'||e.tagName==='BUTTON'||e.getAttribute('role')==='button'){ break; }
     e=e.parentElement;
    }
    if(e) e.style.display='none';
   }
  }
 }
 function ads(){
  var p=document.querySelector('.html5-video-player');
  if(!p) return;
  var v=p.querySelector('video');
  if(v&&p.classList.contains('ad-showing')){
   wasAd=true; v.muted=true;
   if(isFinite(v.duration)&&v.duration>0&&v.currentTime<v.duration-0.3) v.currentTime=v.duration-0.2;
  } else if(wasAd&&v){ wasAd=false; v.muted=false; }
  var b=p.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button');
  if(b) b.click();
 }
 function tick(){
  try{ if(!ensure()) return; hideOpenApp(); ads(); }catch(e){}
 }
 setInterval(tick,400);
 tick();
 return 'ok';
})();
""";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        root = new FrameLayout(this);
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        final ImageView splash = new ImageView(this);
        splash.setImageResource(R.drawable.splash_logo);
        splash.setBackgroundColor(0xFFFFFFFF);
        splash.setScaleType(ImageView.ScaleType.FIT_CENTER);
        splash.setPadding(40, 40, 40, 40);
        root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        getWindow().setStatusBarColor(0xFF0F0F0F);
        getWindow().setNavigationBarColor(0xFF0F0F0F);
        splash.postDelayed(new Runnable() {
            public void run() {
                splash.animate().alpha(0f).setDuration(400).withEndAction(new Runnable() {
                    public void run() { root.removeView(splash); }
                });
            }
        }, 2200);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setUserAgentString(s.getUserAgentString().replace("; wv", ""));
        CookieManager.getInstance().setAcceptCookie(true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                for (String k : BLOCK) {
                    if (u.contains(k)) {
                        return new WebResourceResponse("text/plain", "utf-8", 403, "Forbidden",
                                new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
                    }
                }
                return null;
            }
            @Override
            public void onPageCommitVisible(WebView v, String url) {
                v.evaluateJavascript(JS, null);
            }
            @Override
            public void onPageFinished(final WebView v, String url) {
                v.evaluateJavascript(JS, null);
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View v, CustomViewCallback cb) {
                customView = v; customCb = cb;
                setContentView(v);
                v.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
            @Override
            public void onHideCustomView() {
                if (customView == null) return;
                ((ViewGroup) customView.getParent()).removeView(customView);
                customView = null;
                customCb.onCustomViewHidden();
                setContentView(root);
            }
        });

        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            Set<String> rules = new HashSet<>(Arrays.asList("https://*.youtube.com"));
            WebViewCompat.addDocumentStartJavaScript(web, EARLY_JS, rules);
        }
        web.loadUrl("https://m.youtube.com");
    }

    @Override
    public void onBackPressed() {
        if (customView != null) web.getWebChromeClient().onHideCustomView();
        else if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
