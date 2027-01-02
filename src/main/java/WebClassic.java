package com.markys.arena;
import android.app.*;
import android.os.Bundle;
import android.webkit.*;
import android.view.*;
import android.widget.*;
public final class WebClassic extends Activity {
    WebView board;
    boolean fallback;
    int id;
    final String[] names={"Snake Attack","Xadrez","Damas","Dominó","Sinuca"};
    public void onBackPressed(){
        if(board!=null)board.evaluateJavascript("window.arenaBack ? window.arenaBack() : document.title='arena-close'",null);
        else finish();
    }
    void classicFallback(){
        if(fallback||isFinishing()||isDestroyed())return;
        fallback=true;setResult(RESULT_FIRST_USER);finish();
    }
    public void onCreate(Bundle saved){
        super.onCreate(saved);Lang.init(this);getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xff040c18));
        id=getIntent().getIntExtra("game",-1);
        if(id<0||id>4){finish();return;}
        try{
            board=new WebView(this);board.setBackgroundColor(0xff040c18);
            WebSettings settings=board.getSettings();
            settings.setBlockNetworkLoads(true);settings.setAllowFileAccess(false);
            settings.setAllowContentAccess(false);settings.setDomStorageEnabled(true);
            settings.setJavaScriptEnabled(true);settings.setSupportZoom(false);
            board.setWebViewClient(new WebViewClient(){
                public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}
                public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){
                    if(request.isForMainFrame())classicFallback();
                }
                public boolean onRenderProcessGone(WebView view,RenderProcessGoneDetail detail){classicFallback();return true;}
                public void onPageFinished(WebView view,String url){
                    view.postDelayed(()->{
                        if(!isFinishing()&&board!=null)board.evaluateJavascript("!!document.querySelector('.game-screen')",ok->{if("false".equals(ok))classicFallback();});
                    },1500);
                }
            });
            board.setWebChromeClient(new WebChromeClient(){
                public boolean onJsConfirm(WebView view,String url,String message,JsResult reply){
                    if(isFinishing()||isDestroyed()){reply.cancel();return true;}
                    if(message!=null&&message.startsWith("result|")){
                        String[] parts=message.split("[|]",3);
                        if(parts.length<3){reply.cancel();return true;}
                        ArenaUI.result(WebClassic.this,names[id],parts[1],parts[2],id==3?"Próxima rodada":"Jogar novamente",reply::confirm,reply::cancel);
                    }else{
                        boolean reset="reset".equals(message);
                        ArenaUI.panel(WebClassic.this,names[id],reset?"Recomeçar?":"Encerrar partida?",
                            reset&&id==3?"O placar será zerado.":"O progresso desta rodada será perdido.",
                            "Continuar jogando",reply::cancel,reset?"Nova partida":"Encerrar",reply::confirm);
                    }
                    return true;
                }
                public void onReceivedTitle(WebView v,String t){if("arena-close".equals(t))finish();}
            });
            FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(0xff040c18);
            frame.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
            frame.addView(board,-1,-1);setContentView(frame);
            boolean sfx=getSharedPreferences("arena",0).getBoolean("sfx",true);
            board.loadUrl("file:///android_asset/classics/index.html?lang="+Lang.code()+"&sfx="+(sfx?1:0)+"#"+id);
        }catch(RuntimeException err){classicFallback();}
    }
    protected void onPause(){if(board!=null){board.onPause();board.pauseTimers();}super.onPause();}
    protected void onResume(){super.onResume();if(board!=null){board.resumeTimers();board.onResume();}}
    protected void onDestroy(){if(board!=null){board.stopLoading();if(board.getParent()!=null)((ViewGroup)board.getParent()).removeView(board);board.destroy();board=null;}super.onDestroy();}
}
