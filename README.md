# HS Privacy Browser (HPB)

**0.2.0-dev · by HS_Artist**

Protótipo Android em português, baseado em GeckoView. A versão reúne privacidade nativa e opções de rede. Não é Tor Browser e não deve ser utilizado como navegador principal antes da atualização de segurança e dos testes de vazamento.

## Compilar
JDK 17, Gradle 9.3.1, SDK 36. `gradle :app:assembleDebug`. A versão do motor é fixa; use `-PgeckoVersion=...` para testar outra versão. O Actions usa GeckoView 150 fixado. As tentativas com 155 e 161 exigiram SDK 37, indisponível no ambiente de CI testado. A atualização do motor permanece pendente; não use esta versão experimental para navegação sensível.

## Perfis
- Equilibrado: FPP, isolamento de terceiros, JavaScript e WebGL disponíveis.
- Avançado (padrão): RFP, letterboxing, bloqueio de cookies de terceiros e WebGL.
- Máximo: RFP e restrição de referer entre origens. Não ativa Tor automaticamente.
- Todos: sessão privada, HTTPS, GPC, bloqueio de rastreadores estrito, restrição de permissões, tentativa de proteção contra bounce tracking e desativação de prefetch.
- Preferências internas precisam ser confirmadas na versão do motor; não há alterações específicas para um site de teste.

## Rede
No menu, configure conexão direta/VPN Android, SOCKS5 manual sem autenticação (IPv4/domínio), ou Orbot local em 127.0.0.1:9050. Orbot é externo e deve estar ativo com o proxy SOCKS nessa porta. Alternativamente, use VPN do Orbot ou outra VPN Android e selecione conexão direta/VPN Android. DNS do sistema é o padrão; DoH estrito Cloudflare ou Quad9 é opcional na conexão direta. Quando SOCKS estiver selecionado, desabilitamos DoH e solicitamos resolução remota pelo SOCKS. Preferências de fallback direto e HTTP/3 são desativadas no proxy. Essas configurações não demonstram ausência de vazamentos, nem protegem o tráfego de outros aplicativos. O IP público permanece visível sem VPN/proxy. DoH não oculta IP. Para proteção de rede pelo sistema, configure VPN sempre ativa e bloquear conexões sem VPN quando suportado; o HPB não implementa um kill switch próprio.

Salvar configuração encerra a sessão, solicita limpeza ao motor e fecha o aplicativo; abra novamente para aplicar as preferências de inicialização. O menu também permite limpar os dados sem alterar a configuração. Não há garantia de eliminação forense. Diagnóstico local não solicita conexão externa e exibe leituras do motor; não prova anonimato nem mede diretamente todo o tráfego interno. Testes externos são opcionais e podem registrar IP/fingerprint.

## Segurança e limitações
Não há Tor embutido, extensão de proxy, autenticação SOCKS, integração ECH verificada ou auditoria de tráfego. O APK debug de diferentes execuções pode usar chaves diferentes; caso Android recuse a atualização, desinstale a versão anterior (apaga seus dados) e instale a nova. Consulte TESTES.md antes de confiar nas proteções.

Referências: https://source.firefox.dev/docs/mobile/android/geckoview/consumer/automation.html ; https://source.firefox.dev/docs/networking/dns/dns-over-https-trr.html ; https://source.firefox.dev/docs/toolkit/components/antitracking/anti-tracking/etp-matrix/index.html ; https://firefox-admin-docs.mozilla.org/reference/policies/proxy/
