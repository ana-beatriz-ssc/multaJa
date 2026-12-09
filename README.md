# MultaJá

O MultaJá é um sistema web para gerenciar notificações de infração em condomínio. Ele atende dois perfis:

- **Administrador** (síndico ou gestor): registra notificações vinculadas às unidades, consulta o histórico completo com filtros por unidade e status e analisa as contestações, aceitando ou rejeitando com justificativa.
- **Proprietário** (morador titular de uma ou mais unidades): consulta as notificações das suas unidades, contesta dentro do prazo de 5 dias corridos após o registro e acompanha o resultado da análise.

A aplicação é composta por microsserviços Spring Boot (Java 17) com Spring Cloud Gateway, Netflix Eureka, OpenFeign e Resilience4j, um PostgreSQL por microsserviço e um frontend em React + Vite + TypeScript servido por Nginx.

## Pré-requisitos

Apenas o [Docker](https://docs.docker.com/get-docker/) com o Docker Compose. Toda a compilação acontece dentro dos containers.

## Como subir

Na raiz do repositório:

```bash
docker compose up --build
```

Para rodar em segundo plano, use `docker compose up --build -d`. Na primeira execução o build leva alguns minutos, porque as dependências do Gradle e do npm são baixadas dentro dos containers.

As variáveis sensíveis (segredo do JWT, token interno entre serviços e senhas dos bancos) têm valores padrão no `docker-compose.yml`, para que o sistema suba sem configuração adicional. Para usar valores próprios, copie o `.env.example` para `.env` e ajuste os valores antes de subir.

Para derrubar os containers:

```bash
docker compose down
```

Para apagar também os dados dos bancos, use `docker compose down -v`.

## URLs

| Serviço | URL |
| --- | --- |
| Frontend | http://localhost:3000 |
| API (gateway) | http://localhost:8080/api (só na própria máquina; pela rede use http://IP-DA-MAQUINA:3000/api) |
| Painel do Eureka | http://localhost:8761 |

Os bancos e os microsserviços não são expostos para fora da rede `multaja-net`. Toda chamada à API passa pelo gateway, que limita o excesso de requisições por IP (429) e valida o token JWT. As rotas usadas só entre serviços exigem também o token interno (`TOKEN_INTERNO`).

## Credenciais do seed

| Perfil | E-mail | Senha | Unidades |
| --- | --- | --- | --- |
| Administrador | admin@multaja.com | Admin@123 | — |
| Proprietário | anabeatriz@multaja.com | Prop@123 | Bloco A — Apto 101 e Bloco A — Apto 102 |
| Proprietário | diego@multaja.com | Prop@123 | Bloco B — Apto 201 |
| Proprietário | jose@multaja.com | Prop@123 | Bloco C — Apto 301 |

O seed também cria notificações de demonstração: uma pendente dentro do prazo e outra com o prazo expirado (registrada há 10 dias) para a Ana Beatriz, e notificações pendentes para o Diego Bruno e para o José Nelson.

## Testes

### Testes automatizados (JUnit 5 + Mockito)

Cada módulo tem testes das suas regras: prazo de contestação (`api`), JWT e token interno (`util`), login (`auth-service`), registro, acesso e status das notificações (`notificacao-service`), contestação e resposta (`contestacao-service`) e o filtro de autenticação do gateway. Para rodar todos os testes e o build completo, é preciso ter o JDK 17 instalado:

```bash
./gradlew build
```

No Windows, use `gradlew.bat build`.

### Requisições manuais

O arquivo [docs/requests.http](docs/requests.http) tem o fluxo completo, requisito por requisito, para a extensão REST Client do VS Code. Também serve de referência de método, URL e corpo no Postman ou no curl.

### Build do frontend

```bash
cd frontend
npm install
npm run build
```

### Teste ponta a ponta

Com os containers em execução (`docker compose up --build -d`), rode na raiz do repositório:

```bash
bash scripts/teste-ponta-a-ponta.sh
```

O script usa `curl` contra o gateway e verifica login, autorização por perfil, filtros, acesso restrito às unidades, contestação, resposta do administrador e o circuit breaker (ele para e religa o `notificacao-service`). Cada verificação é impressa como OK ou FALHOU, e o script termina com código diferente de zero se alguma falhar.

## Estrutura de pastas

```
settings.gradle            projeto Gradle multiprojeto
api/                       dtos, enums e regra de prazo compartilhados
util/                      tratamento global de exceções, jwt e leitura do usuário autenticado
microservices/
  auth-service/            login, usuários e unidades (porta interna 8081)
  notificacao-service/     notificações de infração (porta interna 8082)
  contestacao-service/     contestações e respostas (porta interna 8083)
spring-cloud/
  eureka-server/           registro de serviços (porta 8761)
  gateway/                 entrada única da API e validação do JWT (porta 8080)
frontend/                  React + Vite + TypeScript servido por Nginx (porta 3000)
scripts/                   teste ponta a ponta
docs/                      arquitetura e roteiro de requisições
docker-compose.yml         orquestração dos containers
.env.example               exemplo de variáveis de ambiente
```

Cada microsserviço segue as camadas `controller`, `service`, `repository`, `entity`, `dto` e, quando há comunicação com outro serviço, `client` (interfaces OpenFeign protegidas por circuit breaker do Resilience4j).

A descrição completa da arquitetura (diagrama, comunicação entre os serviços, controle de acesso, fluxo da contestação, rastreabilidade dos requisitos e limitações) está em [docs/ARQUITETURA.md](docs/ARQUITETURA.md).
