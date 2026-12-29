# ByteStore

API REST enxuta de uma loja de tecnologia e hardware, desenvolvida como projeto prático de aprendizagem de Spring Boot e Apache Tomcat.

## Stack

- Java 21
- Spring Boot 4.2.1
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
- Consulta e ajuste simples de estoque, impedindo saldo negativo.
- Criação e consulta de pedidos, com snapshot de itens/preços e baixa transacional do estoque.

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

Os testes usam H2 em memória e não precisam de Docker. A suíte atual contém 17 testes: 14 testes de integração da API (CRUD, validações, catálogo, estoque e pedidos, incluindo snapshot de preços, baixa de estoque e rollback integral em caso de estoque insuficiente), 1 teste de persistência JPA e 2 testes unitários de imutabilidade dos DTOs de pedido.

## Qualidade e segurança

O comando `mvn clean verify` executa os testes, gera o relatório JaCoCo e verifica a cobertura mínima de 80% das linhas e 70% dos branches. O SpotBugs também é executado no ciclo `verify`, falhando o build para achados de severidade alta ou crítica.

Relatório de cobertura HTML: `target/site/jacoco/index.html`.

A análise de vulnerabilidades de dependências é opcional e fica isolada no profile `security`, para não tornar o build comum lento nem depender da atualização do banco CVE a cada execução. Execute `mvn -Psecurity clean verify`; configure a variável de ambiente `NVD_API_KEY` (chave gratuita obtida no portal NVD) antes da primeira execução. A atualização inicial da base CVE pode ser demorada, especialmente sem a chave, devido aos limites de consulta da NVD. No GitHub Actions, o workflow restaura o diretório local de dados do Dependency-Check (`~/.m2/repository/org/owasp/dependency-check-data/`) e salva explicitamente a base atualizada antes de aplicar o gate final de segurança, inclusive quando a análise encontra vulnerabilidades. A chave do cache inclui a versão 13.1.0 do Dependency-Check e cada execução cria uma nova chave, enquanto `restore-keys` recupera o cache anterior; assim, as atualizações feitas durante a análise podem ser reaproveitadas na próxima execução. A análise continua sendo executada em cada CI com `NVD_API_KEY`, para detectar vulnerabilidades recém-publicadas mesmo quando o código e as dependências não mudaram. O relatório é gerado em `target/dependency-check-report.html` e `target/dependency-check-report.json`. O build falha quando encontra vulnerabilidade com CVSS igual ou superior a 7.0.

### SonarQube Cloud

O projeto `Vitor-C-Souza_ByteStore` é analisado pela organização `vitor-c-souza` no SonarQube Cloud. O GitHub Actions executa o SonarScanner for Maven em dois cenários: (1) análise completa quando há `push` na branch principal `main`; (2) análise de Pull Requests direcionadas a `development` ou `main`. Pushes em `development` e em branches de trabalho continuam executando build, testes e Dependency-Check, mas não iniciam análise independente de branch no SonarQube Cloud, pois o plano atual da organização permite análise completa somente na branch principal. Isso evita a falha `Organization is not allowed to access data from non main branches` sem desativar a análise de PRs. A análise completa da `main` só será executada depois que esta configuração chegar à branch principal e ocorrer um novo push nela. As análises importam:

- Cobertura JaCoCo pelo relatório XML em `target/site/jacoco/jacoco.xml`.
- Achados SpotBugs e vulnerabilidades OWASP Dependency-Check por meio de um relatório genérico de issues externas.
- Análise nativa de código Java e o Quality Gate do SonarQube Cloud.

O script `.github/scripts/convert_quality_reports.py` converte o XML do SpotBugs e o JSON do Dependency-Check para o formato genérico aceito por `sonar.externalIssuesReportPaths`; quatro testes automatizados cobrem a conversão, o mapeamento de localização e a classificação de severidade. Vulnerabilidades de dependências são vinculadas à declaração da dependência direta no `pom.xml` quando a relação transitiva permite identificá-la; caso contrário, ficam vinculadas ao início do POM. Os relatórios originais HTML/JSON continuam disponíveis em `target` e são publicados como artefato do GitHub Actions por 14 dias.

Para consultar o inventário completo de achados, abra a análise da branch principal `main` no projeto SonarQube Cloud e acesse **Issues**; a análise de Pull Request mostra apenas os problemas atribuídos às alterações daquela PR, então vulnerabilidades preexistentes em dependências podem não aparecer nela. Os achados importados são issues externas: suas regras não aparecem na página **Rules** nem nos Quality Profiles; a origem continua sendo o Dependency-Check. O relatório HTML/JSON original permanece disponível no artefato `quality-reports` do GitHub Actions para investigação detalhada. Enquanto a configuração ainda não tiver chegado à `main`, consulte os relatórios do artefato da execução para visualizar a lista completa de CVEs.

#### Configuração necessária no GitHub e SonarQube Cloud

1. No SonarQube Cloud, desative **Automatic Analysis** para este projeto, pois a análise baseada em CI não pode executar simultaneamente com a análise automática.
2. Gere um token com permissão **Execute Analysis** no projeto.
3. Cadastre o token como GitHub Actions Secret com o nome `SONAR_TOKEN`.
4. Mantenha o secret `NVD_API_KEY` configurado para permitir a atualização da base de vulnerabilidades da NVD.

O workflow usa a chave de projeto `Vitor-C-Souza_ByteStore` e a organização `vitor-c-souza`. Se `SONAR_TOKEN` não estiver configurado, a análise do SonarQube Cloud será ignorada com um aviso. Se `NVD_API_KEY` não estiver disponível, a etapa de Dependency-Check será ignorada; a análise SonarQube ainda poderá importar os achados do SpotBugs, mas não haverá issues de dependências nessa execução.

A etapa de Dependency-Check pode falhar quando encontrar CVSS igual ou superior a 7.0, mas o workflow continua temporariamente para converter e enviar os relatórios ao SonarQube Cloud. Ao final, o gate de segurança reprova o job, preservando o bloqueio original. O scanner também aguarda o resultado do Quality Gate do SonarQube Cloud.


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

## Estoque

Todo produto começa com estoque igual a zero. A quantidade é persistida em products.stock_quantity, com restrição no banco para impedir valores negativos.

| Método | Endpoint | Descrição |
| --- | --- | --- |
| GET | /api/products/{productId}/stock | Consulta o estoque de um produto |
| PATCH | /api/products/{productId}/stock | Ajusta a quantidade em estoque |

O ajuste recebe uma variação, não um novo saldo absoluto: valores positivos adicionam unidades e valores negativos retiram unidades.

Exemplo de entrada para adicionar 10 unidades: {"quantityChange": 10}.

Ajustes iguais a zero são rejeitados com HTTP 400. Uma operação que deixaria o estoque negativo é rejeitada com HTTP 409, sem alterar a quantidade armazenada. Produto inexistente retorna HTTP 404.
## Pedidos

| Método | Endpoint | Descrição |
| --- | --- | --- |
| POST | `/api/orders` | Cria um pedido e baixa o estoque dos produtos |
| GET | `/api/orders` | Lista pedidos do mais recente para o mais antigo |
| GET | `/api/orders/{id}` | Consulta um pedido e seus itens |

O corpo da criação recebe uma lista de produtos e quantidades. Cada produto pode aparecer apenas uma vez por pedido; o limite é de 50 itens. O preço unitário, SKU e nome são copiados para o item no momento da compra, preservando o histórico mesmo que o cadastro do produto seja alterado depois. O subtotal de cada item e o total do pedido são calculados com `BigDecimal`.

A criação e a baixa de estoque acontecem na mesma transação. Os produtos são bloqueados durante a operação para evitar que pedidos concorrentes ou ajustes manuais consumam o mesmo saldo. Se algum item não tiver estoque suficiente, o pedido inteiro é rejeitado com HTTP 409 e nenhuma quantidade é alterada. Produto inexistente retorna HTTP 404 e dados inválidos retornam HTTP 400.

## Valores monetários

Os valores monetários usam `BigDecimal` no Java e `DECIMAL(12, 2)` no banco de dados. O preço do produto já segue esse padrão na entidade, nos DTOs e na validação da API. Preços aceitam no máximo duas casas decimais; valores com precisão maior são rejeitados.

Os pedidos já usam `BigDecimal` para preço unitário, subtotal de cada item e total, sem conversões para `float` ou `double`.
## Persistência

- O Flyway cria as tabelas a partir de `src/main/resources/db/migration`.
- O Hibernate usa `ddl-auto: validate`: valida o schema, mas não cria nem altera tabelas.
- H2 é o banco padrão para desenvolvimento e testes, sem dependência de Docker.

## Apache Tomcat externo

O ByteStore agora é empacotado como WAR para implantação em um Apache Tomcat externo. O projeto permanece executável como aplicação Spring Boot, mas o Tomcat é fornecido pelo ambiente de execução (`provided`) quando implantado como WAR. A classe principal estende `SpringBootServletInitializer` para permitir que o container externo inicialize o contexto Spring.

### Compatibilidade

- Java 21.
- Apache Tomcat 11.0.x (Jakarta Servlet 6.1), compatível com Spring Boot 4.2.1.
- Não use Tomcat 9: ele implementa APIs `javax.*`, enquanto Spring Boot 4 utiliza APIs `jakarta.*`.

### Gerar o WAR

```bash
mvn clean verify
```

O artefato é gerado em `target/bytestore-1.0.0.war`. O mesmo artefato também mantém as dependências necessárias para execução com `java -jar`, incluindo o Tomcat embutido na área `WEB-INF/lib-provided`.

### Implantar no Windows

1. Instale um JDK 21 e baixe uma distribuição binária do Apache Tomcat 11.0.x no site oficial: https://tomcat.apache.org/download-11.cgi.
2. Defina `JAVA_HOME` apontando para o JDK 21.
3. Copie `target/bytestore-1.0.0.war` para a pasta `webapps` da instalação do Tomcat, renomeando-o para `bytestore.war`.
4. Execute `bin\startup.bat` dentro da pasta do Tomcat.
5. Aguarde a implantação nos logs de `logs` e acesse `http://localhost:8080/bytestore/actuator/health`.
6. A API ficará disponível sob o contexto `/bytestore`, por exemplo `http://localhost:8080/bytestore/api/products`.
7. Para encerrar o servidor, execute `bin\shutdown.bat`.

O Tomcat externo gerencia o ciclo de vida do servlet e do contexto web. Não execute `SpringApplication.run` em uma segunda instância durante a implantação externa: o método `configure` registra a classe principal no container. O método `main` permanece disponível para execução standalone.

### Observações

- O H2 em memória é adequado para demonstração; os dados são perdidos quando o processo do Tomcat é encerrado.
- O Tomcat externo usa a porta 8080 por padrão. Se ela estiver ocupada, ajuste `conf/server.xml` antes de iniciar o servidor.
- Não é necessário Docker.

### Teste de implantação externa

Validação histórica da geração anterior: em 29/12/2026, o WAR baseado em Spring Boot 3.5 foi implantado e executado com sucesso em um Apache Tomcat 10.1.63 externo, usando Java 21.0.13.1 e a porta temporária 18080. Essa evidência não substitui a validação da nova combinação Spring Boot 4/Tomcat 11. O teste confirmou:

- Health check `/bytestore/actuator/health` com status `UP`.
- Criação de categoria e produto (`201 Created`).
- Ajuste de estoque (`200 OK`).
- Criação de pedido (`201 Created`) e consulta posterior (`200 OK`).
- Baixa transacional de 2 unidades: estoque ajustado de 5 para 3.

O servidor temporário foi encerrado ao final do teste e a porta 18080 foi confirmada como livre. Os dados de teste estavam no H2 em memória e não são persistidos.

Validação atual após a migração: em 29/12/2026, o GitHub Actions executou o WAR do Spring Boot 4.2.1 em um Apache Tomcat 11.0.30 externo. O health check `/bytestore/actuator/health` retornou `UP`; a execução encerrou o Tomcat de teste ao final. Evidência da validação atual: [GitHub Actions — run #81](https://github.com/Vitor-C-Souza/ByteStore/actions/runs/52596763500).

## Atualização de plataforma e segurança
O workflow do GitHub Actions também valida o WAR em um Apache Tomcat 11.0.30 externo, usando a porta temporária 18080 e verificando o health check do Actuator antes de encerrar o servidor de teste.


O projeto migrou da linha Spring Boot 3.5 para Spring Boot 4.2.1 para receber versões atuais do Spring Framework e Spring Data e corrigir as vulnerabilidades identificadas pelo OWASP Dependency-Check. A migração exige Servlet 6.1; por isso, o container externo compatível é Apache Tomcat 11.0.x. Java 21 permanece como versão mínima do projeto.

O POM utiliza os starters modulares do Spring Boot 4 para Spring MVC, Jackson, Flyway e testes de MVC/JPA. As verificações de segurança permanecem ativas: o limite de falha continua em CVSS 7.0, sem supressões genéricas. No run #78 de 29/12/2026, o Dependency-Check não identificou vulnerabilidades no conjunto de dependências analisado; o JaCoCo registrou 95,24% de cobertura de linhas e 82,35% de branches; SpotBugs passou; e o Quality Gate do SonarQube Cloud foi aprovado. Esses resultados representam a fotografia da análise daquela execução, não uma garantia contra CVEs futuras.

## Progresso

- Fase 1/6 — Fundação: concluída.
- Fase 2/6 — Catálogo: concluída (CRUD de categorias e produtos, validações, UUID e testes de integração).
- Fase 3/6 — Estoque: concluída (consulta, ajustes positivos/negativos e bloqueio de saldo negativo).
- Fase 4/6 — Pedidos: concluída (criação, consulta, snapshot de itens/preços e baixa transacional do estoque).
- Fase 5/6 — Qualidade: concluída (JaCoCo, SpotBugs, OWASP Dependency-Check com gate CVSS 7.0 e SonarQube Cloud Quality Gate aprovados no run #78; nenhuma vulnerabilidade identificada no relatório dessa execução).
- Fase 6/6 — Tomcat externo: concluída (WAR validado em Tomcat 11.0.30 externo com Spring Boot 4.2.1, Java 21 e health check UP no run #78).

O projeto será evoluído em etapas pequenas. Não serão adicionadas camadas ou tecnologias que não sejam necessárias para o MVP.
