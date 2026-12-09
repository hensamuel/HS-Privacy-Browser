# HS Privacy Browser (HPB)

**0.1.0-dev · by HS_Artist**

Protótipo de navegador Android com GeckoView, sessão privada e preferências de redução de fingerprinting no motor. Não contém regras especiais para kuber.studio nem altera o resultado apresentado pelo site. JavaScript continua habilitado.

## Compilar

JDK 17, Gradle 9.3.1 e Android SDK 36. Abra a pasta no Android Studio ou execute `gradle :app:assembleDebug` na raiz. Não há Gradle Wrapper binário incluído; gere com `gradle wrapper --gradle-version 9.3.1` usando um Gradle compatível, ou use o Android Studio com distribuição Gradle 9.3.1. O fluxo `.github/workflows/android.yml` compila e publica o APK como artefato no GitHub Actions após subir o código a um repositório. O APK de desenvolvimento é assinado com chave debug. Não publique esta build como versão estável.

```sh
gradle :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

ARM64 (celulares como Galaxy A15) e x86_64 (emulador). Android 8 ou superior, sujeito aos requisitos do GeckoView. O aplicativo não precisa de root, VPN, acesso à localização, microfone ou câmera. A compilação requer acesso a Google Maven e Mozilla Maven.

## Perfil inicial

- GeckoView série 150 (seleção temporária da versão disponível para teste de compatibilidade); atualizar e retestar antes de distribuir.
- Preferências privadas, copiadas de `assets/privacy.yaml` antes da criação do runtime. A configuração força RFP global e privado, solicita letterboxing, desativa WebRTC, WebGL, WebGPU, APIs de bateria/rede/sensores e geolocalização. A aplicação efetiva de cada preferência depende da versão do motor.
- Cookies de terceiros bloqueados e sessão privada; cookies de primeira parte permitidos durante a sessão.
- Bloqueio de rastreadores estrito, GPC, remoção de parâmetros de rastreamento reconhecidos e restrição de Referer entre origens.
- Navegação HTTPS, sem ignorar erros de certificado. Nenhuma permissão de câmera/microfone/localização no manifesto. Popups e protocolos externos não implementados.
- UI nativa em português; navegador de uma sessão, sem histórico persistente próprio, abas, download, gerenciamento de senhas ou sincronização.

## Validação no aparelho

1. Abra o aplicativo, toque em **Teste**. Capture a página inteira, inclusive falhas e valores ainda reais. Compare com Firefox ou outro navegador na mesma rede.
2. Recarregue, depois use menu > Reiniciar sessão privada; repita o teste e compare os valores. Verifique também após reiniciar o app e alternar retrato/paisagem. O reinício de sessão não equivale a mudança de IP nem garante limpeza de todos os dados do motor.
3. Teste EFF Cover Your Tracks, BrowserLeaks Canvas e WebRTC no menu. Verifique se JavaScript, navegação, busca e páginas comuns funcionam. Não confunda API indisponível com anonimato.
4. Verifique a leitura do YAML pelo GeckoView no log. Alguns builds podem não emitir todos os detalhes. O log não demonstra por si só a eficácia de cada preferência.

```sh
adb logcat -d -s GeckoRuntime GeckoDebugConfig GeckoConsole
```

Consulte `TESTES.md` para a matriz de resultados esperados e ainda não validados.

## Limitações

Não existe garantia de passar 100% em um site de demonstração: ele pode mostrar a IP pública, dados derivados dela, características padronizadas, indícios de RFP ou informações do próprio protocolo. Sem uma rede intermediária (VPN/Tor), o servidor de destino vê o IP de saída. Mesmo com uma VPN, não há garantia de anonimato. Bloquear APIs também pode tornar um navegador incomum e prejudicar sites. O projeto não altera TLS, não implementa proxy e não possui proteção contra todos os canais laterais. Preferências internas podem mudar. O código ainda não foi compilado nem executado em Android neste ambiente.

Referências: https://kuber.studio/cookie/ ; https://support.mozilla.org/en-US/kb/resist-fingerprinting ; https://source.firefox.dev/docs/mobile/android/geckoview/consumer/automation.html ; https://mozilla.github.io/geckoview/
