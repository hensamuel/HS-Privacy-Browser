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
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.View;
import android.view.ViewGroup;
import android.text.TextUtils;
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
    private static final int BG=0xff0a0017, SURFACE=0xff1c1328, ACCENT=0xffb693ff, INK=0xfff5f1fa, MUTED=0xffb8afc5, LINE=0xff31263e;
    private static GeckoRuntime runtime;
    private static PrivacyConfig activeConfig;
    private boolean clearing, blockerReady, javascript=true;
    private int blockedEvents;
    private ImageButton profileButton, refreshButton;
    private LinearLayout home;
    private String jsLockedOrigin;
    
    private static final String[] JS_MODES={"Permitir JavaScript", "Bloquear nesta sessão", "Bloquear neste site (sessão isolada)"};
    private String diagnosticUri;
    private GeckoSession session;
    private GeckoView browser;
    private EditText address;
    private TextView state;
    private ProgressBar progress;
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
    private GradientDrawable surface(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private RippleDrawable ripple(int color,int radius){
        return new RippleDrawable(ColorStateList.valueOf(0x28b693ff),surface(color,radius),surface(Color.WHITE,radius));
    }
    private TextView text(String label, int size, int color){
        TextView t=new TextView(this);t.setText(label);t.setTextSize(size);t.setTextColor(color);return t;
    }
    private ImageButton icon(int res,String description,Runnable action){
        ImageButton b=new ImageButton(this);b.setImageResource(res);b.setColorFilter(INK);
        b.setScaleType(ImageView.ScaleType.CENTER);b.setBackground(ripple(Color.TRANSPARENT,8));
        b.setContentDescription(description);b.setPadding(dp(12),dp(12),dp(12),dp(12));
        if(Build.VERSION.SDK_INT>=26)b.setTooltipText(description);
        b.setOnClickListener(v->action.run());return b;
    }
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private void createUi(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        if(Build.VERSION.SDK_INT>=30){
            root.setOnApplyWindowInsetsListener((v,win)->{
                Insets i=win.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                Insets keyboard=win.getInsets(WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,Math.max(i.bottom,keyboard.bottom));return win;
            });
        }else root.setFitsSystemWindows(true);
        LinearLayout toolbar=new LinearLayout(this);toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(8),dp(5),dp(8),dp(5));
        LinearLayout field=new LinearLayout(this);field.setGravity(Gravity.CENTER_VERTICAL);
        field.setBackground(surface(SURFACE,8));
        profileButton=icon(R.drawable.hpb_shield,"Privacidade do site",this::privacyPanel);
        field.addView(profileButton,lp(48,48));
        address=new EditText(this);address.setSingleLine(true);address.setTextColor(INK);address.setHintTextColor(MUTED);
        address.setHint("Pesquisar ou digitar endereço");address.setTextSize(15);address.setSelectAllOnFocus(true);
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        address.setBackgroundColor(Color.TRANSPARENT);address.setPadding(0,0,dp(4),0);
        field.addView(address,new LinearLayout.LayoutParams(0,dp(48),1));
        address.setOnEditorActionListener((t,id,event)->{
            if(id==EditorInfo.IME_ACTION_GO){navigate(address.getText().toString());return true;}return false;
        });
        refreshButton=icon(R.drawable.hpb_refresh,"Recarregar",()->{if(session!=null)session.reload();});
        field.addView(refreshButton,lp(48,48));
        toolbar.addView(field,new LinearLayout.LayoutParams(0,dp(48),1));
        ImageButton more=icon(R.drawable.hpb_more,"Menu",this::menu);more.setId(R.id.hpb_menu);toolbar.addView(more,lp(48,48));root.addView(toolbar,lp(-1,-2));
        View line=new View(this);line.setBackgroundColor(LINE);root.addView(line,lp(-1,1));
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);progress.setProgressTintList(ColorStateList.valueOf(ACCENT));progress.setVisibility(View.GONE);
        root.addView(progress,lp(-1,2));
        FrameLayout content=new FrameLayout(this);root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        browser=new GeckoView(this);content.addView(browser,new FrameLayout.LayoutParams(-1,-1));
        home=new LinearLayout(this);home.setOrientation(LinearLayout.VERTICAL);home.setGravity(Gravity.CENTER);
        home.setPadding(dp(24),dp(16),dp(24),dp(16));home.setBackgroundColor(BG);
        TextView mark=text("HS",42,INK);mark.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));mark.setGravity(Gravity.CENTER);
        home.addView(mark,lp(-1,-2));
        TextView name=text("Privacy Browser",22,INK);name.setGravity(Gravity.CENTER);name.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));home.addView(name,lp(-1,-2));
        state=text("Iniciando sessão privada…",13,MUTED);state.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp=lp(-1,-2);sp.topMargin=dp(12);home.addView(state,sp);
        TextView search=text("Pesquisar na web",15,INK);search.setGravity(Gravity.CENTER);search.setBackground(ripple(SURFACE,8));
        search.setContentDescription("Pesquisar ou digitar endereço");search.setOnClickListener(v->{address.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(address,InputMethodManager.SHOW_IMPLICIT);});
        LinearLayout.LayoutParams searchParams=lp(-1,48);searchParams.topMargin=dp(24);home.addView(search,searchParams);
        TextView credit=text("by HS_Artist",12,MUTED);credit.setGravity(Gravity.CENTER);LinearLayout.LayoutParams cp=lp(-1,-2);cp.topMargin=dp(20);home.addView(credit,cp);
        content.addView(home,new FrameLayout.LayoutParams(-1,-1));
        root.setFocusableInTouchMode(true);setContentView(root);root.requestFocus();
    }
    private void showHome(boolean show){home.setVisibility(show?View.VISIBLE:View.GONE);browser.setVisibility(show?View.INVISIBLE:View.VISIBLE);}
    private void updateProtection(){
        if(activeConfig==null)return;
        String label=PrivacyConfig.PROFILES[activeConfig.profile]+(javascript?" · JavaScript ativo":" · JavaScript bloqueado");
        profileButton.setContentDescription("Privacidade: "+label);profileButton.setColorFilter(javascript?ACCENT:INK);
        state.setText(label);
    }
    private void privacyPanel(){
        if(activeConfig==null||clearing)return;
        String[] choices={"Perfil: "+PrivacyConfig.PROFILES[activeConfig.profile],"JavaScript: "+(javascript?"permitido":jsLockedOrigin!=null?"bloqueado neste site":"bloqueado na sessão"),"Configurações de rede","Nova identidade"};
        new AlertDialog.Builder(this).setTitle("Privacidade").setItems(choices,(d,i)->{
            if(i==0)quickProfile();else if(i==1)toggleJavascript();else if(i==2)configDialog();else confirmIdentity();
        }).setNeutralButton("Detalhes",(d,w)->new AlertDialog.Builder(this).setTitle("Estado da proteção").setMessage(protectionStatus()+"\n\nETP conta eventos do Gecko. IP e rota não são auditados.").setPositiveButton("OK",null).show()).setNegativeButton("Fechar",null).show();
    }
    private void confirmIdentity(){
        new AlertDialog.Builder(this).setTitle("Nova identidade local?").setMessage("Fecha a sessão e solicita limpeza de cookies e armazenamento. Não troca o IP.").setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(x,y)->resetSession(this::prepareBlocker)).show();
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
    private static String originOf(String value){
        try{
            Uri u=Uri.parse(value);String host=u.getHost();
            if(!"https".equalsIgnoreCase(u.getScheme())||host==null||host.isEmpty())return null;
            int port=u.getPort();
            return "https://"+host.toLowerCase(java.util.Locale.ROOT)+(port==-1||port==443?"":":"+port);
        }catch(RuntimeException e){return null;}
    }
    private void toggleJavascript(){
        if(session==null||clearing)return;
        int selected=javascript?0:jsLockedOrigin!=null?2:1;
        new AlertDialog.Builder(this).setTitle("JavaScript").setSingleChoiceItems(JS_MODES,selected,(d,i)->{
            d.dismiss();if(i==selected)return;
            final String url=current;
            String origin=originOf(url);
            if(i==2&&origin==null){Toast.makeText(this,"Abra um site HTTPS primeiro.",Toast.LENGTH_SHORT).show();return;}
            new AlertDialog.Builder(this).setTitle(JS_MODES[i])
                .setMessage(i==2?"Abre o site em uma nova sessão sem JavaScript. Navegação para outras origens será recusada até você sair deste modo. A regra não é salva.":"Abre uma nova sessão com esta configuração. Sites podem deixar de funcionar.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",(x,y)->{
                    jsLockedOrigin=i==2?origin:null;javascript=i==0;
                    newSession();if(origin!=null)navigate(url);
                }).show();
        }).setNegativeButton("Cancelar",null).show();
    }
    private void newSession(){
        if(runtime==null||clearing||!blockerReady)return;
        closeSession();
        canBack=false; canForward=false;
        current="about:blank"; address.setText(""); progress.setProgress(0); blockedEvents=0;
        showHome(true);updateProtection();
        session=new GeckoSession(new GeckoSessionSettings.Builder().usePrivateMode(true).useTrackingProtection(true).allowJavascript(javascript).build());
        session.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
            @Override public void onLocationChange(GeckoSession s,String url,List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean gesture){
                if(s!=session)return; current=url==null?"about:blank":url;
                showHome(current.equals("about:blank"));if(!address.hasFocus())address.setText(current.equals("about:blank")?"":current.equals(diagnosticUri)?"Diagnóstico local":current);
            }
            @Override public void onCanGoBack(GeckoSession s,boolean value){if(s==session){canBack=value;}}
            @Override public void onCanGoForward(GeckoSession s,boolean value){if(s==session){canForward=value;}}
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,LoadRequest request){
                String scheme=Uri.parse(request.uri).getScheme();
                if(jsLockedOrigin!=null && !"about:blank".equals(request.uri) && !jsLockedOrigin.equals(originOf(request.uri)))return GeckoResult.fromValue(AllowOrDeny.DENY);
                if("https".equalsIgnoreCase(scheme)||"about:blank".equals(request.uri)||request.uri.equals(diagnosticUri))return null;
                return GeckoResult.fromValue(AllowOrDeny.DENY);
            }
        });
        session.setContentBlockingDelegate(new ContentBlocking.Delegate(){
            @Override public void onContentBlocked(GeckoSession s,ContentBlocking.BlockEvent event){if(s==session){blockedEvents++;}}
        });
        session.setProgressDelegate(new GeckoSession.ProgressDelegate(){
            @Override public void onPageStart(GeckoSession s,String url){if(s==session){blockedEvents=0;if(!"about:blank".equals(url))showHome(false);progress.setVisibility(View.VISIBLE);progress.setProgress(5);}}
            @Override public void onProgressChange(GeckoSession s,int p){if(s==session)progress.setProgress(p);}
            @Override public void onPageStop(GeckoSession s,boolean success){if(s==session){progress.setProgress(0);progress.setVisibility(View.GONE);updateProtection();if(!success)Toast.makeText(MainActivity.this,"Não foi possível carregar a página.",Toast.LENGTH_SHORT).show();}}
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
        if(jsLockedOrigin!=null&&!jsLockedOrigin.equals(originOf(value))){
            final String destination=value;
            new AlertDialog.Builder(this).setTitle("Sair do site isolado?").setMessage("Para abrir outra origem, será criada uma sessão com JavaScript permitido.").setNegativeButton("Cancelar",null).setPositiveButton("Abrir",(d,w)->{jsLockedOrigin=null;javascript=true;newSession();navigate(destination);}).show();return;
        }
        showHome(false);address.setText(value); address.clearFocus(); browser.requestFocus();
        ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        session.loadUri(value);
    }
    private void closeSession(){
        if(session!=null){browser.releaseSession();session.close();session=null;}
    }
    private void resetSession(Runnable after){
        if(runtime==null||clearing)return;
        clearing=true;closeSession();showHome(true);address.setText("");state.setText("Limpando dados do motor…");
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
    private void testsMenu(){
        String[] items={"Kuber Studio","EFF Cover Your Tracks","BrowserLeaks · Canvas","BrowserLeaks · WebRTC","Teste de IP e DNS","Diagnóstico local"};
        new AlertDialog.Builder(this).setTitle("Laboratório").setItems(items,(d,i)->{
            switch(i){
                case 0:navigate(TEST);break;
                case 1:navigate("https://coveryourtracks.eff.org/");break;
                case 2:navigate("https://browserleaks.com/canvas");break;
                case 3:navigate("https://browserleaks.com/webrtc");break;
                case 4:navigate("https://ipleak.net/");break;
                case 5:diagnostic();break;
            }
        }).setNegativeButton("Fechar",null).show();
    }
    private void menu(){
        PopupMenu menu=new PopupMenu(this,findViewById(R.id.hpb_menu));
        menu.getMenu().add(0,1,0,"Voltar").setEnabled(canBack);
        menu.getMenu().add(0,2,1,"Avançar").setEnabled(canForward);
        menu.getMenu().add(0,3,2,"Início");
        menu.getMenu().add(0,4,3,"Privacidade");
        menu.getMenu().add(0,5,4,"Laboratório");
        menu.getMenu().add(0,6,5,"VPN do Android");
        menu.getMenu().add(0,7,6,"Sobre o HPB");
        menu.setOnMenuItemClickListener(item->{
            switch(item.getItemId()){
                case 1:if(session!=null&&canBack)session.goBack();break;
                case 2:if(session!=null&&canForward)session.goForward();break;
                case 3:if(session!=null)session.loadUri("about:blank");break;
                case 4:privacyPanel();break;
                case 5:testsMenu();break;
                case 6:try{startActivity(new Intent(Settings.ACTION_VPN_SETTINGS));}catch(Exception e){Toast.makeText(this,"Abra VPN nas configurações do Android.",Toast.LENGTH_SHORT).show();}break;
                case 7:new AlertDialog.Builder(this).setTitle("HS Privacy Browser").setMessage("0.5.0-dev · by HS_Artist\n\nGeckoView 162 por padrão. Aplicativo experimental. Filtros e rotas ainda precisam de auditoria de rede.").setPositiveButton("OK",null).show();break;
            }return true;
        });menu.show();
    }
    private void goBackOrFinish(){if(canBack&&session!=null)session.goBack();else finish();}
    // Android 13+ usa OnBackInvokedDispatcher; Android 8–12 usa o callback legado.
    @SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed(){goBackOrFinish();}
    @Override protected void onDestroy(){closeSession();super.onDestroy();}
}
