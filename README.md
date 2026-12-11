# HS Privacy Browser (HPB)
**0.5.0-dev · by HS_Artist**

Navegador Android experimental em português, baseado no GeckoView. A interface segue uma identidade HS contida: roxo quase preto, alto contraste, ícones monocromáticos, raio de 8 dp, uma barra de endereço e controles de privacidade agrupados. Não é Tor Browser.

## Compilar
JDK 17, Gradle 9.3.1, AGP 9.1.1, SDK 37.0 (`platforms;android-37.0`). `gradle :app:assembleDebug`. GeckoView 162.0.20261204170453 é o padrão, validado no aparelho na 0.4.0-dev. CI publica somente o motor moderno. Gecko 150 não é mais distribuído no CI.

## Navegação
Escudo na barra abre controles de perfil, JavaScript, rede e nova identidade. Menu agrupa navegação e laboratório. A tela inicial é nativa, sem conexão externa. Ações de voltar e avançar ficam no menu; gesto do Android continua disponível. A troca de perfil limpa a sessão e fecha o app; reabra para aplicar.

JavaScript tem três modos: permitido, bloqueado na sessão, bloqueado em um site em sessão isolada. O terceiro usa nova GeckoSession sem JavaScript e recusa navegações para outras origens HTTPS; sair digitando outro endereço exige confirmação para criar uma sessão com JavaScript. Não é uma lista persistente de permissões por site. A configuração não modifica a página nem garante isolamento completo de armazenamento por origem. JS pode impedir carregamento de sites. Laboratório requer JS permitido.

## Privacidade
- Equilibrado: FPP, isolamento de terceiros, WebGL/áudio.
- Avançado: RFP, letterboxing, WebGL bloqueado, temporizadores ~33 ms.
- Máximo: RFP, WebGL/áudio e cookies bloqueados, temporizadores 100 ms, restrições de armazenamento, service workers e Resource Timing. Pode quebrar logins e jogos.
- Todos: GPC, sessão privada, HTTPS, WebRTC, Wake Lock e MIDI desativados, ETP estrito, limpeza ao iniciar e nova identidade. A limpeza não altera o IP.
- Extensão interna WebRequest, lista própria ampliada de domínios de anúncios/analytics, bloqueio de endereços locais literais e nomes locais. Sem listas baixadas em tempo de execução, telemetria ou filtros cosméticos. Filtros não cobrem todo rastreamento; DNS rebinding exige validação do LNA e captura de rede. O contador ETP não mede cancelamentos da extensão.

## Rede
Conexão direta/VPN Android, SOCKS5 experimental, Orbot externo 127.0.0.1:9050. DoH opcional Cloudflare/Quad9 em modo direto. Proxy solicita DNS remoto e desativa HTTP3 e fallback direto. Nenhuma garantia contra vazamentos; não há kill switch próprio nem Tor embutido. Para bloqueio no sistema, configure VPN sempre ativa e bloquear conexões sem VPN. IP de conexão permanece visível sem VPN/proxy. O indicador de VPN não é auditoria de rota.

## Validação
Gecko 162 foi compilado e os três perfis e JS Off foram testados na 0.4.0-dev. A 0.5.0-dev necessita nova validação de interface, filtros, JS isolado, persistência e rede. Diagnóstico local sem conexão; a origem data: não representa armazenamento HTTPS. APKs debug podem ter assinaturas diferentes. Não usar para dados sensíveis antes de validação.

Pesquisa: [Kuber Mehta / cookie](https://github.com/Kuberwastaken/cookie). A raridade do Kuber é ilustrativa, não uma medição populacional. Nenhuma regra específica para enganar o teste. Ver TESTES.md.
