# Validação — 0.5.0-dev

## Evidência de partida (0.2.0-dev)
Mesmo aparelho e rede: HPB 134 sinais / 26,6 bits, Firefox 143 / 26,8, Samsung Internet 160 / 27,0. HPB ocultou GPU, modelo, Android real, IP local e WebRTC; IP de conexão visível em todos. Primeira visita HPB não prova ausência de persistência. A raridade usa probabilidades aproximadas e independência simplificada no código de Kuber; não é medição populacional.

## Matriz de execução
| Caso | Verificação |
|---|---|
| Build e Lint | Testes estáticos, APK, relatório Lint; não confundir build com eficácia |
| Kuber: mesma aba, recarga | Retorno reconhecido é possível no mesmo contexto; registrar dados brutos |
| Kuber: nova identidade | Fechar aba, limpar dados, abrir nova sessão; nenhum identificador antigo deve retornar |
| Kuber: reinício do processo | Repetir sem limpar pelo Android; verificar persistência |
| Kuber: perfis | Comparar dados brutos de Canvas, emoji, áudio, DOM, worker, tempos e Wake Lock |
| Dois sites HTTPS controlados | Comparar fingerprints e consistência main/worker; testar cookies, localStorage, sessionStorage, IndexedDB, Cache Storage e window.name com tokens descartáveis |
| Rede local controlada | Testar fetch e WebSocket de origem pública para listener próprio local/loopback; confirmar ausência de pacotes com captura, inclusive DNS rebinding controlado; não confiar no heurístico do Kuber |
| Modo Máximo | Cookies e storage rejeitados; verificar Web Audio, service workers e logins quebrados |
| DNS e proxy | Testar IPv4/IPv6, DNS, troca de rede, SOCKS desligado; capturar tráfego |
| VPN lockdown | Testar interrupção, reinício e troca de conexão |
| Android 8–12 e 13+ | UI, orientação, teclado, gesto voltar |
| Diagnóstico offline | Comparar duas amostras, validar sintaxe e ausência de conexões; origem opaca não serve para validar armazenamento HTTPS |

Kuber usa cinco backends (localStorage, sessionStorage, IndexedDB, Cache Storage, window.name). Seu teste de portas usa tempos de conexão e não comprova bloqueio ou abertura de portas. A captura comportamental usa performance.now(), eventos de teclado/ponteiro e visibilidade; o HPB reduz a precisão, mas não impede observação dos eventos. Não alterar UA para uma versão falsa, não ocultar o GPC para reduzir a pontuação, não forçar resultados em domínios de teste. Não coletar dados pessoais no CI.

Status: mudanças de configuração e laboratório propostas para teste; validação em dispositivo e rede ainda pendente. Gecko 150 está desatualizado. Não usar para navegação sensível.

## Evidências da 0.3
Máximo, duas sessões: Canvas 97fe3b96 → bdc985a1; emoji 6e6eb0ab → b674c038; cookies false, storage usado 0, nenhuma visita reconhecida. Áudio ausente em ambos os relatórios (não comprova API desativada sem diagnóstico). Temporizadores de 100 ms na primeira sessão. Rede local não comprovada; IP público permanece visível.

## Novos testes
- CI: build separado SDK36 e SDK37, testes Node dos filtros, lint; preferir APK moderno quando validado.
- Verificar inicialização da extensão e bloqueio em janela privada com recurso HTTPS controlado, incluindo WebSocket local e redirecionamento. Confirmar por captura de rede, não só pela mensagem heurística do site. Resolver nomes públicos para IP privado em ambiente próprio para avaliar LNA.
- Testar bloqueio de publicidade e sites que usam analytics; lista pequena, sem promessa de bloqueio abrangente.
- Alternar JS no cabeçalho: recarregar e confirmar scripts bloqueados na sessão, inclusive após navegação; voltar a ativar para diagnóstico.
- Testar indicador de VPN ligado/desligado, sem confundir com proteção de tráfego. Confirmar proxy/DNS com captura.
- Laboratório: testar OfflineAudioContext ausente/renderizado/erro; comparar em duas sessões e origens HTTPS distintas.

## 0.5.0-dev — critérios novos
- Motor padrão Gecko 162/SDK 37.0; não distribuir fallback 150 no CI. Na 0.4.0-dev, ambos builds e lint passaram; no aparelho os três perfis e JS Off funcionaram. Máximo: cookies false, storage 0, áudio ausente e intervalos de 100 ms. Matemática/DOM estáveis; IP visível. Não inferir bloqueio de LAN do heurístico Kuber.
- Interface: testar portrait/paisagem, tela estreita, teclado, TalkBack, fonte ampliada, barra de endereço, menu, botão escudo, início e voltar/avançar. Ícones nativos com descrição e alvo 48 dp. Sem rodapé permanente ou botão de benchmark no cabeçalho.
- JS sessão isolada: testar site próprio com script e links same-origin, navegação para outra origem, redirect e voltar/avançar; confirmar JS permanece desativado e saída explícita cria sessão nova. Testar https com porta não padrão; sem regras persistentes. Testar modo global e reativação. Bloqueio de navegação depende do callback do motor e não é sandbox de rede.
- Lista ampliada: testar domínio exato/subdomínio, falso sufixo, navegação direta, recursos HTTP/HTTPS e WebSocket em ambiente controlado. Validar bloqueio no aparelho com servidor de teste e captura; não apenas testes Node. Lista curada manualmente, não substitui listas abrangentes.
- Retestar Kuber com mesma sequência, depois repetir em outra origem HTTPS controlada, separar estabilidade intra-sessão de variação entre sessões. Não confundir mudança de hash com anonimato. Nenhuma validação de execução da 0.5.0-dev realizada ainda.
