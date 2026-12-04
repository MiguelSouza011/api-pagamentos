# ICompras | API de Pagamentos

> Desafio técnico — Desenvolvedor Back-end Júnior

API REST de comércio eletrônico com criação e consulta de pagamentos PIX, integrada ao ambiente de testes do **Juntos Se Faz**. O projeto utiliza microsserviços, persistência relacional, autenticação JWT e comunicação assíncrona para confirmar pedidos após a aprovação de pagamentos.

**Ambiente exclusivamente de testes:** nenhuma transação representa movimentação financeira real. Não há aplicação front-end; a interface de exploração e testes é o Swagger UI.

## Sumário

- [Objetivo e funcionalidades](#objetivo-e-funcionalidades)
- [Tecnologias](#tecnologias)
- [Arquitetura](#arquitetura)
- [Estrutura do repositório](#estrutura-do-repositório)
- [Execução local](#execução-local)
- [Documentação e endpoints](#documentação-e-endpoints)
- [Roteiro de avaliação](#roteiro-de-avaliação)
- [Integração de pagamentos](#integração-de-pagamentos)
- [Persistência e consistência](#persistência-e-consistência)
- [Segurança](#segurança)
- [Testes](#testes)
- [Requisitos do desafio](#requisitos-do-desafio)
- [Limitações e decisões](#limitações-e-decisões)
- [Uso de inteligência artificial](#uso-de-inteligência-artificial)

## Objetivo e funcionalidades

A proposta é representar o fluxo de compra de uma loja virtual: cadastrar clientes e produtos, criar pedidos, iniciar pagamentos PIX e consultar o estado das transações. A aprovação no sandbox gera um evento para atualização assíncrona do pedido.

- Cadastro e autenticação de clientes.
- Gerenciamento de produtos com controle de acesso.
- Criação de pedidos com preços obtidos do catálogo pelo servidor.
- Criação e consulta de pagamentos associados ao cliente autenticado.
- Integração HTTP com Juntos Se Faz em staging.
- Simulação de aprovação, recusa e cancelamento de pagamentos pendentes.
- Idempotência, validação de estados e tratamento de falhas externas.
- Documentação OpenAPI centralizada no Gateway.

## Tecnologias

| Tecnologia | Aplicação |
|---|---|
| Java 25 | Linguagem dos serviços |
| Spring Boot 4.1.x | Aplicações back-end |
| Spring Web MVC / WebFlux | APIs REST / Gateway reativo |
| Spring Security / JWT | Autenticação e autorização |
| Spring Cloud Gateway | Roteamento e controle de acesso |
| OpenFeign | Comunicação HTTP entre serviços e provedor |
| Resilience4j | Resiliência na comunicação de Pedidos |
| Spring Data JPA / Hibernate | Persistência ORM |
| PostgreSQL 18 | Bancos relacionais |
| Flyway | Migrations do serviço Pagamentos |
| Apache Kafka 4.1.1 | Eventos assíncronos |
| Redis 8 | Rate limiting no Gateway |
| Bean Validation, MapStruct, Lombok | Validação, mapeamento e redução de código repetitivo |
| Springdoc OpenAPI 3.2.1 | Swagger UI e contratos HTTP |
| JUnit, Mockito, AssertJ, MockMvc, Testcontainers | Testes automatizados |
| JaCoCo | Relatórios de cobertura nos módulos configurados |
| Maven, Docker, Docker Compose | Build e execução reproduzível |

Utilização de Inteligência Artificial

Durante o desenvolvimento do projeto, utilizei o ChatGPT como ferramenta complementar de apoio técnico, principalmente na elaboração de testes automatizados, investigação de erros e resolução de problemas encontrados durante a implementação.

A inteligência artificial foi utilizada nas seguintes etapas:

Testes automatizados: auxílio na elaboração de cenários de testes unitários e de integração, incluindo casos de sucesso, falhas, idempotência e consistência transacional.

Resolução de problemas: suporte na análise de logs, exceptions, erros de configuração e comunicação entre microsserviços.

Revisão técnica: apoio na identificação de possíveis inconsistências, discussão de alternativas e aplicação de boas práticas de desenvolvimento.

Documentação: auxílio na organização e revisão da documentação técnica do projeto.

As sugestões fornecidas pela ferramenta foram analisadas, adaptadas ao contexto da aplicação e revisadas antes de serem incorporadas ao código.

A validação foi realizada por meio de testes automatizados, requisições HTTP, testes de integração com o provedor de pagamentos em ambiente sandbox e execução dos microsserviços utilizando Docker Compose.

A inteligência artificial foi utilizada como recurso de suporte ao desenvolvimento e aprendizado, mantendo sob minha responsabilidade as decisões arquiteturais, a implementação, a compreensão das regras de negócio e a validação das funcionalidades entregues.

## Arquitetura

```mermaid
flowchart TD
    U[Swagger UI / Cliente HTTP] --> G[API Gateway :8085]
    G --> C[Clientes :8082]
    G --> P[Produtos :8081]
    G --> O[Pedidos :8083]
    G --> T[Pagamentos :8087]
    G --> R[(Redis)]
    C --> DC[(icomprasclientes)]
    P --> DP[(icomprasprodutos)]
    O --> DO[(icompraspedidos)]
    T --> DT[(icompraspagamentos)]
    O -->|Feign| C
    O -->|Feign| P
    T -->|Feign| O
    T -->|HTTPS| X[Juntos Se Faz - Sandbox]
    T -->|Transactional Outbox| K[Kafka: pagamentos-aprovados]
    K -->|Inbox idempotente| O
```

| Serviço | Porta interna | Responsabilidade |
|---|---:|---|
| Gateway | 8085 | Entrada HTTP, JWT, autorização, rate limiting e Swagger agregado |
| Clientes | 8082 | Cadastro, autenticação, emissão de JWT e dados cadastrais |
| Produtos | 8081 | Catálogo e preços |
| Pedidos | 8083 | Itens, cálculo do total e confirmação de pagamento |
| Pagamentos | 8087 | Transações PIX, integração externa, estados e Outbox |

O Compose executa cinco aplicações e três componentes de infraestrutura (PostgreSQL, Kafka e Redis). Os quatro bancos lógicos são separados, embora compartilhem uma instância PostgreSQL no ambiente local. Somente o Gateway é publicado no host, em `127.0.0.1:8085`.

## Estrutura do repositório

```text
api-pagamentos/
├── clientes/             # Clientes e autenticação
├── produtos/             # Catálogo
├── pedidos-api/          # Pedidos e consumo de eventos
├── pagamentos/           # Transações e integração financeira
├── gateway/              # Entrada HTTP e Swagger agregado
├── infra/postgres/       # Inicialização dos bancos
├── quality/              # Auditoria OpenAPI
├── servicos/             # Configurações auxiliares de infraestrutura
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

O serviço Pagamentos organiza o código em `controller`, `documentation`, `dtos`, `service`, `repository`, `model`, `validator`, `mapper`, `client`, `config`, `security`, `exception` e `publisher`. Controllers tratam contratos HTTP; serviços concentram regras e transações; repositories acessam o banco; clientes Feign encapsulam integrações; DTOs e mappers isolam os contratos das entidades persistidas.

## Execução local

### Pré-requisitos

- Git.
- Docker Engine ou Docker Desktop com Docker Compose v2 em execução.
- Conexão com a internet para baixar imagens, dependências e acessar o sandbox.
- Token válido do ambiente de testes Juntos Se Faz, obtido pelo portal do provedor.
- Java 25 para executar testes Maven diretamente no host (não necessário para o build via Docker).

### 1. Clonar o projeto

```bash
git clone https://github.com/MiguelSouza011/api-pagamentos.git
cd api-pagamentos
```

### 2. Configurar as variáveis de ambiente

Linux/macOS:

```bash
cp .env.example .env
```

Windows (PowerShell):

```powershell
Copy-Item .env.example .env
```

Preencha o `.env` local. O exemplo abaixo contém apenas placeholders; substitua os valores vazios antes de iniciar.

```dotenv
POSTGRES_USER=icompras
POSTGRES_PASSWORD=
JWT_SECRET=
JWT_ISSUER=icompras-auth
JUNTOS_SE_FAZ_URL=https://www.juntosefaz.com.br/gateway/api/v1
JUNTOS_SE_FAZ_TOKEN=
PAYMENT_SANDBOX_ENABLED=true
API_GATEWAY_URL=http://localhost:8085
OUTBOX_ENABLED=true
OUTBOX_FIXED_DELAY=3000
OUTBOX_BATCH_SIZE=10
OUTBOX_MAX_ATTEMPTS=10
```

| Variável | Finalidade |
|---|---|
| `POSTGRES_USER`, `POSTGRES_PASSWORD` | Credenciais locais do banco |
| `JWT_SECRET` | Segredo compartilhado de assinatura e validação HS256, com pelo menos 32 bytes |
| `JWT_ISSUER` | Emissor esperado dos tokens |
| `JUNTOS_SE_FAZ_URL`, `JUNTOS_SE_FAZ_TOKEN` | URL e credencial do sandbox |
| `PAYMENT_SANDBOX_ENABLED` | Habilita operações de simulação |
| `API_GATEWAY_URL` | URL usada pelos contratos OpenAPI |
| `OUTBOX_ENABLED` | Habilita publicação periódica |
| `OUTBOX_FIXED_DELAY`, `OUTBOX_BATCH_SIZE`, `OUTBOX_MAX_ATTEMPTS` | Intervalo em ms, lote e limite de tentativas |

Para gerar um segredo aleatório no PowerShell:

```powershell
$bytes = New-Object byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Copie o resultado para `JWT_SECRET` no `.env`. Nunca versione o arquivo preenchido. O token externo deve ser fornecido pelo avaliador ou disponibilizado por canal privado autorizado; não use credenciais publicadas em commits anteriores.

### 3. Iniciar a infraestrutura e as aplicações

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

Aguarde a inicialização das aplicações, não apenas o estado `Up` dos containers. Para investigar falhas:

```bash
docker compose logs --tail=100 pagamentos
docker compose logs --tail=100 gateway
docker compose logs --tail=100 pedidos
```

O script `infra/postgres/01-create-databases.sql` cria os bancos na primeira inicialização do volume. Pagamentos utiliza Flyway e validação do schema no Compose; os demais serviços utilizam atualização de schema pelo Hibernate. Volumes existentes não executam novamente o script de inicialização.

Para encerrar preservando os dados:

```bash
docker compose down
```

## Documentação e endpoints

**Swagger UI:** [http://localhost:8085/swagger-ui/index.html](http://localhost:8085/swagger-ui/index.html)

Selecione o serviço desejado no seletor de definições. Após autenticar em `/auth/login`, clique em **Authorize** e informe o JWT (sem repetir o prefixo `Bearer` quando o Swagger já o acrescenta).

| Contrato OpenAPI | URL local |
|---|---|
| Clientes | [JSON](http://localhost:8085/docs/clientes) |
| Produtos | [JSON](http://localhost:8085/docs/produtos) |
| Pedidos | [JSON](http://localhost:8085/docs/pedidos) |
| Pagamentos | [JSON](http://localhost:8085/docs/pagamentos) |

### Catálogo de operações

| Método | Rota | Finalidade | Sucesso |
|---|---|---|---:|
| POST | `/auth/register` | Registrar usuário | 201 |
| POST | `/auth/login` | Emitir JWT | 200 |
| GET | `/clientes` | Listar clientes | 200 |
| POST | `/clientes` | Cadastrar cliente | 200 |
| GET | `/clientes/{codigo}` | Consultar cliente | 200 |
| PUT | `/clientes/{codigo}` | Atualizar cliente | 200 |
| DELETE | `/clientes/{codigo}` | Remover/desativar cliente | 204 |
| GET | `/produtos` | Listar produtos | 200 |
| POST | `/produtos` | Cadastrar produto | 200 |
| GET | `/produtos/{codigo}` | Consultar produto | 200 |
| PUT | `/produtos/{codigo}` | Atualizar produto | 200 |
| DELETE | `/produtos/{codigo}` | Desativar produto | 204 |
| POST | `/pedidos` | Criar pedido | 201 |
| GET | `/pedidos/{codigo}` | Consultar pedido | 200 |
| GET | `/pedidos/{codigo}/pagamento` | Consultar dados para pagamento | 200 |
| POST | `/pagamentos` | Criar pagamento PIX | 202 |
| GET | `/pagamentos/{id}` | Consultar pagamento por UUID | 200 |
| POST | `/pagamentos/sandbox/{id}/aprovar` | Aprovar no sandbox | 200 |
| POST | `/pagamentos/sandbox/{id}/recusar` | Recusar no sandbox | 200 |
| POST | `/pagamentos/sandbox/{id}/cancelar` | Cancelar no sandbox | 200 |

Os contratos OpenAPI incluem parâmetros, schemas, exemplos de requisições e respostas e códigos HTTP. Operações de sandbox exigem perfil ADMIN, propriedade do pagamento e sandbox habilitado. Login e registro são públicos; as demais operações seguem as regras de autorização de cada serviço.

## Roteiro de avaliação

Execute pelo Swagger UI ou Postman, utilizando `http://localhost:8085` como URL base. Os dados a seguir são fictícios. Substitua os códigos e UUIDs pelos retornados pela aplicação.

### 1. Registrar um usuário

`POST /auth/register` — HTTP 201

```json
{
  "nome": "Usuario Avaliador",
  "cpf": "12345678909",
  "email": "avaliador@example.com",
  "senha": "Teste@123456",
  "telefone": "11999990000"
}
```

### 2. Preparar um administrador local

O registro público não concede ADMIN. Para avaliar cadastro de produtos e simulações, promova exclusivamente o usuário fictício no banco local, com acesso administrativo ao ambiente de testes:

```bash
docker compose exec postgres psql -U icompras -d icomprasclientes
```

```sql
UPDATE clientes SET role = 'ADMIN'
WHERE email = 'avaliador@example.com';
SELECT codigo, email, role FROM clientes
WHERE email = 'avaliador@example.com';
```

Saia com `\q`. Se alterou `POSTGRES_USER`, ajuste o comando. Essa operação é uma preparação manual do ambiente de avaliação, não um endpoint público de elevação de privilégios.

### 3. Autenticar

`POST /auth/login` — HTTP 200

```json
{
  "email": "avaliador@example.com",
  "senha": "Teste@123456"
}
```

Copie o campo `token` retornado. Nas próximas chamadas use `Authorization: Bearer <TOKEN>` e, quando houver corpo, `Content-Type: application/json`. Faça novo login após alterar a role.

### 4. Cadastrar produto

`POST /produtos` — HTTP 200

```json
{
  "nome": "Teclado Mecanico",
  "valorUnitario": 150.00
}
```

### 5. Criar pedido

`POST /pedidos` — HTTP 201

```json
{
  "itens": [
    { "codigoProduto": 1, "quantidade": 1 }
  ]
}
```

Exemplo de resposta:

```json
{
  "codigoPedido": 11,
  "codigoCliente": 1,
  "total": 150.00,
  "status": "REALIZADO"
}
```

O cliente é identificado pelo JWT e o total é calculado pelo serviço de Pedidos a partir do catálogo.

### 6. Criar pagamento PIX

`POST /pagamentos` — HTTP 202

Header adicional obrigatório: `Idempotency-Key: avaliacao-pedido-11-001`.

```json
{
  "codigoPedido": 11,
  "tipoPagamento": "PIX"
}
```

Exemplo ilustrativo de resposta pendente:

```json
{
  "id": "b9a0849c-9825-4520-bb52-2a7049fff390",
  "codigoPedido": 11,
  "valor": 150.00,
  "moeda": "BRL",
  "status": "PENDENTE",
  "tipoPagamento": "PIX",
  "provedor": "JUNTOS_SE_FAZ",
  "idExterno": "payments_e1e75aca056ddcdc",
  "codigoPix": "SIMULATED_PIX_NOT_PAYABLE_payments_e1e75aca056ddcdc",
  "criadoEm": "2026-12-04T14:00:00Z",
  "atualizadoEm": "2026-12-04T14:00:01Z",
  "aprovadoEm": null
}
```

A resposta inclui o header `Location` para consulta. HTTP 202 significa que a transação foi aceita ou recuperada por idempotência, não que foi aprovada. Verifique o campo `status`.

### 7. Consultar e testar idempotência

- `GET /pagamentos/{id}`: deve retornar o pagamento do usuário autenticado.
- Repita a criação com a mesma chave e os mesmos dados: deve retornar a transação existente.
- Reutilize a chave com dados diferentes: deve retornar HTTP 409.
- Tente criar outro pagamento ativo para o mesmo pedido: deve retornar HTTP 409.

### 8. Aprovar o pagamento e consultar o pedido

`POST /pagamentos/sandbox/{id}/aprovar` — sem corpo, HTTP 200, estado esperado `APROVADO`.

Consulte novamente `GET /pagamentos/{id}`. Em seguida, consulte `GET /pedidos/{codigo}` ou `GET /pedidos/{codigo}/pagamento` após aguardar a publicação e o consumo do evento. O estado esperado do pedido é `PAGO`.

A atualização do pedido é assíncrona. Caso não ocorra, consulte os logs de Pagamentos, Kafka e Pedidos. Para recusa ou cancelamento, utilize outros pagamentos pendentes; não tente aplicar essas operações a uma transação já aprovada.

### 9. Cenários de erro

| HTTP | Cenário |
|---:|---|
| 400 | Corpo inválido, UUID inválido ou header obrigatório ausente |
| 401 | JWT ausente, inválido ou expirado |
| 403 | Role insuficiente |
| 404 | Recurso inexistente ou pagamento fora da propriedade do usuário |
| 409 | Conflito de idempotência, pagamento ativo ou transição inválida |
| 429 | Limite de requisições no Gateway |
| 502 | Falha de integração em operações que retornam erro HTTP |
| 503 | Dependência indisponível, conforme contrato de Pedidos |
| 500 | Erro interno inesperado |

Falhas ambíguas na criação externa podem resultar em HTTP 202 com estado `INDETERMINADO`, em vez de HTTP 502. Isso evita interpretar uma falha de comunicação como prova de que nenhuma cobrança foi criada.

## Integração de pagamentos

Provedor escolhido: **Juntos Se Faz** — [portal e documentação](https://www.juntosefaz.com.br/gateway).

URL base: `https://www.juntosefaz.com.br/gateway/api/v1`.

O `JuntosSeFazClient` utiliza OpenFeign e autenticação Bearer própria do provedor. A credencial externa não é o JWT do cliente da aplicação.

| Método externo | Rota relativa | Uso |
|---|---|---|
| POST | `/payments` | Criar pagamento |
| GET | `/payments/{id}` | Contrato de consulta externa disponível no cliente Feign |
| POST | `/payments/{id}/approve` | Aprovação de teste |
| POST | `/payments/{id}/decline` | Recusa de teste |
| POST | `/payments/{id}/cancel` | Cancelamento de teste |

O fluxo principal consulta a transação persistida localmente. A integração verifica identificador, valor, moeda, referência e indicação de simulação na criação; nas operações de sandbox verifica também o ambiente staging e o estado esperado. Não há retry automático do Feign para criação de pagamentos.

### Estados

```mermaid
stateDiagram-v2
    [*] --> CRIADO
    CRIADO --> PROCESSANDO
    PROCESSANDO --> PENDENTE
    PROCESSANDO --> APROVADO
    PROCESSANDO --> RECUSADO
    PROCESSANDO --> CANCELADO
    PROCESSANDO --> ERRO_INTEGRACAO
    PROCESSANDO --> INDETERMINADO
    PENDENTE --> PROCESSANDO: operação sandbox
```

A criação registra diretamente `PROCESSANDO`; `CRIADO` também pertence ao modelo. Estados externos desconhecidos ou falhas sem confirmação podem ser classificados como `INDETERMINADO`. O validador permite repetição do mesmo estado e controla as demais transições. Cancelamento de pagamento pendente não equivale a estorno de pagamento aprovado.

## Persistência e consistência

| Banco | Entidades principais |
|---|---|
| `icomprasclientes` | `clientes` |
| `icomprasprodutos` | Produtos |
| `icompraspedidos` | `pedido`, `item_pedido`, `eventos_processados` |
| `icompraspagamentos` | `pagamentos`, `outbox_events` |

As migrations `V1__create_pagamentos.sql` e `V2__create_outbox_events.sql` definem constraints, índices e tabelas do serviço financeiro. Valores monetários utilizam `BigDecimal` e `NUMERIC(16,2)`. O pagamento possui UUID interno, identificador externo, timestamps e versionamento otimista.

### Idempotência

A chave `Idempotency-Key` possui restrição de unicidade. Um hash SHA-256 associa a requisição ao cliente, pedido e tipo de pagamento. Repetições compatíveis retornam o registro existente; conflitos são rejeitados. Um índice único parcial impede múltiplos pagamentos ativos para o mesmo pedido, inclusive em condições de concorrência.

### Transactional Outbox e Inbox

```mermaid
sequenceDiagram
    actor U as Cliente ADMIN
    participant G as Gateway
    participant T as Pagamentos
    participant X as Juntos Se Faz
    participant D as PostgreSQL Pagamentos
    participant K as Kafka
    participant O as Pedidos
    participant B as PostgreSQL Pedidos
    U->>G: POST sandbox/id/aprovar
    G->>T: Requisição autenticada
    T->>X: approve
    X-->>T: approved
    T->>D: APROVADO + evento Outbox na mesma transação
    T-->>G: HTTP 200
    G-->>U: Pagamento aprovado
    T->>K: pagamentos-aprovados
    K-->>T: Confirmação do broker
    T->>D: Outbox PUBLICADO
    K->>O: Evento de aprovação
    O->>B: Inbox + atualização do pedido para PAGO
```

O Outbox registra o evento junto à alteração financeira, publica periodicamente e utiliza bloqueio `FOR UPDATE SKIP LOCKED`, confirmação do broker e retentativas com backoff. Após o limite de tentativas, o evento pode ficar em `FALHA`.

O Inbox registra o identificador do evento na mesma transação que atualiza o pedido, valida cliente, valor, moeda e estado e ignora duplicatas. O consumidor possui tratamento de erros e encaminhamento para tópico de mensagens não processáveis. O objetivo é tolerar reentregas com processamento idempotente, sem alegar garantia global de exactly-once.

## Segurança

- JWT HS256, validação de emissor e expiração e sessões stateless.
- Autorização por roles e controle de propriedade dos pagamentos.
- Credenciais externas e de banco configuradas por variáveis de ambiente.
- `.env` ignorado e `.env.example` sem segredos preenchidos.
- Gateway com rate limiting Redis (configuração de 10 tokens por segundo e capacidade de rajada de 20).
- Validação de entrada, valores obtidos pelo servidor e restrições no banco.
- Tratamento de erros sem depender da exposição de mensagens internas do provedor.
- Dockerfiles multi-stage com execução das aplicações por usuário não root.

A configuração é destinada a desenvolvimento e avaliação local. Para produção seriam necessários, entre outros controles, gestão centralizada de segredos, TLS na entrada, proteção do broker e políticas de acesso à infraestrutura.

## Testes

O repositório contém testes unitários, de controllers e de integração com PostgreSQL via Testcontainers. Entre os cenários implementados estão:

| Área | Cenários |
|---|---|
| Pagamentos | Criação, consulta, propriedade, idempotência, falhas do provedor e transições |
| Controllers | Validação HTTP, autenticação, autorização e erros |
| Repositories | Constraints, unicidade e concorrência |
| Outbox | Publicação, retentativas, duplicidade e rollback transacional |
| Inbox | Reentrega, consistência do pedido, concorrência e rollback |
| Clientes | Autenticação e emissão de token |

Com Java 25 e Docker disponíveis, execute a partir da raiz:

```bash
cd pagamentos
./mvnw clean verify
cd ../pedidos-api
./mvnw clean verify
```

No Windows, use `mvnw.cmd`:

```powershell
Push-Location pagamentos
.\mvnw.cmd clean verify
Pop-Location
Push-Location pedidos-api
.\mvnw.cmd clean verify
Pop-Location
```

Se o wrapper não estiver executável no Linux, use `bash mvnw clean verify`. Os módulos configurados com JaCoCo geram relatórios em `target/site/jacoco/` após `verify`. Os demais módulos podem ser testados individualmente com seus respectivos wrappers e configurações locais.

### Auditoria OpenAPI

Com a aplicação em execução e o sandbox habilitado, execute na raiz pelo PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File .\quality\Test-OpenApi.ps1
```

O script verifica 20 operações esperadas, incluindo presença de rotas, métodos, descrições, parâmetros de caminho, autenticação e schemas e exemplos de sucesso quando aplicáveis.

Os endpoints foram exercitados manualmente no ambiente Docker durante o desenvolvimento. A existência dos testes no repositório não representa certificação de que toda a suíte passou no último commit; execute os comandos acima para obter os resultados do ambiente de avaliação.

## Requisitos do desafio

| Requisito obrigatório | Implementação |
|---|---|
| Criação e consulta HTTP | `POST /pagamentos`, `GET /pagamentos/{id}` |
| Integração sandbox | OpenFeign com Juntos Se Faz |
| Persistência | PostgreSQL, JPA e Flyway |
| Estados e erros | Enum, validador de transições, tratamento de falhas ambíguas |
| Validação e HTTP | Bean Validation, handlers e contratos OpenAPI |
| Organização | Microsserviços e separação por responsabilidades |
| Credenciais | Variáveis de ambiente, `.gitignore` e template sem segredos |
| Swagger UI | Gateway com quatro definições OpenAPI e auditoria de contratos |

**Diferenciais implementados:** autenticação e autorização, idempotência, testes automatizados, Docker Compose, logs de operações, rate limiting, mensageria e padrões Outbox/Inbox.

## Limitações e decisões

- O escopo financeiro é PIX em sandbox, sem cobrança real, cartão ou estorno.
- A consulta pública é individual; não há listagem histórica de pagamentos com filtros.
- A confirmação é iniciada por operações explícitas do sandbox; não foi implementado webhook externo.
- Não há reconciliação automática de pagamentos `INDETERMINADO` nem recuperação automática de eventos Outbox após esgotar as tentativas.
- O ambiente de avaliação é local via Docker Compose; não é declarado deploy público.
- A configuração publicada de Pagamentos contém propriedades Kafka e Feign aninhadas sob `outbox` no YAML. O Compose fornece o bootstrap Kafka por variável Spring; a aplicação das demais propriedades específicas deve ser conferida antes de uso produtivo.
- Microsserviços foram escolhidos para demonstrar comunicação entre domínios e consistência distribuída. Para um sistema pequeno, um monólito modular também seria uma alternativa válida, com menor complexidade operacional.

## Uso de inteligência artificial

O ChatGPT foi utilizado como ferramenta de apoio durante o desenvolvimento, especialmente para discussão de arquitetura, revisão de código, diagnóstico de erros, configuração Docker, elaboração de cenários de teste e documentação OpenAPI e README. As sugestões foram avaliadas e aplicadas no ambiente local pelo desenvolvedor, com revisão de código e testes manuais e automatizados durante a implementação. Não são declarados resultados de testes ou cobertura sem evidência de execução.

## Autor

**Miguel Souza** — estudante de Engenharia de Software e desenvolvedor Back-end Java.

- GitHub: [MiguelSouza011](https://github.com/MiguelSouza011)
- Repositório: [api-pagamentos](https://github.com/MiguelSouza011/api-pagamentos)

Projeto desenvolvido para avaliação técnica de Desenvolvedor Back-end Júnior.
