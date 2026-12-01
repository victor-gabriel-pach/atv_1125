# Integração entre Camadas de Persistência Heterogêneas com Apache Camel e Redis Pub/Sub

## 1. Introdução

Em arquiteturas corporativas distribuídas, é comum que diferentes áreas de negócio adotem tecnologias de persistência distintas conforme a natureza de seus dados. Sistemas transacionais costumam empregar bancos de dados relacionais mapeados via **ORM (Object-Relational Mapping)** para assegurar integridade referencial, enquanto subsistemas operacionais com evolução flexível de esquema frequentemente utilizam bancos orientados a documentos mapeados via **ODM (Object-Document Mapping)**.

A coexistência dessas camadas impõe desafios diretos de engenharia de software:

1. **Heterogeneidade estrutural e semântica**: chaves primárias incompatíveis (inteiros sequenciais no relacional versus hashes `ObjectId` no banco de documentos), decomposição distinta de atributos (nomes compostos, documentos formatados versus normalizados) e enumerações específicas de cada domínio.
2. **Acoplamento entre modelos**: conversões diretas ponto a ponto tornam cada sistema dependente de detalhes internos do outro, dificultando a evolução independente dos esquemas.
3. **Consistência eventual e prevenção de ciclos**: na sincronização bidirecional orientada a eventos, a atualização disparada pelo integrador em um banco de destino não pode gerar um novo evento que realimente indefinidamente o canal de mensageria.

Este repositório apresenta a implementação completa de uma solução de integração assíncrona e bidirecional entre duas camadas de persistência distintas — **SQLite/ORMLite (ORM)** e **MongoDB/Spring Data (ODM)** — mediada por **Redis Pub/Sub** e **Apache Camel**, aplicando um **Modelo Canônico de Dados** persistente com mapeamento universal de identidades.

### Estrutura do Repositório

O projeto está organizado como um repositório Maven multimódulo contendo três módulos principais:

```text
atv_1125/
├── pom.xml                        # Agregador Maven multimódulo
├── docker-compose.yml             # Infraestrutura local (Redis 7 e MongoDB 7)
├── modulo-orm/                    # Módulo 1: Camada de Persistência A (ORM - SQLite/ORMLite)
├── modulo-odm/                    # Módulo 2: Camada de Persistência B (ODM - MongoDB/Spring Boot)
└── sistema-integrador/            # Módulo 3: Sistema Integrador (Apache Camel + Modelo Canônico)
```

---

## 2. Conceitos e Padrões de Integração

A solução fundamenta-se no catálogo *Enterprise Integration Patterns (EIP)* proposto por Hohpe e Woolf (2004), combinando padrões de canal, construção de mensagens, roteamento e transformação:

- **Event Message (Mensagem de Evento)**: cada operação de escrita (`CREATE`, `UPDATE` ou `DELETE`) realizada nas camadas de persistência é encapsulada em um envelope JSON padronizado (`EventoDominio` / `MensagemEventoOdm`), contendo identificador único do evento, entidade afetada, tipo de operação, camada de origem (`ORM` ou `ODM`), instante de emissão em ISO-8601 e o estado serializado do objeto.
- **Publish-Subscribe Channel (Canal Publicador-Assinante)**: o **Redis** opera como barramento assíncrono por meio do canal `canal-eventos-persistencia`. Os módulos de persistência publicam eventos sem conhecer os consumidores ativos, promovendo desacoplamento temporal e estrutural.
- **Event-Driven Consumer (Consumidor Orientado a Eventos)**: a classe `AssinantePubSubRedis`, baseada no cliente não bloqueante Lettuce, mantém assinatura ativa no canal Redis e encaminha imediatamente cada notificação recebida ao contexto do Apache Camel via `ProducerTemplate`.
- **Message Router / Content-Based Router (Roteador Baseado em Conteúdo)**: implementado na rota `roteador-eventos-pubsub` do Apache Camel (`RotaIntegracaoCamel`), inspeciona os metadados do evento (`origemEvento` e `entidadeEvento`) para direcionar a mensagem ao fluxo `ORM -> ODM`, ao fluxo reverso `ODM -> ORM` ou descartá-la caso pertença a uma entidade interna não compartilhada (como `Produto` ou `PedidoVenda`).
- **Message Translator (Tradutor de Mensagens)**: materializado pelos processadores Camel (`ProcessadorOrmParaOdm`, `ProcessadorOdmParaOrm` e `TradutorCanonico`), converte os payloads entre os formatos locais e a representação intermediária, resolvendo diferenças de tipagem, nomenclatura e granularidade de campos.
- **Canonical Data Model (Modelo Canônico de Dados)**: a classe `ParceiroCanonico` estabelece uma representação neutra da entidade compartilhada, enriquecida pela tabela de correlação `VinculoIdentidade` (`idCanonico` em formato UUID, `idOrm` e `idOdm`). Além de eliminar dependências cruzadas diretas, o catálogo canônico retém atributos exclusivos de um domínio (como `dataCadastro` do ORM) para que não sejam perdidos durante atualizações originadas no outro domínio.
- **Idempotência e Controle de Realimentação (Loop Prevention)**: reenvios acidentais de eventos `CREATE` para registros já mapeados são convertidos de forma idempotente em atualizações (`PUT`), reaproveitando o vínculo existente. Adicionalmente, operações originadas pelo próprio integrador desativam a republicação de eventos (`sincronizado=true` na API ODM e `publicacaoAtiva=false` no repositório ORM), evitando ciclos infinitos.

### Arquitetura Geral da Solução

```mermaid
flowchart LR
    subgraph Modulo1["Módulo 1: Comercial (ORM)"]
        SQLite[("SQLite\ncomercial.sqlite")]
        RepoORM["RepositorioOrm\n(ORMLite)"]
        PubORM["PublicadorRedisOrm"]
        RepoORM <--> SQLite
        RepoORM --> PubORM
    end

    subgraph Canal["Barramento Pub/Sub"]
        Redis(("Redis\ncanal-eventos-persistencia"))
    end

    subgraph Modulo3["Módulo 3: Sistema Integrador (Apache Camel)"]
        SubRedis["AssinantePubSubRedis\n(Event-Driven Consumer)"]
        Router{"Roteador Camel\n(Content-Based Router)"}
        ProcOrmOdm["ProcessadorOrmParaOdm +\nTradutorCanonico"]
        ProcOdmOrm["ProcessadorOdmParaOrm +\nTradutorCanonico"]
        CatCanonico[("SQLite Canônico\nParceiroCanonico +\nVinculoIdentidade")]
        SubRedis --> Router
        Router -- "ORM / Cliente" --> ProcOrmOdm
        Router -- "ODM / Destinatario" --> ProcOdmOrm
        ProcOrmOdm <--> CatCanonico
        ProcOdmOrm <--> CatCanonico
    end

    subgraph Modulo2["Módulo 2: Logística (ODM)"]
        API["DestinatarioController\n(REST Spring Boot)"]
        SvcODM["DestinatarioService"]
        Mongo[("MongoDB\nlogistica_expedicao")]
        PubODM["PublicadorRedisOdm"]
        API --> SvcODM
        SvcODM <--> Mongo
        SvcODM --> PubODM
    end

    PubORM -- "PUBLISH JSON" --> Redis
    PubODM -- "PUBLISH JSON" --> Redis
    Redis -- "SUBSCRIBE" --> SubRedis
    ProcOrmOdm -- "POST / PUT / DELETE\n?sincronizado=true" --> API
    ProcOdmOrm -- "Escrita direta\n(publicacaoAtiva=false)" --> SQLite
```

---

## 3. Modelagem do Estudo de Caso

O estudo de caso modela a integração entre dois subsistemas empresariais independentes:

1. **Sistema de Gestão Comercial (`modulo-orm`)**: responsável pelo cadastro faturável de clientes, catálogo de produtos e emissão de pedidos de venda. Utiliza banco relacional **SQLite** com **ORMLite**.
2. **Sistema de Logística e Expedição (`modulo-odm`)**: responsável pelo controle de destinatários habilitados para despacho, centros de distribuição e ordens de expedição. Utiliza **MongoDB** com **Spring Data MongoDB** e expõe interface REST em `http://localhost:8085`.

A entidade de negócio compartilhada entre os dois domínios representa o **parceiro destinatário das mercadorias** (`Cliente` no Comercial e `Destinatario` na Logística):
- Quando o Comercial cadastra um cliente ativo ou suspende sua conta (`statusConta`), a Logística precisa atualizar imediatamente a permissão de expedição (`aptoDespacho`).
- Em sentido inverso, quando a equipe de Logística registra uma ocorrência operacional na entrega (`ocorrenciaLogistica`, como `REVISAO_ENDERECO` ou `BLOQUEIO_ROTA`), o Comercial deve refletir essa restrição no campo `situacaoEntrega` do cliente (`ENDERECO_PENDENTE` ou `RETIDA`).

### 3.1. Modelo da Camada de Persistência A — Comercial (ORM / SQLite)

```mermaid
classDiagram
    class Cliente {
        -Integer id
        -String nomeCompleto
        -String codigoFiscal
        -String dataCadastro
        -String categoriaComercial
        -StatusConta statusConta
        -SituacaoEntrega situacaoEntrega
    }

    class PedidoVenda {
        -Integer id
        -String dataEmissao
        -double valorTotal
    }

    class ItemPedido {
        -Integer id
        -int quantidade
    }

    class Produto {
        -Integer id
        -String sku
        -String descricao
        -double precoUnitario
    }

    class StatusConta {
        <<enumeration>>
        ATIVA
        SUSPENSA
        ENCERRADA
    }

    class SituacaoEntrega {
        <<enumeration>>
        REGULAR
        ENDERECO_PENDENTE
        RETIDA
    }

    Cliente "1" <-- "*" PedidoVenda : realiza
    PedidoVenda "1" <-- "*" ItemPedido : contem
    Produto "1" <-- "*" ItemPedido : referencia
    Cliente --> StatusConta
    Cliente --> SituacaoEntrega
```

### 3.2. Modelo da Camada de Persistência B — Logística (ODM / MongoDB)

```mermaid
classDiagram
    class Destinatario {
        -String id
        -String primeiroNome
        -String sobrenome
        -String documentoBase
        -String modalidadeAtendimento
        -boolean aptoDespacho
        -String ocorrenciaLogistica
    }

    class OrdemDespacho {
        -String id
        -String destinatarioId
        -String centroDistribuicaoId
        -String codigoRastreio
        -String dataPrevistaEntrega
    }

    class CentroDistribuicao {
        -String id
        -String codigoUnidade
        -String cidade
        -int capacidadeDiaria
    }

    Destinatario "1" <-- "*" OrdemDespacho : destina
    CentroDistribuicao "1" <-- "*" OrdemDespacho : origina
```

### 3.3. Equivalência Semântica entre `Cliente` (ORM) e `Destinatario` (ODM)

| Atributo em `Cliente` (ORM) | Atributo em `Destinatario` (ODM) | Equivalência | Regra de Transformação Aplicada pelo Integrador |
|---|---|---|---|
| `id` (`Integer`) | `id` (`String` - ObjectId) | Sim | Correlacionados via `VinculoIdentidade` através de `idCanonico` (UUID). |
| `nomeCompleto` (`String`) | `primeiroNome` + `sobrenome` | Sim | Decomposto no sentido ORM -> ODM e concatenado no sentido ODM -> ORM. |
| `codigoFiscal` (`String`) | `documentoBase` (`String`) | Sim | Pontuação removida no ODM (`DOC-884.120-9` -> `DOC8841209`); formatação original preservada no modelo canônico. |
| `dataCadastro` (`String`) | *(ausente)* | Parcial | Exclusivo do ORM; retido em `ParceiroCanonico` para evitar perda em atualizações reversas. |
| `categoriaComercial` (`String`) | `modalidadeAtendimento` (`String`) | Sim | `CORPORATIVO`/`ATACADO` mapeiam para `DEDICADA_PRIORITARIA`; `VAREJO` mapeia para `ENTREGA_PADRAO`. |
| `statusConta` (`StatusConta`) | `aptoDespacho` (`boolean`) | Semântica | `ATIVA` resulta em `aptoDespacho = true`; `SUSPENSA` ou `ENCERRADA` resultam em `false`. |
| `situacaoEntrega` (`SituacaoEntrega`) | `ocorrenciaLogistica` (`String`) | Semântica | `REGULAR` <-> `SEM_OCORRENCIA`; `ENDERECO_PENDENTE` <-> `REVISAO_ENDERECO`; `RETIDA` <-> `BLOQUEIO_ROTA`. |

### 3.4. Modelo Canônico de Dados e Entidade de Mapeamento

```mermaid
classDiagram
    class ParceiroCanonico {
        -String idCanonico
        -String primeiroNome
        -String sobrenome
        -String nomeCompleto
        -String documentoNormalizado
        -String documentoOriginal
        -String dataCadastro
        -String segmentoComercial
        -String statusComercial
        -boolean habilitadoExpedicao
        -String statusLogistico
    }

    class VinculoIdentidade {
        -String idCanonico
        -String idOrm
        -String idOdm
        -String documentoNormalizado
        -String ultimaSincronizacao
    }

    ParceiroCanonico "1" -- "1" VinculoIdentidade : identifica
```

---

## 4. Compilação e Infraestrutura

### 4.1. Pré-requisitos

- **Java JDK 17** ou superior (compatível com JDK 17, 21 e 24; bytecode compilado para release 17).
- **Apache Maven 3.8+** configurado no `PATH`.
- **Docker** e **Docker Compose** (utilizados para subir instâncias locais do Redis e do MongoDB na execução integrada).

### 4.2. Inicialização dos Serviços de Persistência e Mensageria

Na raiz do repositório, inicie os contêineres do Redis (`porta 6379`) e do MongoDB (`porta 27017`):

```bash
docker compose up -d
```

### 4.3. Compilação Completa do Repositório

Por utilizar um `pom.xml` agregador na raiz, todos os módulos são compilados e instalados na ordem correta de dependências com um único comando:

```bash
mvn clean install
```

Esse comando gera:
- `modulo-orm/target/modulo-orm-1.0-SNAPSHOT.jar`: biblioteca da camada ORM/SQLite.
- `modulo-odm/target/modulo-odm-1.0-SNAPSHOT.jar` (JAR padrão para dependência) e `modulo-odm-1.0-SNAPSHOT-exec.jar` (aplicação Spring Boot executável).
- `sistema-integrador/target/sistema-integrador-1.0-SNAPSHOT.jar`: motor de rotas Apache Camel, consumidores Redis e simulador ponta a ponta.

---

## 5. Testes Automatizados

A suíte automatizada foi projetada para validar todos os módulos de maneira determinística e independente de processos externos, podendo ser executada diretamente com:

```bash
mvn clean test
```

### Cobertura dos Testes por Módulo

1. **`modulo-orm` (`RepositorioOrmTest`)**:
   - Valida criação automática de tabelas SQLite via ORMLite e operações completas de `CREATE`, `READ`, `UPDATE` e `DELETE` para `Cliente`.
   - Verifica a integridade dos relacionamentos estrangeiros entre `Cliente`, `PedidoVenda`, `Produto` e `ItemPedido`.
   - Confirma a geração de eventos `EventoDominio` quando `publicacaoAtiva = true` e o silenciamento de publicações quando `publicacaoAtiva = false`.
2. **`modulo-odm` (`DestinatarioServiceTest`)**:
   - Valida a persistência e atualização de documentos `Destinatario`.
   - Comprova a prevenção de loops: chamadas recebidas com `sincronizado=true` persistem no MongoDB sem emitir novo evento no Redis, enquanto chamadas diretas (`sincronizado=false`) publicam o evento `ODM` correspondente.
   - Verifica a idempotência por `documentoBase`.
3. **`sistema-integrador` (`TradutorCanonicoTest` e `RotaIntegracaoCamelTest`)**:
   - `TradutorCanonicoTest`: afere a separação e reconstrução de nomes compostos, normalização documental, tradução de domínios e preservação de `dataCadastro` e `codigoFiscal` via `ParceiroCanonico`.
   - `RotaIntegracaoCamelTest`: instancia o `DefaultCamelContext` real com `RotaIntegracaoCamel`, bancos SQLite dedicados e um servidor HTTP local simulando a API REST do ODM, validando o ciclo completo `CREATE` -> `UPDATE` -> `UPDATE reverso (ODM -> ORM)` -> filtragem de `Produto` -> reenvio idempotente de `CREATE` -> `DELETE`.

### Saída da Execução dos Testes (`mvn clean test`)

```text
[INFO] Reactor Summary for Integracao de Camadas de Persistencia - Comercial e Logistica 1.0-SNAPSHOT:
[INFO]
[INFO] Integracao de Camadas de Persistencia - Comercial e Logistica SUCCESS
[INFO] Modulo 1 - Camada de Persistencia A (ORM - Comercial) SUCCESS
[INFO] Modulo 2 - Camada de Persistencia B (ODM - Logistica) SUCCESS
[INFO] Modulo 3 - Sistema Integrador (Apache Camel) ....... SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

---

## 6. Exemplos de Execução Bem-Sucedida

Com os contêineres do Redis e do MongoDB em execução (`docker compose up -d`) e o projeto instalado (`mvn clean install`), a integração completa em tempo real pode ser verificada em três terminais a partir da raiz do projeto.

### Passo 1 — Iniciar o Módulo 2 (API ODM / Spring Boot + MongoDB) no Terminal 1

```bash
java -jar modulo-odm/target/modulo-odm-1.0-SNAPSHOT-exec.jar
```

O serviço iniciará na porta `8085`, conectado ao banco `logistica_expedicao` no MongoDB e ao canal Redis.

### Passo 2 — Iniciar o Módulo 3 (Sistema Integrador / Apache Camel) no Terminal 2

```bash
mvn -pl sistema-integrador exec:java "-Dexec.mainClass=br.ufg.inf.spd.integrador.AplicacaoIntegrador"
```

Saída de inicialização observada:

```text
INFO org.apache.camel.impl.engine.AbstractCamelContext -- Apache Camel 4.8.3 (camel-1) is starting
INFO org.apache.camel.impl.engine.AbstractCamelContext -- Routes startup (total:3)
INFO org.apache.camel.impl.engine.AbstractCamelContext --     Started roteador-eventos-pubsub (direct://eventos-pubsub)
INFO org.apache.camel.impl.engine.AbstractCamelContext --     Started fluxo-orm-para-odm (direct://sincronizar-orm-odm)
INFO org.apache.camel.impl.engine.AbstractCamelContext --     Started fluxo-odm-para-orm (direct://sincronizar-odm-orm)
INFO br.ufg.inf.spd.integrador.mensageria.AssinantePubSubRedis -- [Redis Pub/Sub] Escutando eventos no canal 'canal-eventos-persistencia' em redis://localhost:6379
Sistema Integrador ativo. Escutando canal Redis 'canal-eventos-persistencia' -> ODM em http://localhost:8085
```

### Passo 3 — Executar o Simulador Ponta a Ponta no Terminal 3

A classe `SimuladorIntegracaoCompleta` executa cinco etapas sequenciais reais contra o SQLite, o Redis, o Apache Camel e a API MongoDB:

```bash
mvn -q -pl sistema-integrador exec:java "-Dexec.mainClass=br.ufg.inf.spd.integrador.SimuladorIntegracaoCompleta"
```

#### Saída Produzida pelo Simulador (Terminal 3)

```text
=== ETAPA 1: Inclusao de Cliente no Modulo ORM (SQLite) ===
INFO br.ufg.inf.spd.orm.eventos.PublicadorRedisOrm -- [ORM -> Redis] Evento publicado no canal 'canal-eventos-persistencia' (1 assinantes): CREATE Cliente
Cliente persistido no ORM: Cliente{id=1, nomeCompleto='Beatriz Vasconcelos Mendes', codigoFiscal='DOC-884.120-9', categoriaComercial='CORPORATIVO', statusConta=ATIVA, situacaoEntrega=REGULAR}
Modelo Canonico registrado: ParceiroCanonico{idCanonico='7dbbee9c-34c3-4517-8960-b47dc4305646', nomeCompleto='Beatriz Vasconcelos Mendes', documentoNormalizado='DOC8841209', statusComercial='ATIVA', habilitadoExpedicao=true, statusLogistico='REGULAR'}
Mapeamento de IDs registrado: VinculoIdentidade{idCanonico='7dbbee9c-34c3-4517-8960-b47dc4305646', idOrm='1', idOdm='6b0e1b20f300e64ea2bd841e', ultimaSincronizacao='2026-12-01T00:56:00.792370500Z'}
Consulta REST no Modulo ODM (MongoDB) apos CREATE [HTTP 200]: {"id":"6b0e1b20f300e64ea2bd841e","primeiroNome":"Beatriz","sobrenome":"Vasconcelos Mendes","documentoBase":"DOC8841209","modalidadeAtendimento":"DEDICADA_PRIORITARIA","aptoDespacho":true,"ocorrenciaLogistica":"SEM_OCORRENCIA"}

=== ETAPA 2: Atualizacao de Status no Modulo ORM (SUSPENSA) ===
INFO br.ufg.inf.spd.orm.eventos.PublicadorRedisOrm -- [ORM -> Redis] Evento publicado no canal 'canal-eventos-persistencia' (1 assinantes): UPDATE Cliente
Consulta REST no Modulo ODM apos UPDATE [HTTP 200]: {"id":"6b0e1b20f300e64ea2bd841e","primeiroNome":"Beatriz","sobrenome":"Vasconcelos Mendes","documentoBase":"DOC8841209","modalidadeAtendimento":"DEDICADA_PRIORITARIA","aptoDespacho":false,"ocorrenciaLogistica":"SEM_OCORRENCIA"}

=== ETAPA 3: Sincronizacao Reversa do Modulo ODM para o Modulo ORM ===
Resposta do PUT direto na Logistica (ODM) [HTTP 200]: {"id":"6b0e1b20f300e64ea2bd841e","primeiroNome":"Beatriz","sobrenome":"Vasconcelos Mendes","documentoBase":"DOC8841209","modalidadeAtendimento":"DEDICADA_PRIORITARIA","aptoDespacho":false,"ocorrenciaLogistica":"REVISAO_ENDERECO"}
Cliente recarregado no SQLite (ORM) apos evento ODM: Cliente{id=1, nomeCompleto='Beatriz Vasconcelos Mendes', codigoFiscal='DOC-884.120-9', categoriaComercial='CORPORATIVO', statusConta=SUSPENSA, situacaoEntrega=ENDERECO_PENDENTE}
Data de cadastro preservada pelo Modelo Canonico: 2026-11-30

=== ETAPA 4: Filtragem de Entidade Nao Compartilhada (Produto) ===
INFO br.ufg.inf.spd.orm.eventos.PublicadorRedisOrm -- [ORM -> Redis] Evento publicado no canal 'canal-eventos-persistencia' (1 assinantes): CREATE Produto
Produto salvo no ORM (deve ser filtrado pelo roteador Camel): SKU=SKU-4090

=== ETAPA 5: Exclusao de Cliente no Modulo ORM e Propagacao ao ODM ===
INFO br.ufg.inf.spd.orm.eventos.PublicadorRedisOrm -- [ORM -> Redis] Evento publicado no canal 'canal-eventos-persistencia' (1 assinantes): DELETE Cliente
Consulta REST no Modulo ODM apos DELETE [HTTP 404]
Vinculos restantes no Catalogo Canonico: 0

=== Simulador concluido com sucesso ===
```

#### Logs Correspondentes no Sistema Integrador (Terminal 2)

```text
INFO roteador-eventos-pubsub -- [Camel Router] Evento recebido do canal: {"idEvento":"f8d9bcae-1780-402d-9f6b-910db1105f7f","entidade":"Cliente","operacao":"CREATE","origem":"ORM",...}
INFO fluxo-orm-para-odm -- [Camel ORM->ODM] Enviando POST para http://localhost:8085/api/destinatarios?sincronizado=true&throwExceptionOnFailure=false&bridgeEndpoint=true | Payload={"primeiroNome":"Beatriz","sobrenome":"Vasconcelos Mendes","documentoBase":"DOC8841209","modalidadeAtendimento":"DEDICADA_PRIORITARIA","aptoDespacho":true,"ocorrenciaLogistica":"SEM_OCORRENCIA"}
INFO fluxo-orm-para-odm -- [Camel ORM->ODM] Resposta HTTP=200 | Body={"id":"6b0e1b20f300e64ea2bd841e",...}
INFO ProcessadorRegistroCanonico -- [Integrador] Modelo canonico sincronizado (ORM -> ODM): VinculoIdentidade{idCanonico='7dbbee9c-34c3-4517-8960-b47dc4305646', idOrm='1', idOdm='6b0e1b20f300e64ea2bd841e', ultimaSincronizacao='2026-12-01T00:56:00.792370500Z'}

INFO fluxo-orm-para-odm -- [Camel ORM->ODM] Enviando PUT para http://localhost:8085/api/destinatarios/6b0e1b20f300e64ea2bd841e?sincronizado=true&throwExceptionOnFailure=false&bridgeEndpoint=true | Payload={"id":"6b0e1b20f300e64ea2bd841e",...,"aptoDespacho":false,"ocorrenciaLogistica":"SEM_OCORRENCIA"}
INFO fluxo-orm-para-odm -- [Camel ORM->ODM] Resposta HTTP=200

INFO roteador-eventos-pubsub -- [Camel Router] Evento recebido do canal: {"idEvento":"08b3b0b7-edf5-4214-929a-a96f2a34901f","entidade":"Destinatario","operacao":"UPDATE","origem":"ODM",...,"ocorrenciaLogistica":"REVISAO_ENDERECO"}
INFO fluxo-odm-para-orm -- [Camel ODM->ORM] Aplicando sincronizacao reversa de Destinatario para Cliente
INFO ProcessadorOdmParaOrm -- [Integrador] Modelo canonico sincronizado (ODM -> ORM): VinculoIdentidade{idCanonico='7dbbee9c-34c3-4517-8960-b47dc4305646', idOrm='1', idOdm='6b0e1b20f300e64ea2bd841e', ultimaSincronizacao='2026-12-01T00:56:03.177186300Z'}

INFO roteador-eventos-pubsub -- [Camel Router] Evento descartado (entidade fora do escopo compartilhado): origem=ORM, entidade=Produto

INFO fluxo-orm-para-odm -- [Camel ORM->ODM] Enviando DELETE para http://localhost:8085/api/destinatarios/6b0e1b20f300e64ea2bd841e?sincronizado=true&throwExceptionOnFailure=false&bridgeEndpoint=true
INFO fluxo-orm-para-odm -- [Camel ORM->ODM] Resposta HTTP=204
INFO ProcessadorRegistroCanonico -- [Integrador] Registro canonico removido apos DELETE: idCanonico=7dbbee9c-34c3-4517-8960-b47dc4305646
```

Para encerrar os contêineres ao final dos testes:

```bash
docker compose down
```

---

## 7. Referências

1. HOHPE, Gregor; WOOLF, Bobby. *Enterprise Integration Patterns: Designing, Building, and Deploying Messaging Solutions*. Boston: Addison-Wesley Professional, 2004.
2. APACHE SOFTWARE FOUNDATION. *Apache Camel Documentation*. Disponível em: https://camel.apache.org/manual/.
3. GRAY, Watson. *ORMLite Documentation*. Disponível em: https://ormlite.com/javadoc/ormlite-core/doc-files/ormlite.html.
4. BROADCOM. *Spring Data MongoDB Reference Documentation*. Disponível em: https://docs.spring.io/spring-data/mongodb/reference/.
5. REDIS LTD. *Redis Pub/Sub Documentation*. Disponível em: https://redis.io/docs/latest/develop/interact/pubsub/.
