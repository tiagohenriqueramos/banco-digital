# Banco Digital — API de Transferências

API REST simplificada para um banco digital: gestão básica de contas, transferência de fundos entre contas, consulta de movimentações e notificação após transferências concluídas.

## Stack

- Java 17
- Spring Boot 3.3.5 (Web, Data JPA, Validation)
- H2 (em memória)
- springdoc-openapi (Swagger UI)
- Maven
- JUnit 5 + Mockito

## Como rodar

Pré-requisitos: JDK 17+ e Maven 3.8+.

```bash
cd banco-digital
mvn spring-boot:run
```

Após iniciar:

- Swagger UI: http://localhost:8080/swagger-ui.html
- Documentação OpenAPI (JSON): http://localhost:8080/v3/api-docs
- Console do H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:bancodb`, usuário `sa`, senha vazia)

Ao iniciar, 5 clientes são carregados automaticamente (ver `config/DataSeeder.java`). Para desativar, use `banco.seed.enabled=false`.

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
- O canal de notificação é a interface `NotificationService`. A implementação atual (`LoggingNotificationService`) apenas registra em log. O enunciado não define o canal (e-mail, push, SMS), então a troca por um canal real é um ponto de extensão.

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
- Não há política de retry nem circuit breaker para o canal de notificação. Uma falha no envio hoje não é reprocessada. Uma evolução seria usar uma outbox transacional.
- Não há autenticação nem autorização.
- O banco é H2 em memória, então os dados não persistem entre execuções. Para produção, troque para PostgreSQL e use migrações (Flyway).
- Não há cache nem rate limiting.
