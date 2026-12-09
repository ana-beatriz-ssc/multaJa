# Arquitetura do MultaJá

## Visão geral

```mermaid
flowchart LR
    B["Navegador · React"]
    subgraph REDE["Docker Compose · rede multaja-net"]
        F["frontend · Nginx :80"]
        G["gateway :8080"]
        E["eureka-server :8761"]
        A["auth-service :8081"]
        N["notificacao-service :8082"]
        C["contestacao-service :8083"]
        AD[("db-auth · PostgreSQL")]
        ND[("db-notificacao · PostgreSQL")]
        CD[("db-contestacao · PostgreSQL")]
    end
    B -->|"HTML / JS / CSS e /api · host :3000"| F
    F -->|"proxy /api · X-Forwarded-For"| G
    G -->|"lb://auth-service"| A
    G -->|"lb://notificacao-service"| N
    G -->|"lb://contestacao-service"| C
    N -->|"OpenFeign + Resilience4j"| A
    C -->|"OpenFeign + Resilience4j"| N
    A -->|"JPA"| AD
    N -->|"JPA"| ND
    C -->|"JPA"| CD
    G -.->|"registro / consulta"| E
    A -.->|"registro"| E
    N -.->|"registro"| E
    C -.->|"registro"| E
```

O navegador baixa a aplicação React do Nginx e faz as chamadas de API em `/api` no próprio Nginx, que as repassa ao gateway acrescentando o IP real do cliente no `X-Forwarded-For`. O Eureka só fornece o catálogo de instâncias: o gateway e os clientes Feign usam os nomes lógicos (`lb://auth-service` etc.) e o Spring Cloud LoadBalancer escolhe a instância. As requisições de negócio não passam pelo Eureka.

O Compose publica apenas as portas 3000 (frontend, aberta à rede local, inclusive para celulares), 8080 (gateway, só em `127.0.0.1`, para Postman e scripts na própria máquina) e 8761 (painel do Eureka). Os microsserviços e os bancos ficam acessíveis somente dentro da rede `multaja-net`. Cada serviço tem o próprio banco e o próprio volume; nenhum serviço lê o banco de outro.

## Organização do código

O projeto segue o modelo Gradle multiprojeto apresentado nas aulas:

| Módulo | Conteúdo |
|---|---|
| `api` | Contratos compartilhados: DTOs, enums de status, cabeçalhos e a regra de prazo (`PrazoContestacao`) |
| `util` | Código transversal: tratamento global de exceções, JWT, leitura do usuário autenticado, token interno e tradução de falhas Feign |
| `microservices/auth-service` | Login, usuários e unidades (seed) |
| `microservices/notificacao-service` | Registro, listagem, filtros, edição, exclusão e transições de status das notificações |
| `microservices/contestacao-service` | Contestações, prazo, decisão do administrador |
| `spring-cloud/eureka-server` | Service discovery |
| `spring-cloud/gateway` | Entrada única, limite de requisições por IP, validação do JWT, bloqueio das rotas internas |
| `frontend` | React + Vite + TypeScript servido pelo Nginx |

Dentro de cada microssserviço as camadas são `controller → service → repository`, com `entity` para o mapeamento JPA, `dto` para entrada e saída e `client` para as chamadas a outro serviço. Os controllers só recebem, validam (`@Valid`) e devolvem; as regras de perfil, posse, prazo e status ficam nos services. Nenhuma entidade é devolvida diretamente pela API.

## Tecnologias

| Parte | Tecnologia |
|---|---|
| Serviços | Java 17, Spring Boot 3.3, Spring Web, Spring Data JPA, Bean Validation |
| Spring Cloud | 2023.0: Netflix Eureka, Spring Cloud Gateway (com limite de requisições por IP), OpenFeign, LoadBalancer |
| Resiliência | Resilience4j (circuit breaker com fallback nos clientes Feign) |
| Segurança | JWT (jjwt 0.12, HS256), senhas com BCrypt |
| Persistência | PostgreSQL 16, um banco por microsserviço |
| Frontend | React 18, Vite, TypeScript, Nginx |
| Build e execução | Gradle multiprojeto, Dockerfiles multi-stage, Docker Compose |
| Testes | JUnit 5, Mockito, AssertJ; script `curl` ponta a ponta |

## Comunicação entre as partes

| Origem | Destino | Como | Para quê |
|---|---|---|---|
| Frontend | gateway | REST/JSON com `Authorization: Bearer`, via proxy do Nginx | Todas as operações |
| gateway | auth-service | `lb://auth-service` | `/api/auth/**`, `/api/unidades` |
| gateway | notificacao-service | `lb://notificacao-service` | `/api/notificacoes/**` |
| gateway | contestacao-service | `lb://contestacao-service` | `/api/contestacoes/**` |
| notificacao-service | auth-service | OpenFeign + circuit breaker | `GET /unidades/{id}`: proprietário e identificação da unidade ao registrar |
| contestacao-service | notificacao-service | OpenFeign + circuit breaker | `GET /notificacoes/{id}` (dono, status, data de registro) e `PATCH /notificacoes/{id}/status` |

## Identidade e controle de acesso

1. `POST /api/auth/login` é a única rota pública. O auth-service confere o hash BCrypt e emite um JWT com `sub` (id do usuário), `nome`, `perfil` e, para o proprietário, a lista de `unidades`. A validade é de 8 horas.
2. O gateway valida assinatura e expiração em todas as outras rotas (401 se ausente, inválido ou expirado), **remove** qualquer cabeçalho `X-Usuario-*` ou `X-Token-Interno` enviado pelo cliente e grava `X-Usuario-Id`, `X-Usuario-Perfil` e `X-Usuario-Unidades` a partir do token.
3. Nos serviços, `UsuarioAutenticadoResolver` transforma esses cabeçalhos no parâmetro `UsuarioAutenticado` dos controllers. Os services verificam o perfil (`exigirPerfil`) e a posse da unidade (`possuiUnidade`) antes de qualquer operação. Por isso o proprietário só vê as próprias notificações mesmo que tente filtrar por outra unidade.
4. **Rotas internas.** `PATCH /notificacoes/{id}/status` e `GET /unidades/{id}` são usadas apenas entre serviços. Elas têm duas proteções: o gateway responde 404 para esses caminhos, e os métodos anotados com `@UsoInterno` exigem o cabeçalho `X-Token-Interno` (comparado em tempo constante). Os clientes Feign enviam esse cabeçalho automaticamente (`EnvioTokenInternoInterceptor`). O valor vem da variável `TOKEN_INTERNO`.

## Fluxo da contestação

1. O administrador registra a notificação (`POST /api/notificacoes`). O notificacao-service consulta a unidade no auth-service, copia o proprietário e a identificação e grava com status **Pendente** (201). Proprietário tentando registrar: 403. Unidade inexistente: 404. auth-service fora do ar: 503.
2. O proprietário contesta (`POST /api/contestacoes`). O contestacao-service lê a notificação e verifica, nesta ordem: posse da unidade (403), contestação já existente (409), status Pendente (422) e prazo (422). O prazo vai até 23h59min59s do 5º dia corrido após o registro, no fuso de Brasília.
3. A contestação é gravada como **Aguardando análise** e o serviço pede ao notificacao-service a mudança para **Contestada**. Se essa chamada falhar, a contestação gravada é apagada e a resposta é 503: o sistema nunca fica com uma contestação aceita e a notificação ainda Pendente. A coluna `notificacao_id` é única, então duas contestações simultâneas para a mesma notificação também não passam.
4. O administrador vê a notificação e a contestação no detalhe (`GET /api/notificacoes/{id}` + `GET /api/contestacoes/notificacao/{id}`; o frontend junta as duas respostas).
5. O administrador responde (`PUT /api/contestacoes/{id}/resposta`) com `ACEITAR` ou `REJEITAR` (justificativa obrigatória ao rejeitar: 400). A linha da contestação é lida com bloqueio pessimista, então duas respostas simultâneas são serializadas e a segunda recebe 409. A contestação vira **Aceita** ou **Rejeitada** e a notificação vira **Encerrada**. Se a chamada ao notificacao-service falhar, a transação local é desfeita e a resposta é 503.
6. O proprietário vê o resultado e a justificativa no detalhe da notificação.

Transições de status aceitas pelo notificacao-service: `PENDENTE → CONTESTADA → ENCERRADA`. Qualquer outra retorna 409.

## Edição e exclusão de notificações

Além do escopo mínimo, o administrador pode corrigir ou remover uma notificação **enquanto ela estiver Pendente**, completando o CRUD:

- `PUT /api/notificacoes/{id}` troca unidade, tipo, descrição e data da ocorrência, com as mesmas validações do registro. Se a unidade mudar, o proprietário é consultado de novo no auth-service. A data de registro não muda, então o prazo de contestação continua o mesmo.
- `DELETE /api/notificacoes/{id}` remove a notificação (204).
- Proprietário: 403. Notificação Contestada ou Encerrada: 409, porque depois de contestada ela precisa continuar como o proprietário a viu.
- Edição, exclusão e mudança de status leem a linha com bloqueio pessimista, então não se atropelam. Se o administrador excluir a notificação enquanto o proprietário contesta, a chamada de mudança de status recebe 404 e o contestacao-service desfaz a contestação, como em qualquer outra falha.

## Limite de requisições

O gateway barra o excesso de requisições antes de validar o token (`FiltroLimiteRequisicoes`, ordem -200), como visto na Aula 04 ("bloqueia excesso de cliques na porta de entrada"):

| Limite | Padrão | Variável |
|---|---|---|
| Requisições por IP, em qualquer rota | 120 por minuto | `LIMITE_REQUISICOES_POR_MINUTO` |
| Logins com senha errada (401) por IP | 5 por minuto | `LIMITE_FALHAS_LOGIN_POR_MINUTO` |

Acima do limite a resposta é **429** com o cabeçalho `Retry-After` e a mensagem no formato padrão. O algoritmo é um balde de fichas: as fichas voltam aos poucos, sem esperar a virada do minuto. Logins certos não gastam o limite de falhas, então só quem erra a senha várias vezes é bloqueado. Enquanto o bloqueio dura, até a senha certa recebe 429; ele termina sozinho após alguns segundos.

O IP vem da última entrada do `X-Forwarded-For`, que é a que o Nginx acrescenta. As anteriores podem ter sido inventadas pelo cliente e são ignoradas. Por isso a porta 8080 do gateway só aceita conexões da própria máquina: quem está na rede só alcança a API pelo Nginx.

## Tratamento de erros

Todos os serviços usam o `TratadorGlobalExcecoes` do módulo `util`, que devolve `{status, mensagem, timestamp}`. Nas chamadas Feign, erros 4xx do serviço remoto são repassados com o mesmo status e mensagem (por exemplo, 404 de notificação inexistente); falhas de rede, 5xx e circuito aberto viram 503 com a mensagem "Serviço temporariamente indisponível". O fallback nunca devolve dados inventados.

## Rastreabilidade dos requisitos

| Requisito | Onde está |
|---|---|
| RF-A01 Login do administrador | auth-service `POST /auth/login`; JWT validado no gateway; 401 em credenciais inválidas |
| RF-A02 Registro de notificação | notificacao-service `POST /notificacoes`; status inicial Pendente; proprietário obtido do auth-service |
| RF-A03 Listagem com filtros | notificacao-service `GET /notificacoes?unidadeId=&status=`; campo `contestacaoAberta` |
| RF-A04 Detalhe com contestação | `GET /notificacoes/{id}` + `GET /contestacoes/notificacao/{id}`; tela `AdminDetalhe` |
| RF-A05 Resposta à contestação | contestacao-service `PUT /contestacoes/{id}/resposta`; encerra a notificação |
| RF-P01 Login do proprietário | auth-service `POST /auth/login`; unidades no token |
| RF-P02 Notificações das suas unidades | filtro por `X-Usuario-Unidades` no `NotificacaoService`; 403 para outras unidades |
| RF-P03 Contestação no prazo | contestacao-service `POST /contestacoes`; `PrazoContestacao`; uma por notificação |
| RF-P04 Acompanhamento do resultado | `GET /contestacoes/notificacao/{id}`; tela `ProprietarioDetalhe` |
| Extra: edição e exclusão (CRUD) | notificacao-service `PUT` e `DELETE /notificacoes/{id}`; telas `AdminDetalhe` e `AdminNovaNotificacao` |
| Arquitetura (Aula 04): limite no gateway | `FiltroLimiteRequisicoes` e `LimitadorRequisicoes` no gateway |

## Testes

| Módulo | O que é verificado |
|---|---|
| `api` | Limites do prazo de 5 dias corridos e fuso de Brasília |
| `util` | JWT (válido, adulterado, expirado, outro segredo) e token interno |
| `auth-service` | Login, unidades no token, 401 sem revelar se o e-mail existe |
| `notificacao-service` | Registro só pelo administrador, posse da unidade, transições de status, edição e exclusão só de Pendentes |
| `contestacao-service` | Prazo, status, duplicidade, posse, decisão, justificativa, falha remota |
| `gateway` | 401, identidade vinda do JWT, remoção de cabeçalhos forjados, rotas internas, 429 no excesso de requisições e de logins errados, IP do `X-Forwarded-For` |

`./gradlew build` roda todos. Com o sistema no ar, `scripts/teste-ponta-a-ponta.sh` percorre o fluxo completo pelo gateway, incluindo a queda do notificacao-service. O arquivo [requests.http](requests.http) traz as mesmas chamadas para execução manual.

## Limitações conhecidas

- **Sem transação distribuída.** Cada serviço confirma apenas o próprio banco. Se o notificacao-service aplicar a mudança de status e a resposta se perder no caminho, o contestacao-service desfaz a sua parte e os bancos podem divergir. Para o escopo do trabalho isso é aceitável; uma solução completa usaria saga ou mensageria.
- O esquema é criado com `ddl-auto: update`, sem migrações versionadas.
- Não há refresh token nem revogação de token no servidor; sair apenas apaga a sessão no navegador.
- As listas não são paginadas.
- O limite de requisições fica na memória do gateway. Com várias réplicas do gateway, cada uma contaria separadamente; nesse caso o caminho seria o `RequestRateLimiter` do Spring Cloud Gateway com Redis.
- As notificações de demonstração do seed são criadas uma única vez; com o passar dos dias a notificação "dentro do prazo" também expira. Para novas demonstrações, registre uma notificação nova.
- Os valores padrão de segredo, token interno e senhas no `docker-compose.yml` servem só para demonstração local.
