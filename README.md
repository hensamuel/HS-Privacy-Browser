# HS Privacy Browser (HPB)

**0.1.0-dev · by HS_Artist**

Protótipo Android baseado em GeckoView, com sessão privada e redução de fingerprinting. JavaScript habilitado. A eficácia das preferências precisa ser validada no aparelho.

## Compilação

JDK 17, Gradle 8.13 e Android SDK 36. Execute `gradle :app:assembleDebug`. O GitHub Actions disponibiliza o APK debug como artefato. Não requer root.

O IP público e metadados de rede não são ocultados. Não substitui Tor ou VPN.

Teste: https://kuber.studio/cookie/
