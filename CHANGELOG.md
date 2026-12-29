# Changelog

Todas as alterações relevantes do ByteStore serão documentadas neste arquivo.

## [1.0.0] - 2026-12-29

Primeira versão estável do MVP da API REST de e-commerce para tecnologia e hardware.

### Adicionado

- CRUD de categorias e produtos, com validação de entrada e identificadores UUID.
- Gestão de estoque com consulta, entradas e saídas, impedindo saldo negativo.
- Criação e consulta de pedidos com snapshot histórico de SKU, nome e preços dos itens.
- Baixa transacional de estoque na criação de pedidos, com proteção contra concorrência e rollback integral em caso de falha.
- Persistência com Spring Data JPA, Hibernate, H2 em memória e migrações Flyway.
- Empacotamento WAR e suporte a implantação em Apache Tomcat externo.
- Health check com Spring Boot Actuator.
- Pipeline GitHub Actions com build, testes, cobertura, análise estática e verificação de dependências.
- Análise SonarQube Cloud integrada ao fluxo de Pull Requests e à branch principal.

### Plataforma

- Java 21.
- Spring Boot 4.2.1.
- Apache Tomcat 11.0.30 para validação de implantação externa.
- Maven, Jackson 3, Spring Data JPA, Flyway e H2.

### Qualidade e segurança

- JaCoCo: 95,24% de cobertura de linhas (240/252) e 82,35% de branches (28/34) na execução de PR #10.
- SpotBugs concluído sem bloquear a build.
- OWASP Dependency-Check: nenhuma vulnerabilidade identificada no relatório da execução de PR #10; gate CVSS 7.0 aprovado.
- SonarQube Cloud Quality Gate: aprovado na análise da PR #10.
- WAR implantado em Tomcat 11.0.30 no GitHub Actions; health check do Actuator retornou `UP`.
- CI pós-merge em `development` concluída com sucesso no run #82.

### Limitações conhecidas

- Autenticação e autorização não fazem parte deste MVP.
- H2 é utilizado em memória; os dados são descartados quando a aplicação é encerrada.
- Carrinho persistente, pagamento real, frontend e microsserviços estão fora do escopo desta versão.

### Evidências

- [Pull Request #10 — integração SonarQube e atualização de dependências](https://github.com/Vitor-C-Souza/ByteStore/pull/10).
- [GitHub Actions — validação da PR #10 (run #81)](https://github.com/Vitor-C-Souza/ByteStore/actions/runs/52596763500).
- [GitHub Actions — CI pós-merge em development (run #82)](https://github.com/Vitor-C-Souza/ByteStore/actions/runs/52597461584).

> Os resultados de cobertura e segurança são uma fotografia das execuções citadas, não uma garantia contra vulnerabilidades futuras.
