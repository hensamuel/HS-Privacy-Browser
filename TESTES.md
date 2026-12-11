# Validação — 0.2.0-dev

Estado inicial: nenhum teste de execução desta versão confirmado. A 0.1.0-dev compilou e o usuário relatou CPU, arquitetura, GPU e resolução diferentes dos dados reais. Isso não prova anonimato.

| Caso | Resultado esperado |
|---|---|
| Compilar cada motor e analisar Lint | APK e relatório separados, registrar erros |
| Iniciar app sem rede | Interface e diagnóstico local funcionam |
| Alterar perfil e reabrir | Configuração persistida e aplicada no novo processo |
| Repetir diagnóstico e Kuber | Registrar RFP/FPP, Canvas, CPU, GPU, tela, fuso e diferenças entre origens |
| Login e cookies | Testar primeira parte, bloqueio/partição de terceiros e redirecionamentos |
| Limpar dados com site aberto | Sessão fecha; cookies e storage não retornam após sucesso |
| DoH estrito | Testar DNS com e sem servidor disponível; registrar tráfego DNS fora do DoH e exceções |
| Orbot/SOCKS ativo | IP de saída e DNS conferidos externamente; capturar tráfego no roteador ou ambiente de teste |
| SOCKS desligado antes e durante navegação | Solicitações devem falhar; confirmar ausência de conexão direta com captura de tráfego |
| VPN sempre ativa + bloqueio sem VPN | Testar desconexão, reinício e troca Wi-Fi/dados móveis |
| Android 8–12 e 13+ | Botão/gesto voltar, tela, teclado e troca de orientação |

Não classificar proxy ou modo Máximo como seguro até testar DNS, HTTP, IPv6, conexões de fundo e troca de rede. Não desabilitar testes para obter aprovação.
