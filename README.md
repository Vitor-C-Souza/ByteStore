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

Autenticação, carrinho persistente e pagamentos reais estão fora do escopo inicial.

## Executar a aplicação

Não é necessário instalar um banco de dados nem utilizar Docker. O H2 é iniciado automaticamente em memória quando a aplicação sobe.

```bash
mvn spring-boot:run
```

API: http://localhost:8080

Health check: http://localhost:8080/actuator/health

Console H2: http://localhost:8080/h2-console

Configuração JDBC do H2:
- JDBC URL: jdbc:h2:mem:bytestore
- User: sa
- Password: (vazio)

## Objetivo de aprendizagem
A aplicação começará usando o Tomcat embutido do Spring Boot. Depois, será configurada para empacotamento WAR e implantação em uma instalação externa do Apache Tomcat, incluindo configuração de DataSource/JNDI e diagnóstico operacional.

## Status
Fundação inicial criada. Próxima etapa: implementar o módulo de catálogo.