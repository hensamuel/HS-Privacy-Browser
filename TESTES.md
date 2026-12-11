# Validação — 0.3.0-dev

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
