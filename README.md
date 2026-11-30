# Banco Digital — API de Transferências

API REST simplificada para um banco digital: gestão básica de contas, transferência de fundos entre contas, consulta de movimentações e notificação após transferências concluídas.

## Stack

- Java 17
- Spring Boot 3.3.5 (Web, Data JPA, Validation)
- H2 (em memória)
- RabbitMQ (fila de notificações simuladas)
- springdoc-openapi (Swagger UI)
- Maven
- JUnit 5 + Mockito

## Como rodar

### Com Docker

Pré-requisito: Docker com Docker Compose.

```bash
cd banco-digital
docker compose up --build -d
```

O comando inicia a API e o RabbitMQ. Para encerrar, execute `docker compose down`.
Se necessário, altere as portas do host com as variáveis `APP_PORT`,
`RABBITMQ_PORT` e `RABBITMQ_MANAGEMENT_PORT`.

Por exemplo, se as portas padrão estiverem ocupadas:

```bash
APP_PORT=18082 RABBITMQ_PORT=25672 RABBITMQ_MANAGEMENT_PORT=25673 \
  docker compose up --build -d
```

Nesse caso, a API estará em `http://localhost:18082` e o console do RabbitMQ em
`http://localhost:25673`. Para acompanhar a inicialização e as notificações,
execute `docker compose logs -f app`.

Após iniciar:

- Swagger UI: http://localhost:8080/swagger-ui.html
- Documentação OpenAPI (JSON): http://localhost:8080/v3/api-docs
- Console do H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:bancodb`, usuário `sa`, senha vazia)
- Console do RabbitMQ: http://localhost:15672 (usuário e senha `guest`)

Ao iniciar, 5 clientes são carregados automaticamente (ver `config/DataSeeder.java`). Para desativar, use `banco.seed.enabled=false`.

### Sem Docker para a API

Pré-requisitos: JDK 17+, Maven 3.8+ e RabbitMQ em `localhost:5672`.

```bash
docker compose up -d rabbitmq
mvn spring-boot:run
```

Para usar outra instalação do RabbitMQ, configure as propriedades
`spring.rabbitmq.host`, `spring.rabbitmq.port`, `spring.rabbitmq.username` e
`spring.rabbitmq.password`. O projeto usa `.mvn/settings.xml` para acessar o
Maven Central sem o espelho configurado no `~/.m2/settings.xml`. Execute os
comandos Maven a partir da raiz do projeto. Na IDE, se necessário, selecione
`.mvn/settings.xml` como arquivo de configurações e recarregue o projeto.

### Executar os testes

```bash
mvn test
```

## Endpoints

| Método | Caminho | Descrição |
|---|---|---|
| POST | `/api/accounts` | Cria conta (`name`, `initialBalance`) |
| GET | `/api/accounts` | Lista contas |
| GET | `/api/accounts/{id}` | Consulta conta |
| GET | `/api/accounts/{id}/transactions?page=0&size=20` | Movimentações da conta (paginado, mais recentes primeiro) |
| POST | `/api/transfers` | Transfere valor (`fromAccountId`, `toAccountId`, `amount`) |

Erros são retornados como `ProblemDetail` (RFC 7807):
- `404` conta não encontrada
- `422` regra de negócio (saldo insuficiente, mesma conta de origem e destino)
- `400` validação de entrada

## Decisões de design e arquitetura

### Consistência nas transferências

- A transferência roda em uma única transação (`@Transactional`) e faz débito, crédito e registro da movimentação de forma atômica.
- As duas contas são bloqueadas com `SELECT ... FOR UPDATE` (`@Lock(PESSIMISTIC_WRITE)` em `AccountRepository.findByIdForUpdate`).
- As contas são sempre bloqueadas em **ordem crescente de ID**, independentemente da direção da transferência. Isso evita deadlock quando A→B e B→A ocorrem ao mesmo tempo.
- A entidade `Account` tem `@Version`, como uma proteção adicional contra atualizações perdidas.
- Valores monetários usam `BigDecimal` com escala 2. Nunca use `double`.

### Notificações

- Após a transferência, o serviço publica um `TransferCompletedEvent` (Spring `ApplicationEventPublisher`).
- O `TransferNotificationListener` escuta com `@TransactionalEventListener(phase = AFTER_COMMIT)`. Assim, a notificação só é enviada se a transação foi confirmada. Uma transferência revertida não gera notificação.
- A implementação `RabbitNotificationService` publica o evento na fila durável `transfer-notifications` do RabbitMQ. O consumidor lê a mensagem e registra uma notificação simulada em log; nenhum e-mail, SMS ou push é enviado.

### Camadas

- `controller`: HTTP e documentação OpenAPI. Não contém regra de negócio.
- `service`: regras de negócio e transações.
- `repository`: acesso a dados (Spring Data JPA).
- `domain`: entidades (`Account`, `Transaction`) com as regras de débito e crédito.
- `dto`: records de request e response. Entidades JPA não são expostas diretamente.
- `event` / `notification`: desacoplamento da notificação.
- `exception`: exceções de domínio e `GlobalExceptionHandler`.

### Outras decisões

- `spring.jpa.open-in-view=false`: o acesso lazy fica restrito à camada de serviço.
- Paginação das movimentações com tamanho limitado (1–100) para evitar consultas excessivas.

## Testes

- Testes unitários com Mockito para `TransferService` (sucesso, saldo insuficiente, mesma conta, conta inexistente, ordem de bloqueio, publicação do evento) e `AccountService`.

## Limitações e trabalho futuro

- Não há chave de idempotência: um cliente que reenviar a mesma requisição por timeout gerará uma segunda transferência. Próximo passo natural: header `Idempotency-Key`.
- A publicação ocorre após o commit, mas não é atômica com ele: se o RabbitMQ estiver indisponível ou a aplicação parar antes da publicação, a transferência permanece concluída e a notificação pode ser perdida. Não há outbox transacional nem confirmação de publicação.
- A fila é durável, mas o Docker Compose não configura volume persistente para o RabbitMQ; remover o contêiner apaga seus dados.
- Não há autenticação nem autorização.
- O banco é H2 em memória, então os dados não persistem entre execuções. Para produção, troque para PostgreSQL e use migrações (Flyway).
- Não há cache nem rate limiting.
