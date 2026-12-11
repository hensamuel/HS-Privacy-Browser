package br.com.hsartist.privacybrowser;

import android.app.Activity;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.provider.Settings;
import android.util.Base64;
import android.window.OnBackInvokedDispatcher;
import java.nio.charset.StandardCharsets;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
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
    private static PrivacyConfig activeConfig;
    private boolean clearing, blockerReady, javascript=true;
    private int blockedEvents;
    private Button profileButton, jsButton;
    private String diagnosticUri;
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
        if(Build.VERSION.SDK_INT>=33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::goBackOrFinish);
        try {
            if (runtime == null) {
                activeConfig=PrivacyConfig.read(this);
                File config=activeConfig.write(this);
                int cookies=activeConfig.profile==2 ? ContentBlocking.CookieBehavior.ACCEPT_NONE
                    : activeConfig.profile==0 ? ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS
                    : ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY;
                ContentBlocking.Settings blocking = new ContentBlocking.Settings.Builder()
                    .antiTracking(ContentBlocking.AntiTracking.STRICT)
                    .cookieBehavior(cookies)
                    .cookieBehaviorPrivateMode(cookies)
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
            // Limpeza antes de abrir qualquer sessão, inclusive após morte do processo.
            // Em caso de falha, não navegar com o estado antigo.
            resetSession(this::prepareBlocker);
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
        profileButton=button("HPB", "Alterar perfil de privacidade",this::quickProfile);
        header.addView(profileButton,new LinearLayout.LayoutParams(0,dp(44),1));
        jsButton=button("JS", "Alternar JavaScript da sessão",this::toggleJavascript); header.addView(jsButton);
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
    private String protectionStatus(){
        ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkCapabilities caps=cm==null?null:cm.getNetworkCapabilities(cm.getActiveNetwork());
        boolean vpn=caps!=null&&caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
        return activeConfig.status()+" • "+(vpn?"VPN detectada (não auditada)":"VPN não detectada")+" • JS "+(javascript?"on":"off")+" • ETP: "+blockedEvents;
    }
    private void prepareBlocker(){
        if(runtime==null||clearing||isFinishing()||isDestroyed())return;
        clearing=true;blockerReady=false;state.setText("Preparando filtros locais…");
        WebExtensionController controller=runtime.getWebExtensionController();
        controller.ensureBuiltIn("resource://android/assets/blocker/","blocker@hpb.hsartist")
            .then(ext->controller.setAllowedInPrivateBrowsing(ext,true))
            .then(ext->{runOnUiThread(()->{
                clearing=false;
                if(isFinishing()||isDestroyed())return;
                blockerReady=true;newSession();
            });return null;},error->{runOnUiThread(()->{
                clearing=false;blockerReady=false;state.setText("Falha ao preparar filtros. Navegação não iniciada.");
            });return null;});
    }
    private void quickProfile(){
        if(activeConfig==null||clearing)return;
        PrivacyConfig c=activeConfig;
        new AlertDialog.Builder(this).setTitle("Perfil de privacidade")
            .setSingleChoiceItems(PrivacyConfig.PROFILES,c.profile,(d,i)->{
                d.dismiss();if(i==c.profile)return;
                new AlertDialog.Builder(this).setTitle("Trocar para "+PrivacyConfig.PROFILES[i]+"?")
                    .setMessage("A sessão e os dados serão descartados. Abra o HPB novamente após fechar.")
                    .setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",(x,y)->
                        applyConfig(new PrivacyConfig(i,c.route,c.dns,c.host,c.port))).show();
            }).setNegativeButton("Cancelar",null).show();
    }
    private void applyConfig(PrivacyConfig next){
        if(!next.save(this)){state.setText("Falha ao salvar configuração");return;}
        resetSession(()->{finishAndRemoveTask();android.os.Process.killProcess(android.os.Process.myPid());});
    }
    private void toggleJavascript(){
        if(session==null||clearing)return;
        new AlertDialog.Builder(this).setTitle(javascript?"Desativar JavaScript?":"Ativar JavaScript?")
            .setMessage("A mudança vale para toda a sessão e recarrega a página. Não é uma exceção por site. Alguns sites podem deixar de funcionar.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",(d,w)->{
                if(session==null)return;
                javascript=!javascript;session.getSettings().setAllowJavascript(javascript);
                jsButton.setText(javascript?"JS on":"JS off");state.setText(protectionStatus());session.reload();
            }).show();
    }
    private void newSession(){
        if(runtime==null||clearing||!blockerReady)return;
        closeSession();
        canBack=false; canForward=false; back.setEnabled(false); forward.setEnabled(false);
        current="about:blank"; address.setText(""); progress.setProgress(0); blockedEvents=0;
        profileButton.setText(PrivacyConfig.PROFILES[activeConfig.profile]);jsButton.setText(javascript?"JS on":"JS off");state.setText(protectionStatus());
        session=new GeckoSession(new GeckoSessionSettings.Builder().usePrivateMode(true).useTrackingProtection(true).allowJavascript(javascript).build());
        session.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
            @Override public void onLocationChange(GeckoSession s,String url,List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean gesture){
                if(s!=session)return; current=url==null?"about:blank":url;
                if(!address.hasFocus())address.setText(current.equals("about:blank")?"":current.equals(diagnosticUri)?"Diagnóstico local":current);
            }
            @Override public void onCanGoBack(GeckoSession s,boolean value){if(s==session){canBack=value;back.setEnabled(value);}}
            @Override public void onCanGoForward(GeckoSession s,boolean value){if(s==session){canForward=value;forward.setEnabled(value);}}
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,LoadRequest request){
                String scheme=Uri.parse(request.uri).getScheme();
                if("https".equalsIgnoreCase(scheme)||"about:blank".equals(request.uri)||request.uri.equals(diagnosticUri))return null;
                return GeckoResult.fromValue(AllowOrDeny.DENY);
            }
        });
        session.setContentBlockingDelegate(new ContentBlocking.Delegate(){
            @Override public void onContentBlocked(GeckoSession s,ContentBlocking.BlockEvent event){if(s==session){blockedEvents++;state.setText(protectionStatus());}}
        });
        session.setProgressDelegate(new GeckoSession.ProgressDelegate(){
            @Override public void onPageStart(GeckoSession s,String url){if(s==session){blockedEvents=0;progress.setProgress(5);state.setText("Carregando • "+protectionStatus());}}
            @Override public void onProgressChange(GeckoSession s,int p){if(s==session)progress.setProgress(p);}
            @Override public void onPageStop(GeckoSession s,boolean success){if(s==session){progress.setProgress(0);state.setText(success?protectionStatus():"Falha ao carregar • "+protectionStatus());}}
        });
        session.setPermissionDelegate(new GeckoSession.PermissionDelegate(){
            @Override public GeckoResult<Integer> onContentPermissionRequest(GeckoSession s,ContentPermission permission){
                return GeckoResult.fromValue(ContentPermission.VALUE_DENY);
            }
        });
        session.open(runtime); browser.setSession(session); session.loadUri("about:blank");
    }
    private void navigate(String input){
        if(session==null||clearing)return;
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
    private void closeSession(){
        if(session!=null){browser.releaseSession();session.close();session=null;}
    }
    private void resetSession(Runnable after){
        if(runtime==null||clearing)return;
        clearing=true;closeSession();address.setText("");state.setText("Limpando dados do motor…");
        runtime.getStorageController().clearData(StorageController.ClearFlags.ALL).then(
            value->{runOnUiThread(()->{clearing=false;if(!isFinishing()&&!isDestroyed())after.run();});return null;},
            error->{runOnUiThread(()->{clearing=false;state.setText("Não foi possível confirmar a limpeza. Feche o app e limpe os dados pelo Android.");});return null;});
    }
    private void diagnostic(){
        if(session==null)return;
        if(!javascript){Toast.makeText(this,"Ative JS para executar o laboratório",Toast.LENGTH_LONG).show();return;}
        try(InputStream in=getAssets().open("diagnostic.html");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
            diagnosticUri="data:text/html;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);
            address.clearFocus();session.loadUri(diagnosticUri);
        }catch(IOException e){state.setText("Falha no diagnóstico local");}
    }
    private void configDialog(){
        PrivacyConfig c=activeConfig;if(c==null||clearing)return;
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(20),dp(10),dp(20),dp(10));
        Spinner profile=spinner(panel,"Perfil de privacidade",PrivacyConfig.PROFILES,c.profile);
        Spinner route=spinner(panel,"Conexão",PrivacyConfig.ROUTES,c.route);
        Spinner dns=spinner(panel,"DNS (somente conexão direta)",PrivacyConfig.DNS,c.dns);
        EditText host=new EditText(this);host.setSingleLine(true);host.setHint("Host SOCKS5 manual");host.setText(c.host);panel.addView(host);
        EditText port=new EditText(this);port.setSingleLine(true);port.setInputType(InputType.TYPE_CLASS_NUMBER);port.setHint("Porta SOCKS5");port.setText(String.valueOf(c.port));panel.addView(port);
        TextView warning=text("SOCKS é experimental. Não garante bloqueio de todo o tráfego. Orbot deve estar ativo e ouvir em 127.0.0.1:9050. Para bloqueio pelo sistema, configure uma VPN sempre ativa com bloqueio sem VPN. DoH não oculta o IP e transfere confiança ao resolvedor. Máximo bloqueia cookies e armazenamento web, Web Audio e service workers; pode quebrar logins, jogos e sites. Não ativa Tor sozinho.",13,0xffdddddd);panel.addView(warning);
        ScrollView scroll=new ScrollView(this);scroll.addView(panel);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Configuração de privacidade").setView(scroll).setNegativeButton("Cancelar",null).setPositiveButton("Salvar e fechar",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try{
                int r=route.getSelectedItemPosition();
                int p=r==1?Integer.parseInt(port.getText().toString()):c.port;
                PrivacyConfig next=new PrivacyConfig(profile.getSelectedItemPosition(),r,dns.getSelectedItemPosition(),host.getText().toString().trim(),p);
                dialog.dismiss();applyConfig(next);
            }catch(RuntimeException e){warning.setText("Configuração inválida: "+e.getMessage());}
        }));
        dialog.show();
    }
    private Spinner spinner(LinearLayout panel,String label,String[] values,int selected){
        panel.addView(text(label,13,ACCENT));Spinner s=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);
        s.setAdapter(adapter);s.setSelection(selected);panel.addView(s);return s;
    }
    private void menu(){
        String[] items={"Configurar privacidade e rede","Diagnóstico local","Teste Kuber Studio","EFF Cover Your Tracks","BrowserLeaks • Canvas","BrowserLeaks • WebRTC","Teste de IP e DNS","Configurações VPN do Android","Nova identidade local (limpar e reiniciar)","Sobre e limitações"};
        new AlertDialog.Builder(this).setTitle("Privacidade").setItems(items,(d,i)->{
            switch(i){
                case 0:configDialog();break;
                case 1:diagnostic();break;
                case 2:navigate(TEST);break;
                case 3:navigate("https://coveryourtracks.eff.org/");break;
                case 4:navigate("https://browserleaks.com/canvas");break;
                case 5:navigate("https://browserleaks.com/webrtc");break;
                case 6:navigate("https://ipleak.net/");break;
                case 7:try{startActivity(new Intent(Settings.ACTION_VPN_SETTINGS));}catch(Exception e){state.setText("Abra VPN nas configurações do Android");}break;
                case 8:new AlertDialog.Builder(this).setTitle("Limpar dados de navegação?").setMessage("Fecha a sessão, descarta window.name e histórico da aba e solicita limpeza completa ao GeckoView. Não altera seu IP nem garante um fingerprint diferente.").setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(x,y)->resetSession(this::prepareBlocker)).show();break;
                case 9:new AlertDialog.Builder(this).setTitle("HS Privacy Browser 0.4.0-dev").setMessage("by HS_Artist\n\n"+(activeConfig==null?"Motor indisponível":activeConfig.status())+"\n\nPerfis experimentais. Rede local e limpeza precisam de validação no aparelho. Proxy e DoH ainda precisam de testes de vazamento. Sem Tor embutido. Não use como navegador principal até validar o motor e as proteções.").setPositiveButton("OK",null).show();break;
            }
        }).show();
    }
    private void goBackOrFinish(){if(canBack&&session!=null)session.goBack();else finish();}
    // Android 13+ usa OnBackInvokedDispatcher; Android 8–12 usa o callback legado.
    @SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed(){goBackOrFinish();}
    @Override protected void onDestroy(){closeSession();super.onDestroy();}
}
