# Gestão de Estoque

[![Java CI](https://github.com/marcellino-dev/gestao-de-estoque/actions/workflows/ci.yml/badge.svg)](https://github.com/marcellino-dev/gestao-de-estoque/actions/workflows/ci.yml)

API e aplicação web para controlar produtos, saldos por depósito e um histórico auditável de entradas, saídas, ajustes e transferências. O projeto demonstra regras de negócio isoladas em um domínio Java, arquitetura hexagonal, persistência PostgreSQL e concorrência otimista.

## Funcionalidades

- Cadastro, atualização e ativação/inativação de produtos; cadastro de fornecedores e depósitos.
- Movimentações de estoque imutáveis: entrada, saída, ajuste e transferência.
- Proteção contra estoque negativo, quantidade inválida e movimentação de produto inativo.
- Saldo por produto/depósito, extrato filtrável e paginado, ponto de reposição e valor total do estoque.
- Custo médio ponderado atualizado nas entradas.
- API REST versionada, JWT stateless e perfis `ADMIN` e `OPERADOR`.
- Frontend Angular para login, produtos, movimentações, extrato e reposição.

## Arquitetura

O fluxo de execução entra pelo adapter REST, passa por um input port e seu caso de uso, que coordena o domínio e os output ports. Os adapters de persistência implementam os output ports. A configuração de infraestrutura conecta as implementações.

```mermaid
flowchart LR
    Client[Cliente / Angular] --> Rest[Adapter de entrada<br/>REST + DTOs]
    Rest --> InPort[Input ports]
    UseCase[Use cases] -. implementa .-> InPort
    UseCase --> Domain[Domínio<br/>modelos e regras]
    UseCase --> OutPort[Output ports]
    Persistence[Adapter de saída<br/>JPA + PostgreSQL] -. implementa .-> OutPort
    Config[Infrastructure / config] -. wiring .-> UseCase
    Config -. wiring .-> Persistence
```

```text
com.estoque
├── domain/                 modelos, value objects, serviços e regras puras
├── application/
│   ├── port/in/            casos de uso e comandos/consultas
│   ├── port/out/           dependências externas e paginação própria
│   └── usecase/            orquestração dos casos de uso
├── adapters/
│   ├── in/rest/            controllers, DTOs, mappers e erros HTTP
│   └── out/persistence/    entidades JPA, mappers e repositórios
└── infrastructure/         configuração, segurança e documentação OpenAPI
```

O domínio não depende de frameworks. Application não importa adapters ou infrastructure; adapters de entrada e saída não dependem uns dos outros. Modelos de domínio e entidades JPA são separados, com conversão nos mappers de persistência.

## Como executar

Requisitos: Docker com Compose. Crie um `.env` na raiz (ele é ignorado pelo Git) com credenciais locais e uma chave JWT Base64 de pelo menos 32 bytes. Gere a chave, por exemplo, com `openssl rand -base64 32`.

No perfil `dev`, a tela de login carrega os atalhos de teste da própria API. As credenciais são lidas das variáveis de ambiente abaixo; mantenha os valores somente no `.env` local e nunca reutilize credenciais de desenvolvimento em produção.

```dotenv
JWT_SECRET=<chave-base64-gerada>
JWT_EXPIRATION_MS=3600000
ADMIN_USERNAME=<usuario-admin-local>
ADMIN_PASSWORD=<senha-admin-local>
OPERATOR_USERNAME=<usuario-operador-local>
OPERATOR_PASSWORD=<senha-operador-local>
```

Suba PostgreSQL, API e frontend:

```bash
docker compose up --build
```

- Frontend: <http://localhost:4200>
- API: <http://localhost:8080/api/v1>
- Swagger UI: <http://localhost:8080/swagger-ui/index.html>

Os usuários são semeados com BCrypt somente quando o perfil `dev` está ativo. Nesse mesmo perfil, o catálogo recebe um depósito, três fornecedores, dez produtos e estoque inicial para demonstração; essa carga não é executada em outros perfis. Entre como `ADMIN` para abrir **Cadastros** e criar/editar/ativar produtos, depósitos e fornecedores. `OPERADOR` consulta e registra movimentações permitidas, sem acesso ao cadastro. O formulário de movimentação busca produtos por SKU/nome e carrega os depósitos disponíveis, sem exigir UUID digitado.

Por padrão, frontend, API e Swagger ficam nas portas `4200`, `8080` e `8080/swagger-ui/index.html`. Se o `.env` definir `FRONTEND_PORT=4201` e `APP_PORT=8081`, use `http://localhost:4201`, `http://localhost:8081/api/v1` e `http://localhost:8081/swagger-ui/index.html`. Para encerrar, use `docker compose down`; os dados do PostgreSQL permanecem no volume `postgres_data`.

## API principal

Todos os endpoints da API usam o prefixo `/api/v1`. Exceto login e documentação OpenAPI, as rotas exigem JWT Bearer. `OPERADOR` pode consultar dados e registrar entradas, saídas e transferências; `ADMIN` também pode cadastrar e editar produtos, cadastrar fornecedor/depósito e fazer ajustes.

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/auth/login` | Público | Autentica e emite JWT |
| `GET` | `/products` | ADMIN, OPERADOR | Lista produtos |
| `POST` | `/products` | ADMIN | Cadastra produto |
| `PUT` | `/products/{productId}` | ADMIN | Atualiza produto |
| `PATCH` | `/products/{productId}/activation` | ADMIN | Ativa ou inativa produto |
| `GET` | `/products/replenishment` | ADMIN, OPERADOR | Lista produtos abaixo do mínimo |
| `POST` | `/suppliers` | ADMIN | Cadastra fornecedor |
| `GET` | `/suppliers` | ADMIN, OPERADOR | Lista fornecedores |
| `POST` | `/warehouses` | ADMIN | Cadastra depósito |
| `GET` | `/warehouses` | ADMIN, OPERADOR | Lista depósitos |
| `POST` | `/stock-movements/entries` | ADMIN, OPERADOR | Registra entrada |
| `POST` | `/stock-movements/exits` | ADMIN, OPERADOR | Registra saída |
| `POST` | `/stock-movements/transfers` | ADMIN, OPERADOR | Transfere entre depósitos |
| `POST` | `/stock-movements/adjustments` | ADMIN | Registra ajuste |
| `GET` | `/stock-balances?sku=…&warehouseId=…` | ADMIN, OPERADOR | Consulta saldo |
| `GET` | `/stock-balances/all` | ADMIN, OPERADOR | Lista saldos por produto e depósito |
| `GET` | `/stock-movements` | ADMIN, OPERADOR | Extrato com filtros e paginação |
| `GET` | `/inventory/value` | ADMIN, OPERADOR | Valor total do estoque |

O extrato aceita `sku`, `warehouseId`, `type`, `occurredFrom`, `occurredTo`, `oldestFirst`, `page` (base zero) e `size` (1–100). Erros da API seguem o formato RFC 7807 (`ProblemDetail`). A consulta de reposição informa saldo atual, estoque mínimo e quantidade faltante.

## Decisões de arquitetura

### ADR: arquitetura hexagonal

Ports mantêm as regras de negócio independentes de HTTP, banco e framework, permitindo testar o domínio e casos de uso sem iniciar Spring. O custo é mais tipos e mappers do que em uma aplicação CRUD direta; para este projeto, o isolamento e a testabilidade são mais importantes.

### ADR: domínio separado de JPA

Entidades JPA refletem necessidades de persistência (identificadores, versão e anotações) e não são o modelo de negócio. Classes separadas preservam o domínio sem dependências e permitem alterar o mapeamento do banco; o trade-off é manter mappers explícitos.

### ADR: lock otimista para saldos

Cada saldo usa `@Version`. Em conflito, o adapter converte a falha para conflito de aplicação e o caso de uso de saída tenta novamente até três vezes; se persistir, a API responde conflito (`409`). Para o perfil de acesso esperado, conflitos são menos comuns que leituras/escritas independentes, então evitar bloqueios prolongados é preferível.

Lock pessimista reduziria tentativas concorrentes ao serializar acesso ao saldo, mas pode manter transações e conexões bloqueadas, reduzir throughput e aumentar risco de deadlock. Se a contenção ficar alta, vale medir a taxa de conflitos antes de reconsiderá-lo.

### ADR: movimentações imutáveis

Uma movimentação representa um fato de auditoria e, portanto, não é editada nem removida pelos casos de uso; correções são novas movimentações. O saldo é atualizado na mesma operação transacional para consultas eficientes, enquanto o histórico permite rastrear as alterações.

### ADR: custo médio ponderado

O custo médio é recalculado ao receber estoque considerando quantidade e custo existentes mais a nova entrada. É uma regra simples para estimar valor de estoque sem manter lotes individuais; o trade-off é não fornecer rastreamento de custo por lote, como FIFO.

## Testes e qualidade

A suíte segue uma pirâmide: testes unitários de domínio e use cases (JUnit/Mockito, sem Spring), testes de integração de persistência com PostgreSQL via Testcontainers, testes de API com MockMvc e testes Angular básicos dos serviços e shell.

`HexagonalArchitectureTest` usa ArchUnit para falhar o build quando o domínio depende de frameworks/infraestrutura, application depende de adapters/infrastructure, adapters internos e externos dependem entre si, ou use cases importam dependências além de domínio e ports. JaCoCo gera relatório e `mvn verify` exige pelo menos 80% de cobertura de linhas no domínio.

```bash
mvn -B verify
npm --prefix frontend ci
npm --prefix frontend test -- --watch=false --browsers=ChromeHeadless
npm --prefix frontend run build
```

Os testes Testcontainers precisam de Docker acessível ao processo de testes; sem Docker, são ignorados por configuração. O workflow do GitHub Actions executa `mvn --batch-mode verify` em Java 21 e publica o relatório JaCoCo como artefato.

## Limitações conhecidas e próximos passos

- O frontend pede o UUID do depósito manualmente, pois a API ainda não expõe listagem de depósitos. O cadastro de fornecedor/depósito também é apenas via API.
- O extrato do frontend mostra o depósito de origem; para transferências, a resposta da API contém também o destino, que poderia ser apresentado na tabela.
- O custo monetário é armazenado com duas casas decimais; movimentações por lote e outros métodos de custeio não fazem parte do MVP.
- O frontend ainda não está incluído no workflow de CI. A imagem Docker compila a aplicação, mas não executa os testes Angular.
- Próximos passos: adicionar seleção de depósitos, estender os testes de UI/auth e integração Angular, adicionar build/teste frontend ao CI e revisar/atualizar as dependências Angular reportadas pelo `npm ci`.
