# ByteStore

API REST enxuta de uma loja de tecnologia e hardware, desenvolvida como projeto prático de aprendizagem de Spring Boot e Apache Tomcat.

## Stack

- Java 21
- Spring Boot 3.5.x
- Maven
- Spring Web
- Spring Data JPA / Hibernate
- H2 Database (em memória)
- Flyway
- Jakarta Validation
- Lombok
- Spring Boot Actuator
- JUnit 5 / Mockito / Spring Boot Test

## Escopo do MVP

- Cadastro, consulta, atualização e remoção de categorias.
- Cadastro, consulta, atualização e remoção de produtos.
- Produto vinculado a uma categoria.
- Consulta e atualização simples de estoque (próxima fase).
- Criação e consulta de pedidos simplificados (fase futura).

Autenticação, carrinho persistente, pagamentos reais e frontend não fazem parte deste MVP. A ideia é concluir uma API pequena e funcional antes de pensar em evoluções.

## Executar a aplicação

Não é necessário instalar um banco de dados nem utilizar Docker. O H2 é iniciado automaticamente em memória quando a aplicação sobe.

```bash
mvn spring-boot:run
```

API: http://localhost:8080

Health check: http://localhost:8080/actuator/health

Console H2: http://localhost:8080/h2-console

Configuração JDBC do H2:

- JDBC URL: `jdbc:h2:mem:bytestore`
- User: `sa`
- Password: (vazio)

Os dados do H2 em memória são descartados quando a aplicação é encerrada.

## Testes

Execute a suíte automatizada com:

```bash
mvn clean verify
```

Os testes usam H2 em memória e não precisam de Docker. A suíte atual contém 7 testes: 6 testes de integração da API (CRUD, validações, rejeição de UUID inválido, proteção de categoria com produtos, rejeição de nomes/SKUs duplicados mesmo com espaços nas extremidades e atualização mantendo o próprio nome/SKU) e 1 teste de persistência JPA.

## API do catálogo

### Categorias

| Método | Endpoint | Descrição |
| --- | --- | --- |
| GET | `/api/categories` | Lista categorias |
| GET | `/api/categories/{id}` | Consulta uma categoria |
| POST | `/api/categories` | Cadastra categoria |
| PUT | `/api/categories/{id}` | Atualiza categoria |
| DELETE | `/api/categories/{id}` | Remove categoria sem produtos vinculados |

Exemplo de criação:

```json
{
  "name": "Periféricos",
  "description": "Acessórios para computadores"
}
```

### Produtos

| Método | Endpoint | Descrição |
| --- | --- | --- |
| GET | `/api/products` | Lista produtos |
| GET | `/api/products/{id}` | Consulta um produto |
| POST | `/api/products` | Cadastra produto |
| PUT | `/api/products/{id}` | Atualiza produto |
| DELETE | `/api/products/{id}` | Remove produto |

Exemplo de criação:

```json
{
  "sku": "MOU-001",
  "name": "Mouse sem fio",
  "description": "Mouse óptico USB",
  "price": 129.90,
  "categoryId": "550e8400-e29b-41d4-a716-446655440000"
}
```

Todos os identificadores técnicos (IDs de categorias, produtos e relacionamentos) usam UUID. O UUID é gerado automaticamente pela aplicação por meio do Hibernate. O SKU continua sendo o identificador comercial único do produto. Os campos são validados na entrada. Preços devem ser positivos e ter no máximo duas casas decimais. Nomes de categorias e SKUs de produtos são únicos.

## Valores monetários

Os valores monetários usam `BigDecimal` no Java e `DECIMAL(12, 2)` no banco de dados. O preço do produto já segue esse padrão na entidade, nos DTOs e na validação da API. Preços aceitam no máximo duas casas decimais; valores com precisão maior são rejeitados.

Na fase de pedidos, o preço unitário de cada item, o subtotal do item e o total do pedido também deverão usar `BigDecimal`, sem conversões para `float` ou `double`.
## Persistência

- O Flyway cria as tabelas a partir de `src/main/resources/db/migration`.
- O Hibernate usa `ddl-auto: validate`: valida o schema, mas não cria nem altera tabelas.
- H2 é o banco padrão para desenvolvimento e testes, sem dependência de Docker.

## Objetivo de aprendizagem: Apache Tomcat

A aplicação começa usando o Tomcat embutido do Spring Boot. Em uma fase posterior, será configurada para empacotamento WAR e implantação em uma instalação externa do Apache Tomcat. Vamos estudar o ciclo de inicialização, o tratamento de requisições, a integração com o Spring MVC e a configuração do servidor.

## Progresso

- Fase 1/6 — Fundação: concluída.
- Fase 2/6 — Catálogo: em andamento (persistência, DTOs, validações, serviços, endpoints e testes de integração).
- Próxima fase: estoque simples, com validação para impedir saldo negativo.

O projeto será evoluído em etapas pequenas. Não serão adicionadas camadas ou tecnologias que não sejam necessárias para o MVP.
