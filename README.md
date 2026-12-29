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
- JUnit 5 / Mockito

## Escopo inicial

- Cadastro e consulta de categorias
- Cadastro e consulta de produtos
- Consulta e atualização simples de estoque
- Criação e consulta de pedidos

Autenticação e pagamentos reais estão fora do escopo inicial. O desenvolvimento será incremental, mantendo o projeto pequeno e evolutivo.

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

## Testes

Execute a suíte automatizada com:

```bash
mvn clean verify
```

Os testes usam o H2 em memória; não precisam de Docker.

## Desenvolvimento do catálogo

A Fase 2 está em andamento. O primeiro passo implementa a persistência de categorias e produtos:

- Categoria com nome e descrição.
- Produto com SKU, nome, descrição, preço e categoria.
- Relacionamento muitos-para-um entre produto e categoria.
- Migration Flyway `V1__create_catalog_tables.sql`.
- Validação do schema pelo Hibernate (`ddl-auto: validate`).
- Teste de persistência e relacionamento usando Spring Boot Test.

Os endpoints REST, DTOs e regras de negócio do catálogo serão adicionados nos próximos passos desta fase.

## Objetivo de aprendizagem: Apache Tomcat

A aplicação começa usando o Tomcat embutido do Spring Boot. Em uma fase posterior, será configurada para empacotamento WAR e implantação em uma instalação externa do Apache Tomcat. Vamos estudar o ciclo de inicialização, o tratamento de requisições, a integração com o Spring MVC e a configuração do servidor.

## Progresso

- Fase 1/7 — Fundação: concluída.
- Fase 2/7 — Catálogo: em andamento (modelagem e persistência).
- Próxima etapa: DTOs, validações, serviços e endpoints REST de categorias e produtos.
