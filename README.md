# HS Privacy Browser (HPB)

**0.4.0-dev · by HS_Artist**

Protótipo Android em português, baseado em GeckoView. A versão reúne privacidade nativa e opções de rede. Não é Tor Browser e não deve ser utilizado como navegador principal antes da atualização de segurança e dos testes de vazamento.

## Compilar
JDK 17, Gradle 9.3.1, SDK 36. `gradle :app:assembleDebug`. A versão do motor é fixa; use `-PgeckoVersion=...` para testar outra versão. O Actions usa GeckoView 150 fixado. As tentativas com 155 e 161 exigiram SDK 37, indisponível no ambiente de CI testado. A atualização do motor permanece pendente; não use esta versão experimental para navegação sensível.

## Perfis
- Equilibrado: FPP, isolamento de terceiros, JavaScript e WebGL disponíveis.
- Avançado (padrão): RFP, letterboxing, bloqueio de cookies de terceiros e WebGL.
- Máximo: RFP, temporizadores de 100 ms, rejeição de cookies e dados de sites, desativação de Web Audio, DOM storage, service workers e Resource Timing. Pode quebrar sites, logins e jogos. Não ativa Tor automaticamente.
- Todos: sessão privada, HTTPS, GPC, bloqueio de rastreadores estrito, restrição de permissões, tentativa de proteção contra bounce tracking e desativação de prefetch.
- Preferências internas precisam ser confirmadas na versão do motor; não há alterações específicas para um site de teste.

## Rede
No menu, configure conexão direta/VPN Android, SOCKS5 manual sem autenticação (IPv4/domínio), ou Orbot local em 127.0.0.1:9050. Orbot é externo e deve estar ativo com o proxy SOCKS nessa porta. Alternativamente, use VPN do Orbot ou outra VPN Android e selecione conexão direta/VPN Android. DNS do sistema é o padrão; DoH estrito Cloudflare ou Quad9 é opcional na conexão direta. Quando SOCKS estiver selecionado, desabilitamos DoH e solicitamos resolução remota pelo SOCKS. Preferências de fallback direto e HTTP/3 são desativadas no proxy. Essas configurações não demonstram ausência de vazamentos, nem protegem o tráfego de outros aplicativos. O IP público permanece visível sem VPN/proxy. DoH não oculta IP. Para proteção de rede pelo sistema, configure VPN sempre ativa e bloquear conexões sem VPN quando suportado; o HPB não implementa um kill switch próprio.

A cada criação da atividade, antes de carregar páginas, o HPB solicita a limpeza do motor; se falhar, não abre sessão. Recarregar a página não limpa a sessão. Nova identidade local descarta a aba e solicita limpeza total; não troca IP nem garante novo fingerprint.

Salvar configuração encerra a sessão, solicita limpeza ao motor e fecha o aplicativo; abra novamente para aplicar as preferências de inicialização. O menu também permite limpar os dados sem alterar a configuração. Não há garantia de eliminação forense. Diagnóstico local não solicita conexão externa e exibe leituras do motor; não prova anonimato nem mede diretamente todo o tráfego interno. Testes externos são opcionais e podem registrar IP/fingerprint.

## Segurança e limitações
Não há Tor embutido, extensão de proxy, autenticação SOCKS, integração ECH verificada ou auditoria de tráfego. O APK debug de diferentes execuções pode usar chaves diferentes; caso Android recuse a atualização, desinstale a versão anterior (apaga seus dados) e instale a nova. Consulte TESTES.md antes de confiar nas proteções.

Referências: https://source.firefox.dev/docs/mobile/android/geckoview/consumer/automation.html ; https://source.firefox.dev/docs/networking/dns/dns-over-https-trr.html ; https://source.firefox.dev/docs/toolkit/components/antitracking/anti-tracking/etp-matrix/index.html ; https://firefox-admin-docs.mozilla.org/reference/policies/proxy/

## Mudanças 0.4.0-dev
- LNA nativo configurado para bloquear acesso web à rede local e loopback; verificação de tráfego necessária, inclusive para DNS rebinding. Não bloqueamos a navegação por nomes específicos do Kuber.
- RFP com randomização nativa de Canvas e recusa de extração sem interação, temporizadores mais grosseiros (33 ms em Avançado, 100 ms em Máximo), Wake Lock e MIDI desativados. Compatibilidade e aplicação real das prefs ainda precisam ser testadas no Gecko 150.
- Laboratório local com comparação de duas medições, Canvas/emoji, áudio offline, matemática, DOM, Worker, GPU e amostragem de temporizador. A origem data: é opaca; não mede persistência em HTTPS, IP, DNS ou proteção real da rede local.
- Correções de Lint: tema compatível com API 26; supressão restrita ao check NotificationPermission no manifesto porque o app não solicita notificações. Não foi adicionada essa permissão.
- Testes estáticos de configuração e sintaxe JavaScript no CI. Para investigar SDK 37: `gradle -PhpbCompileSdk=37 -PgeckoVersion=VERSAO_PUBLICADA :app:assembleDebug` com SDK instalado. Não foi atualizada a dependência padrão nesta versão.

Referência de pesquisa (implementação independente): [Kuber Mehta / cookie](https://github.com/Kuberwastaken/cookie), especialmente src/persist.ts, src/probes/render.ts, src/probes/localnet.ts, src/probes/interactive.ts e src/infer/rarity.ts. Nenhuma tentativa de falsear a pontuação. Ver TESTES.md.

## 0.4.0-dev
- Seletor de perfil no cabeçalho; JS liga/desliga por sessão, não por origem. Trocar perfil descarta a sessão.
- Extensão interna WebRequest, autorizada em navegação privada antes de abrir uma sessão. Lista inicial de 27 domínios de publicidade/analytics; sem download de listas, telemetria ou filtro cosmético. Bloqueia endereços locais literais e nomes locais; não garante proteção contra DNS rebinding nem todos os protocolos. LNA nativo permanece ativo. Sem exceções LAN nesta versão. Contador ETP mede eventos do Gecko, não os cancelamentos da extensão.
- Indicador VPN consultado no Android, não auditoria de rota ou kill switch. Configure VPN sempre ativa + bloquear conexões sem VPN para proteção do sistema.
- Diagnóstico diferencia OfflineAudioContext ausente de renderização bem-sucedida; nos dois relatórios Máximo da 0.3 o hash de áudio estava ausente (correção da análise anterior).
- CI separado: Gecko 150/SDK36 como compatibilidade experimental e Gecko 162.0.20261204170453/SDK37 como candidato prioritário. Sem fallback silencioso e sem alteração de targetSdk. Motor 150 obsoleto: não usar para dados sensíveis.
- Referências: https://developer.android.com/about/versions/17/setup-sdk ; https://support.mozilla.org/en-US/kb/control-personal-device-local-network-permissions-firefox ; https://searchfox.org/firefox-main/source/mobile/android/geckoview/src/main/java/org/mozilla/geckoview/WebExtensionController.java
