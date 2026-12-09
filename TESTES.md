# Matriz de validação — 0.1.0-dev

Nenhuma linha abaixo representa teste executado. São hipóteses que precisam ser conferidas no aparelho. A demonstração Kuber não apresenta necessariamente todos os itens ou uma nota formal de aprovação.

| Superfície | Meta | Estado |
|---|---|---|
| Canvas 2D | RFP reduz exposição de pixels reais | Pendente |
| Web Audio | RFP reduz precisão/estabilidade identificável | Pendente |
| WebGL/WebGPU | Indisponível pela configuração | Pendente |
| Fontes | Limitação nativa pelo RFP | Pendente |
| Fuso horário | Padronização pelo RFP | Pendente |
| Tela/DPR | Redução da precisão pelo RFP; letterboxing a confirmar no Android | Pendente |
| CPU, RAM, user agent | Redução de entropia pelo RFP; sem inventar perfis | Pendente |
| WebRTC | Sem PeerConnection funcional | Pendente |
| Sensores/bateria/localização | Restringidos por preferências/ausência de permissões | Pendente |
| Cookies de terceiros | Bloqueados | Pendente |
| Cookies de primeira parte | Funcionam na sessão privada | Pendente |
| Referer entre origens | Restringido; confirmar cabeçalhos | Pendente |
| IP público/ISP/localização por IP | Expostos sem intermediário | Limitação arquitetural |
| TLS/HTTP fingerprint | Motor Gecko identificável | Limitação arquitetural |
| JavaScript/funcionalidade | Página continua executando sem adulterar o relatório | Pendente |

Critério de progresso: medir dados reais expostos e estabilidade do fingerprint, não apenas contar valores vazios. Se o teste apresentar resultados estáveis para um grupo comum de navegadores, isso pode ser melhor que uma combinação única de valores falsos. Comparar com Tor Browser, Firefox RFP e Firefox padrão.
