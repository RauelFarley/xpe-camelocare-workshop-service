# CameloCare — Workshop Service

O CameloCare conecta ciclistas a oficinas especializadas em manutenção de bicicletas. O Workshop Service gerencia o cadastro e a configuração administrativa das oficinas. Ele mantém seus dados em um banco PostgreSQL próprio, independente dos bancos dos demais microsserviços.

## Funcionalidades

- Cadastrar, consultar, listar e atualizar oficinas.
- Configurar dias de funcionamento e capacidade diária fixa de atendimento.
- Cadastrar e substituir as categorias `REVISION` e `REPAIR`.
- Definir o intervalo recomendado entre revisões, em dias.
- Ativar e desativar oficinas explicitamente.

## Tecnologias

| Tecnologia | Uso |
| --- | --- |
| Java 21, Spring Boot 3.5.16 e Maven Wrapper | Compilação e execução da aplicação |
| Spring Web e Jakarta Bean Validation | Endpoints REST e validação dos campos de entrada |
| Spring Data JPA, Hibernate e PostgreSQL | Persistência e consultas |
| Flyway Core e Flyway PostgreSQL | Migrações versionadas |
| Spring Boot Actuator | Verificação da saúde da aplicação |
| Lombok | Geração de acessores nas entidades |
| Spring Boot Starter Test, JUnit 5, Mockito, MockMvc e H2 | Testes automatizados |

## Arquitetura

Os controllers recebem e validam DTOs HTTP, convertem os dados em comandos internos e chamam o `WorkshopManagementService`. O serviço aplica regras de negócio e coordena as transações. Os repositórios Spring Data JPA consultam e persistem as entidades no PostgreSQL. Os DTOs de resposta selecionam os campos do contrato HTTP. O enum `ServiceType` representa as categorias de serviço. O Flyway mantém o esquema versionado.

```text
src/
├── main/
│   ├── java/br/com/rfsoft/camelocare/workshop/
│   │   ├── WorkshopServiceApplication.java
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── entity/
│   │   ├── enums/
│   │   ├── exception/
│   │   ├── repository/
│   │   └── service/
│   │       └── command/
│   └── resources/
│       ├── application.yml
│       └── db/migration/V1__create_workshop_tables.sql
└── test/
    ├── java/br/com/rfsoft/camelocare/workshop/
    │   ├── WorkshopServiceApplicationTests.java
    │   ├── controller/
    │   ├── repository/
    │   └── service/
    └── resources/application-test.yml
```

## Modelo de dados

| Tabela | Dados e restrições |
| --- | --- |
| `workshop` | Cadastro, endereço, capacidade diária, situação e timestamps. ID gerado por identidade. CNPJ e e-mail obrigatórios e únicos. |
| `workshop_working_day` | Dias de funcionamento armazenados pelo nome do `DayOfWeek`. A PK composta `(workshop_id, day_of_week)` impede repetição de dia por oficina. |
| `workshop_service` | Categorias com ID gerado por identidade, tipo textual, intervalo de revisão opcional e indicador de atividade. `UNIQUE (workshop_id, type)` impede repetição de categoria. |

Os dias e as categorias têm chaves estrangeiras para `workshop.id`. A oficina tem relação um-para-muitos com as categorias. A PK dos dias e a restrição de unicidade das categorias já oferecem índices que começam por `workshop_id`.

## API REST

| Método | Endpoint | Resposta de sucesso |
| --- | --- | --- |
| POST | `/api/v1/workshops` | `201 Created`, dados da oficina e cabeçalho `Location`. |
| GET | `/api/v1/workshops` | `200 OK`, array de oficinas ou `[]`. |
| GET | `/api/v1/workshops/{id}` | `200 OK`, dados da oficina. |
| PUT | `/api/v1/workshops/{id}` | `200 OK`, dados cadastrais, capacidade e dias atualizados. |
| GET | `/api/v1/workshops/{id}/services` | `200 OK`, categorias oferecidas. |
| PUT | `/api/v1/workshops/{id}/services` | `200 OK`, categorias atualizadas. Os IDs das categorias mantidas são preservados. |
| PATCH | `/api/v1/workshops/{id}/activate` | `200 OK`, oficina ativa. |
| PATCH | `/api/v1/workshops/{id}/deactivate` | `200 OK`, oficina inativa. |

O PUT cadastral preserva `id`, `createdAt`, `active` e as categorias existentes. Use o PUT de `/services` para substituir as categorias. O tratamento global usa `application/problem+json` para erros `400` de entrada ou regra de negócio, `404` de recurso inexistente e `409` de duplicidade.

### Exemplos de requisição

Os corpos abaixo usam `Content-Type: application/json` e dados sintéticos.

**Cadastro de oficina** com `POST /api/v1/workshops`.

```json
{
  "name": "Oficina de Exemplo",
  "cnpj": "00.000.000/9876-03",
  "email": "oficina@example.test",
  "zipCode": "01234-567",
  "street": "Rua Exemplo",
  "number": "10",
  "neighborhood": "Bairro Exemplo",
  "city": "São Paulo",
  "state": "SP",
  "dailyCapacity": 5,
  "workingDays": ["MONDAY", "SATURDAY"],
  "services": [
    {"type": "REVISION", "revisionIntervalDays": 90},
    {"type": "REPAIR", "revisionIntervalDays": null}
  ]
}
```

**Substituição de categorias** com `PUT /api/v1/workshops/{id}/services`. Use o ID retornado no cadastro.

```json
[
  {"type": "REVISION", "revisionIntervalDays": 120},
  {"type": "REPAIR", "revisionIntervalDays": null}
]
```

## Regras de negócio

- O CNPJ é normalizado para 14 dígitos, validado pelos dígitos verificadores e deve ser único. O e-mail é normalizado para minúsculas e também deve ser único.
- O CEP é normalizado para oito dígitos e a UF para duas letras maiúsculas.
- A capacidade diária deve ser positiva. A oficina deve ter pelo menos um dia de funcionamento e uma categoria.
- Categorias repetidas são rejeitadas. `REVISION` exige intervalo positivo em dias. `REPAIR` exige intervalo nulo ou omitido.
- Novas oficinas começam ativas. A situação muda pelas operações explícitas de ativação e desativação.

## Execução local

Use JDK 21 e uma instância PostgreSQL com o banco `camelocare_workshop_db` disponível. O Maven Wrapper acompanha o projeto. A URL JDBC padrão é `jdbc:postgresql://localhost:5432/camelocare_workshop_db`. A conta local precisa conseguir se conectar e aplicar a migration no esquema de destino.

Para usar parâmetros do seu ambiente, configure `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` no processo da aplicação.

Na raiz do serviço, execute no PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

A API usa `http://localhost:8082`. Consulte `http://localhost:8082/actuator/health` para verificar a saúde. Na inicialização, o Flyway aplica as migrações pendentes e o Hibernate valida o esquema com `ddl-auto: validate`.

## Testes

```powershell
.\mvnw.cmd -B -ntp clean test
```

| Categoria | Cobertura | Casos aprovados |
| --- | --- | ---: |
| Testes unitários | Validação de CNPJ e regras de negócio com JUnit 5 e Mockito. | 28 |
| Testes MVC | Rotas, validação e tratamento de erros com MockMvc. | 23 |
| Persistência | Consultas, restrições e atualização com H2 em memória. | 6 |
| Contexto | Inicialização Spring Boot com perfil `test`. | 1 |
| **Total** | | **58** |

O perfil de teste usa H2 em modo PostgreSQL e aplica a mesma V1 com Flyway. A suíte automatizada dispensa uma instância PostgreSQL.

## Limitações do MVP

Autenticação, exclusão de oficinas, agendamentos, controle de ocupação de vagas e avaliações ficam fora do escopo atual. Agendamentos, ocupação efetiva e avaliações pertencem ao Appointment Service. A capacidade diária cadastrada no Workshop é uma configuração administrativa.

## Contexto acadêmico

O CameloCare integra a pós-graduação em Arquitetura de Software com IA da XP Educação.

## Swagger UI e OpenAPI

- [Swagger UI](http://localhost:8082/swagger-ui/index.html)
- [Documento OpenAPI](http://localhost:8082/v3/api-docs)

Inicie o serviço na porta 8082 e abra a interface para consultar parâmetros, corpos e respostas.
