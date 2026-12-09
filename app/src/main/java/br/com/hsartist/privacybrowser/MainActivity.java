package br.com.hsartist.privacybrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.mozilla.geckoview.*;
import java.io.*;
import java.util.List;

public class MainActivity extends Activity {
    private static final String TEST = "https://kuber.studio/cookie/";
    private static final int BG=0xff15141c, SURFACE=0xff262333, ACCENT=0xffb5a2ff;
    private static GeckoRuntime runtime;
    private GeckoSession session;
    private GeckoView browser;
    private EditText address;
    private TextView state;
    private ProgressBar progress;
    private Button back, forward;
    private boolean canBack, canForward;
    private String current="about:blank";

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        createUi();
        try {
            if (runtime == null) {
                File config = new File(getFilesDir(), "privacy.yaml");
                try (InputStream in=getAssets().open("privacy.yaml"); OutputStream out=new FileOutputStream(config)) {
                    byte[] buf=new byte[8192]; int n;
                    while ((n=in.read(buf))!=-1) out.write(buf,0,n);
                }
                ContentBlocking.Settings blocking = new ContentBlocking.Settings.Builder()
                    .antiTracking(ContentBlocking.AntiTracking.STRICT)
                    .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY)
                    .cookieBehaviorPrivateMode(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY)
                    .strictSocialTrackingProtection(true)
                    .queryParameterStrippingEnabled(true)
                    .queryParameterStrippingPrivateBrowsingEnabled(true)
                    .build();
                runtime=GeckoRuntime.create(getApplicationContext(), new GeckoRuntimeSettings.Builder()
                    .configFilePath(config.getAbsolutePath())
                    .contentBlocking(blocking)
                    .globalPrivacyControlEnabled(true)
                    .remoteDebuggingEnabled(false)
                    .build());
            }
            newSession();
        } catch (Exception e) {
            state.setText("Falha ao iniciar o motor");
            new AlertDialog.Builder(this).setTitle("Erro de inicialização").setMessage(e.toString()).setPositiveButton("Fechar",(d,w)->finish()).show();
        }
    }

    private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private Button button(String label, String description, Runnable action){
        Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextColor(ACCENT);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setPadding(dp(9),0,dp(9),0);
        b.setContentDescription(description); b.setOnClickListener(v->action.run()); return b;
    }
    private TextView text(String label, int size, int color){
        TextView t=new TextView(this); t.setText(label); t.setTextSize(size); t.setTextColor(color); return t;
    }
    private void createUi(){
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG);
        if(Build.VERSION.SDK_INT>=30){
            root.setOnApplyWindowInsetsListener((v,win)->{
                Insets i=win.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                Insets keyboard=win.getInsets(WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,Math.max(i.bottom,keyboard.bottom)); return win;
            });
        } else root.setFitsSystemWindows(true);
        LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(12),dp(4),dp(8),0);
        TextView title=text("HPB  ·  Privado",16,ACCENT); header.addView(title,new LinearLayout.LayoutParams(0,dp(42),1));
        title.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(button("Teste", "Abrir teste de fingerprinting",()->navigate(TEST)));
        header.addView(button("⋮", "Opções",this::menu)); root.addView(header);
        LinearLayout toolbar=new LinearLayout(this); toolbar.setGravity(Gravity.CENTER_VERTICAL); toolbar.setPadding(dp(5),0,dp(5),0);
        back=button("‹","Voltar",()->{if(session!=null&&canBack) session.goBack();}); back.setEnabled(false); toolbar.addView(back,new LinearLayout.LayoutParams(dp(42),dp(48)));
        forward=button("›","Avançar",()->{if(session!=null&&canForward) session.goForward();}); forward.setEnabled(false); toolbar.addView(forward,new LinearLayout.LayoutParams(dp(42),dp(48)));
        address=new EditText(this); address.setSingleLine(true); address.setTextColor(Color.WHITE); address.setHintTextColor(0xffb4afc4); address.setHint("Endereço ou pesquisa"); address.setTextSize(14); address.setSelectAllOnFocus(true);
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI); address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setBackgroundColor(SURFACE); address.setPadding(dp(10),0,dp(10),0); toolbar.addView(address,new LinearLayout.LayoutParams(0,dp(42),1));
        address.setOnEditorActionListener((t,id,event)->{if(id==EditorInfo.IME_ACTION_GO){navigate(address.getText().toString()); return true;}return false;});
        toolbar.addView(button("↻","Recarregar",()->{if(session!=null)session.reload();}),new LinearLayout.LayoutParams(dp(48),dp(48))); root.addView(toolbar);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal); progress.setMax(100); root.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        browser=new GeckoView(this); root.addView(browser,new LinearLayout.LayoutParams(-1,0,1));
        state=text("Sessão privada • IP não ocultado",11,0xffc6c2d0); state.setPadding(dp(12),dp(6),dp(12),dp(6)); root.addView(state);
        root.setFocusableInTouchMode(true); setContentView(root); root.requestFocus();
    }
    private void newSession(){
        if(runtime==null)return;
        if(session!=null){browser.releaseSession(); session.close();}
        canBack=false; canForward=false; back.setEnabled(false); forward.setEnabled(false);
        current="about:blank"; address.setText(""); progress.setProgress(0);
        session=new GeckoSession(new GeckoSessionSettings.Builder().usePrivateMode(true).useTrackingProtection(true).build());
        session.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
            @Override public void onLocationChange(GeckoSession s,String url,List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean gesture){
                if(s!=session)return; current=url==null?"about:blank":url;
                if(!address.hasFocus())address.setText(current.equals("about:blank")?"":current);
            }
            @Override public void onCanGoBack(GeckoSession s,boolean value){if(s==session){canBack=value;back.setEnabled(value);}}
            @Override public void onCanGoForward(GeckoSession s,boolean value){if(s==session){canForward=value;forward.setEnabled(value);}}
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,LoadRequest request){
                String scheme=Uri.parse(request.uri).getScheme();
                if("https".equalsIgnoreCase(scheme)||"http".equalsIgnoreCase(scheme)||"about:blank".equals(request.uri))return null;
                return GeckoResult.fromValue(AllowOrDeny.DENY);
            }
        });
        session.setProgressDelegate(new GeckoSession.ProgressDelegate(){
            @Override public void onPageStart(GeckoSession s,String url){if(s==session){progress.setProgress(5);state.setText("Carregando • sessão privada");}}
            @Override public void onProgressChange(GeckoSession s,int p){if(s==session)progress.setProgress(p);}
            @Override public void onPageStop(GeckoSession s,boolean success){if(s==session){progress.setProgress(0);state.setText(success?"Sessão privada • IP não ocultado":"Falha ao carregar a página");}}
        });
        session.open(runtime); browser.setSession(session); session.loadUri("about:blank");
    }
    private void navigate(String input){
        if(session==null)return;
        String value=input.trim(); if(value.isEmpty())return;
        if(!value.contains("://")){
            if(!value.contains(" ") && value.contains("."))value="https://"+value;
            else value="https://duckduckgo.com/?q="+Uri.encode(value);
        }
        Uri uri=Uri.parse(value); String scheme=uri.getScheme();
        if(!"https".equalsIgnoreCase(scheme)&&!"http".equalsIgnoreCase(scheme)){Toast.makeText(this,"Use um endereço HTTP ou HTTPS",Toast.LENGTH_SHORT).show();return;}
        if(uri.getHost()==null){Toast.makeText(this,"Endereço inválido",Toast.LENGTH_SHORT).show();return;}
        if("http".equalsIgnoreCase(scheme))value=uri.buildUpon().scheme("https").build().toString();
        address.setText(value); address.clearFocus(); browser.requestFocus();
        ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        session.loadUri(value);
    }
    private void menu(){
        String[] items={"Teste Kuber Studio","EFF Cover Your Tracks","BrowserLeaks • Canvas","BrowserLeaks • WebRTC","Reiniciar sessão privada","Sobre e limitações"};
        new AlertDialog.Builder(this).setTitle("Privacidade").setItems(items,(d,i)->{
            switch(i){case 0:navigate(TEST);break;case 1:navigate("https://coveryourtracks.eff.org/");break;case 2:navigate("https://browserleaks.com/canvas");break;case 3:navigate("https://browserleaks.com/webrtc");break;case 4:newSession();break;
                case 5:new AlertDialog.Builder(this).setTitle("HS Privacy Browser 0.1.0-dev").setMessage("by HS_Artist\n\nPerfil experimental GeckoView: RFP, bloqueio de WebRTC, WebGL e sensores, cookies de terceiros e rastreadores.\n\nIP público, TLS e metadados de rede não são ocultados. Algumas páginas podem falhar. A eficácia das preferências ainda precisa ser validada no dispositivo. Não é substituto para Tor ou VPN.").setPositiveButton("OK",null).show();break;}
        }).show();
    }
    @Override public void onBackPressed(){if(canBack&&session!=null)session.goBack();else super.onBackPressed();}
    @Override protected void onDestroy(){if(session!=null){browser.releaseSession();session.close();session=null;}super.onDestroy();}
}
