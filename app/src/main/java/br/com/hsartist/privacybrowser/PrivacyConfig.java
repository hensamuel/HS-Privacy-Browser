package br.com.hsartist.privacybrowser;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** Immutable startup configuration. Preferences never accept arbitrary YAML. */
final class PrivacyConfig {
    static final String[] PROFILES = {"Equilibrado", "Avançado", "Máximo"};
    static final String[] ROUTES = {"Conexão direta / VPN Android", "SOCKS5 manual (experimental)", "Orbot SOCKS5 local (experimental)"};
    static final String[] DNS = {"DNS do sistema", "DoH Cloudflare, sem fallback", "DoH Quad9, sem fallback"};
    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9][A-Za-z0-9.\\-]{0,252}");
    final int profile, route, dns, port;
    final String host;
    PrivacyConfig(int profile,int route,int dns,String host,int port) {
        if(profile<0||profile>=PROFILES.length||route<0||route>=ROUTES.length||dns<0||dns>=DNS.length)
            throw new IllegalArgumentException("Perfil inválido");
        if(route==1 && (!HOST.matcher(host).matches() || port<1 || port>65535))
            throw new IllegalArgumentException("Informe host IPv4 ou domínio e porta entre 1 e 65535");
        this.profile=profile;this.route=route;this.dns=dns;this.host=host;this.port=port;
    }
    static PrivacyConfig read(Context c) {
        SharedPreferences p=c.getSharedPreferences("privacy",Context.MODE_PRIVATE);
        return new PrivacyConfig(p.getInt("profile",1),p.getInt("route",0),p.getInt("dns",0),p.getString("host","127.0.0.1"),p.getInt("port",9050));
    }
    boolean save(Context c) {
        return c.getSharedPreferences("privacy",Context.MODE_PRIVATE).edit()
            .putInt("profile",profile).putInt("route",route).putInt("dns",dns)
            .putString("host",host).putInt("port",port).commit();
    }
    String status() {
        return PROFILES[profile]+" • "+(route==0 ? "IP não ocultado pelo HPB" : "SOCKS configurado; rota não verificada");
    }
    private static void pref(StringBuilder b,String key,Object value) {
        b.append("  ").append(key).append(": ");
        if(value instanceof String)b.append('"').append(value).append('"');else b.append(value);
        b.append('\n');
    }
    File write(Context c) throws IOException {
        StringBuilder b=new StringBuilder();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getAssets().open("privacy.yaml"),StandardCharsets.UTF_8))){
            String line;while((line=r.readLine())!=null)b.append(line).append('\n');
        }
        boolean rfp=profile!=0;
        pref(b,"privacy.resistFingerprinting",rfp);
        pref(b,"privacy.resistFingerprinting.pbmode",rfp);
        pref(b,"privacy.resistFingerprinting.letterboxing",rfp);
        pref(b,"privacy.fingerprintingProtection",!rfp);
        pref(b,"privacy.fingerprintingProtection.pbmode",!rfp);
        pref(b,"webgl.disabled",rfp);
        pref(b,"dom.webgpu.enabled",false);
        pref(b,"network.http.referer.XOriginPolicy",profile==2?2:0);
        pref(b,"privacy.reduceTimerPrecision",true);
        // No perfil equilibrado, a mesma preferência também limita o relógio sem RFP.
        // RFP já reduz a resolução a pelo menos ~16,67 ms. Máximo aumenta a janela.
        pref(b,"privacy.resistFingerprinting.reduceTimerPrecision.microseconds",profile==2?100000:profile==1?33333:1000);
        pref(b,"dom.webaudio.enabled",profile!=2);
        pref(b,"dom.storage.enabled",profile!=2);
        pref(b,"dom.serviceWorkers.enabled",profile!=2);
        pref(b,"dom.enable_resource_timing",profile!=2);
        if(route!=0){
            pref(b,"network.proxy.type",1);
            pref(b,"network.proxy.socks",route==2?"127.0.0.1":host);
            pref(b,"network.proxy.socks_port",route==2?9050:port);
            pref(b,"network.proxy.socks_version",5);
            pref(b,"network.proxy.socks_remote_dns",true);
            pref(b,"network.proxy.socks5_remote_dns",true);
            pref(b,"network.proxy.no_proxies_on","");
            pref(b,"network.trr.mode",5);
            pref(b,"network.http.http3.enable",false);
        }else{
            pref(b,"network.proxy.type",0);
            pref(b,"network.trr.mode",dns==0?5:3);
            if(dns!=0){
                pref(b,"network.trr.uri",dns==1?"https://cloudflare-dns.com/dns-query":"https://dns.quad9.net/dns-query");
                pref(b,"network.trr.bootstrapAddress",dns==1?"1.1.1.1":"9.9.9.9");
            }
        }
        File dest=new File(c.getFilesDir(),"privacy.yaml");
        try(OutputStream out=new FileOutputStream(dest)){out.write(b.toString().getBytes(StandardCharsets.UTF_8));}
        return dest;
    }
}
