# Integração de sistemas de persistência: ORM (SQLite) ⇄ ODM (MongoDB) com Redis Pub/Sub e Apache Camel

Atividade 1125 — *Software para Persistência de Dados* (INF/UFG, 2026-2).

Este repositório implementa a sincronização de uma entidade compartilhada (**Estudante**) entre dois
sistemas com camadas de persistência distintas, usando um canal Pub/Sub no Redis, um integrador com
Apache Camel (rotas e processadores) e um modelo de dados canônico.

| Requisito da atividade | Onde está |
|---|---|
| Módulo 1: camada de persistência A (ORM) | [`sga/`](sga) — SGA, ORMLite + SQLite |
| Módulo 2: camada de persistência B (ODM) | [`sb/`](sb) — SB, Spring Data MongoDB + API REST |
| Módulo 3: sistema integrador (Apache Camel) | [`integrador/`](integrador) |
| Canal pub/sub | Redis, canal `crud-channel` ([`publicador/`](publicador)) |
| Rotas, processadores, modelo canônico | [`CrudTransformRoute`](integrador/src/main/java/br/ufg/inf/integrador/routes/CrudTransformRoute.java), [`processor/`](integrador/src/main/java/br/ufg/inf/integrador/processor), [`model/`](integrador/src/main/java/br/ufg/inf/integrador/model) |
| Documentação geral | este arquivo |
| Testes e execução bem-sucedida | seções 7 e 8; logs em [`evidencias/`](evidencias) |

---

## 1. Introdução

Sistemas reais costumam ter entidades em comum (aqui, o estudante) mantidas em bancos e tecnologias
diferentes. Sincronizá-las por acesso direto entre os bancos acopla os sistemas, que passam a depender dos
esquemas uns dos outros.

A solução adotada é **arquitetura orientada a eventos**: cada sistema publica um evento a cada escrita; um
integrador assina esses eventos, traduz os dados para um modelo neutro (canônico) e aplica a operação no
sistema de destino. Os sistemas não se conhecem; só conhecem o canal e, no caso do integrador, a API REST do destino.

Estudo de caso:

* **SGA** (Sistema de Gestão Acadêmica): guarda `Estudante` em um banco **relacional** (SQLite) via **ORM**.
* **SB** (Sistema de Biblioteca): guarda `Usuario` em um banco **de documentos** (MongoDB) via **ODM**.
* Cada operação CREATE, UPDATE ou DELETE de um `Estudante` no SGA deve se refletir em um `Usuario` no SB.

## 2. Conceitos

| Conceito | Papel neste projeto |
|---|---|
| **ORM** (Object-Relational Mapping) | Mapeia classe → tabela, atributo → coluna. SGA usa o ORMLite (`@DatabaseTable`, `@DatabaseField`). |
| **ODM** (Object-Document Mapping) | Mapeia classe → coleção, atributo → campo do documento. SB usa o Spring Data MongoDB (`@Document`, `@Id`). |
| **Canal Publicador-Assinante** | O Redis entrega cada mensagem publicada em `crud-channel` a todos os assinantes. |
| **Mensagem de Evento** | `CrudOperation`: entidade, operação, origem, dados em JSON e *timestamp*. |
| **Consumidor Orientado a Evento** | `RedisListener` reage a cada mensagem e a entrega à rota Camel. |
| **Rota (Apache Camel)** | Sequência declarativa de passos (`from(...).process(...).choice()...toD(...)`) sobre um `Exchange`. |
| **Processador** | Passo da rota que lê/altera a mensagem (`Processor`). |
| **Tradutor de Mensagens** | Converte entre formatos: SGA → canônico e canônico → SB. |
| **Modelo de Dados Canônico** | `EstudanteCanonico`: formato intermediário; cada sistema só precisa ser traduzido de/para ele. |
| **Roteador Baseado em Conteúdo** | `choice()` por tipo de operação decide o método HTTP (POST, PUT, DELETE). |
| **Receptor Idempotente** | Um CREATE repetido do mesmo estudante não gera um segundo `Usuario`. |

Referência principal: Hohpe e Woolf, *Enterprise Integration Patterns* (2004).

## 3. Arquitetura

```mermaid
flowchart LR
  subgraph SGA["Módulo 1: SGA (ORM)"]
    A[Repositorio<Estudante>] --> DB1[(SQLite<br/>estudante)]
  end
  A -- "PUBLISH crud-channel<br/>(CrudOperation JSON)" --> R{{Redis<br/>Pub/Sub}}
  R -- SUBSCRIBE --> L[RedisListener]
  subgraph INT["Módulo 3: Integrador (Apache Camel)"]
    L -- "direct:crud" --> P1[ParseOperacao]
    P1 --> P2[Tradutor SGA → canônico<br/>+ idempotência]
    P2 --> P3[Tradutor canônico → SB]
    P3 --> RT{Roteador<br/>CREATE / UPDATE / DELETE}
    RT -- "POST / PUT / DELETE" --> HTTP[toD HTTP]
    HTTP --> P4[Persistência<br/>canônico + mapeamento]
    P4 --> DB3[(SQLite<br/>integrador.db)]
  end
  HTTP -- "REST /usuarios" --> API
  subgraph SB["Módulo 2: SB (ODM)"]
    API[UsuarioController] --> DB2[(MongoDB<br/>coleção usuario)]
  end
```

Fluxo de um CREATE: (1) o SGA grava o estudante no SQLite; (2) publica o evento no Redis; (3) o integrador recebe,
traduz para o modelo canônico (gerando um UUID) e depois para um `Usuario`; (4) chama `POST /usuarios` no SB;
(5) com a resposta, guarda o canônico e o mapeamento `idSGA ↔ idSB ↔ idCanônico`.

### Estrutura do repositório

```
spd-integracao/
├── pom.xml                 projeto Maven pai (4 módulos)
├── publicador/             CrudOperation + RedisPublisher (usado pelo SGA)
├── sga/                    Módulo 1: ORM/SQLite   (Estudante, Repositorio, DemoCrud, testes)
├── sb/                     Módulo 2: ODM/MongoDB  (Usuario, UsuarioRepository, API REST, teste)
├── integrador/             Módulo 3: Camel        (rota, processadores, modelo canônico, testes)
└── evidencias/             logs reais de build, testes e execução
```

## 4. Modelagem

### 4.1 SGA (ORM): `Estudante`

| Atributo | Tipo | Observação |
|---|---|---|
| `id` | int | gerado pelo banco (autoincremento) |
| `nomeCompleto` | String | |
| `dataDeNascimento` | String | |
| `matricula` | int | |
| `statusEmprestimoLivros` | String | `QUITADO` ou `EM_ABERTO` |

### 4.2 SB (ODM): `Usuario`

| Atributo | Tipo | Observação |
|---|---|---|
| `id` | String | `ObjectId` do MongoDB |
| `prenome` | String | |
| `sobrenome` | String | |
| `situacaoMatricula` | String | ex.: `ATIVO`, `INATIVO` |

### 4.3 Comparação e modelo canônico

| `Estudante` (SGA) | `Usuario` (SB) | Equivalência | Tratamento no canônico |
|---|---|---|---|
| `id` (int) | `id` (String) | ids locais, independentes | `idCanonico` (UUID) + tabela de mapeamento |
| `nomeCompleto` | `prenome` + `sobrenome` | sim | `separarNome`: 1ª palavra = prenome; o resto = sobrenome |
| `dataDeNascimento` | — | só no SGA | guardado no canônico, não enviado ao SB |
| `matricula` | — | só no SGA | guardada no canônico, não enviada ao SB |
| `statusEmprestimoLivros` | — | só no SGA | `statusBiblioteca` |
| — | `situacaoMatricula` | só no SB | `statusAcademico` (padrão `ATIVO`) |

`EstudanteCanonico`: `idCanonico`, `prenome`, `sobrenome`, `nomeCompleto`, `dataDeNascimento`, `matricula`,
`statusAcademico`, `statusBiblioteca`.

`MapeamentoID`: `idCanonico`, `idSGA`, `idSB`, `ultimaAtualizacao`. Permite localizar o `Usuario` correto em
UPDATE/DELETE e detectar CREATE repetido (idempotência). Os dois ficam no SQLite `integrador.db`.

### 4.4 Operações

| Evento do SGA | Chamada ao SB | Efeito no integrador |
|---|---|---|
| `CREATE` | `POST /usuarios` | grava canônico e mapeamento com o `id` devolvido pelo SB |
| `UPDATE` | `PUT /usuarios/{idSB}` | atualiza canônico e mapeamento |
| `DELETE` | `DELETE /usuarios/{idSB}` | remove canônico e mapeamento |

Eventos ignorados: entidade diferente de `Estudante`; origem diferente de `ORM`; CREATE já integrado
(idempotência); UPDATE/DELETE de estudante nunca integrado. Se o SB estiver fora do ar, a rota tenta 3 vezes
(intervalo de 2 s) antes de desistir (`onException` em `CrudTransformRoute`).

### 4.5 Padrões aplicados no código

| Padrão | Implementação |
|---|---|
| Mensagem de Evento / Canal Pub/Sub | `CrudOperation`, `RedisPublisher`, `RedisListener` |
| Consumidor Orientado a Evento | `RedisListener` → `producer.sendBody("direct:crud", ...)` |
| Tradutor de Mensagens (2x) | `ParaCanonicoProcessor` / `CanonicoParaUsuarioProcessor` (usam `EstudanteTranslator`) |
| Modelo de Dados Canônico | `EstudanteCanonico` |
| Roteador Baseado em Conteúdo | `.choice().when(operação == CREATE)...` na rota |
| Receptor Idempotente | `ParaCanonicoProcessor` consulta `MapeamentoID` |

## 5. Pré-requisitos

* JDK 17 e Maven 3.9+
* Docker (para Redis e MongoDB)

```bash
docker run -d --name mongodb -p 27017:27017 -v mongodb_data:/data/db mongodb/mongodb-community-server:latest
docker run -d --name redis   -p 6379:6379 redis:latest
```

Se os contêineres já existirem: `docker start mongodb redis`.

## 6. Compilação

Na raiz do repositório (compila os 4 módulos e roda os testes; o teste do SB precisa do MongoDB no ar):

```bash
mvn clean install
```

Para compilar sem testes: `mvn clean install -DskipTests`.

## 7. Testes

### 7.1 Automatizados (12 testes)

| Módulo | Classe de teste | Testes | O que verifica |
|---|---|---|---|
| sga | `RepositorioTest` | 4 | CRUD via ORM no SQLite (sem Redis) |
| sb | `UsuarioRepositoryTest` | 1 | salvar, ler e remover via ODM (requer MongoDB) |
| integrador | `EstudanteTranslatorTest` | 4 | separar nome, traduzir SGA → canônico → SB |
| integrador | `CanonicoStoreTest` | 3 | persistência do canônico e do mapeamento de ids |

Resultado ([`evidencias/testes-resumo.txt`](evidencias/testes-resumo.txt)):

```
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- br.ufg.inf.sga.RepositorioTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- br.ufg.inf.sb.UsuarioRepositoryTest
Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- br.ufg.inf.integrador.CanonicoStoreTest
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- br.ufg.inf.integrador.EstudanteTranslatorTest
BUILD SUCCESS
```

### 7.2 Ponta a ponta (manual)

Com Redis e MongoDB no ar, abra **três terminais** na raiz do repositório e execute, nesta ordem:

```bash
# Terminal 1: SB (API REST na porta 8080)
java -jar sb/target/sb-1.0-SNAPSHOT.jar

# Terminal 2: integrador (escuta o canal crud-channel do Redis)
cd integrador
mvn exec:java -Dexec.mainClass=br.ufg.inf.integrador.Main

# Terminal 3: demonstração (CREATE, UPDATE e DELETE no SGA)
cd sga
mvn exec:java -Dexec.mainClass=br.ufg.inf.sga.DemoCrud
```

Variáveis de ambiente opcionais: `REDIS_URL` (padrão `redis://localhost:6379`), `SB_URL`
(padrão `http://localhost:8080`) e `INTEGRADOR_DB` (padrão `integrador.db`).

## 8. Exemplo de execução bem-sucedida

Logs completos em [`evidencias/`](evidencias): `sga-demo.log`, `integrador.log`, `integrador.err.log` e `sb.log`.

**Terminal 3 — `DemoCrud` (SGA)**: após cada operação no SGA, a consulta ao SB mostra o estado sincronizado.

```
=== 1) CREATE no SGA ===
📢 Evento publicado: CREATE Estudante
SGA gravou: Estudante{id=1, nomeCompleto='João da Silva', matricula=123456, statusEmprestimoLivros=QUITADO}
   [SB após CREATE] GET /usuarios -> 200 [{"id":"6b0f69ae8aefb0449e9123d0","prenome":"João","sobrenome":"da Silva","situacaoMatricula":"ATIVO"}]
=== 2) UPDATE no SGA ===
📢 Evento publicado: UPDATE Estudante
SGA atualizou: Estudante{id=1, nomeCompleto='João Pedro da Silva', matricula=123456, statusEmprestimoLivros=QUITADO}
   [SB após UPDATE] GET /usuarios -> 200 [{"id":"6b0f69ae8aefb0449e9123d0","prenome":"João","sobrenome":"Pedro da Silva","situacaoMatricula":"ATIVO"}]
=== 3) DELETE no SGA ===
📢 Evento publicado: DELETE Estudante
SGA removeu o estudante id=1
   [SB após DELETE] GET /usuarios -> 200 []
```

Observe a tradução do modelo: `nomeCompleto = "João da Silva"` no SGA vira `prenome = "João"` e
`sobrenome = "da Silva"` no SB; o `id` inteiro `1` do SGA corresponde ao `ObjectId` `6b0f69ae...` do SB.

**Terminal 2 — integrador**: a rota Camel registra cada etapa.

```
🟢 Escutando canal Redis: crud-channel
INFO crud-transformer - 📥 Evento recebido: {"entity":"Estudante","operation":"CREATE","source":"ORM","data":"{\"id\":1,\"nomeCompleto\":\"João da Silva\",...}"}
INFO crud-transformer - 📤 SB respondeu HTTP 201: {"id":"6b0f69ae8aefb0449e9123d0","prenome":"João","sobrenome":"da Silva","situacaoMatricula":"ATIVO"}
✅ Integrado: idSGA=1 -> idSB=6b0f69ae8aefb0449e9123d0 (idCanonico=...)
INFO crud-transformer - 📤 SB respondeu HTTP 200: {"id":"6b0f69ae...","prenome":"João","sobrenome":"Pedro da Silva",...}
✅ Atualizado: idSGA=1 -> idSB=6b0f69ae8aefb0449e9123d0
INFO crud-transformer - 📤 SB respondeu HTTP 204:
✅ Removido: idSGA=1 (canônico e mapeamento apagados)
```

**Idempotência e eventos ignorados.** Publicando eventos manualmente no Redis (mesmo CREATE duas vezes,
outra entidade e UPDATE de estudante nunca integrado), o SB termina com **um único** usuário, e o integrador registra:

```
✅ Integrado: idSGA=50 -> idSB=6b0f69ca8aefb0449e9123d1 (idCanonico=f16995bf-...)
⏭️  CREATE repetido para idSGA=50 (já integrado): ignorado
⏭️  Evento fora do escopo do integrador: ignorado          (entidade Disciplina)
⏭️  UPDATE de idSGA=999 sem mapeamento (nunca integrado): ignorado
```

Para repetir esse teste (em um shell POSIX; no PowerShell, envie o JSON por pipe com `redis-cli -x`):

```bash
docker exec redis redis-cli PUBLISH crud-channel '{"entity":"Estudante","operation":"CREATE","source":"ORM","data":"{\"id\":50,\"nomeCompleto\":\"Ana Souza\",\"matricula\":777}","timestamp":"2026-12-01T22:00:00"}'
```

## 9. Limitações e trabalhos futuros

* A sincronização é **unidirecional** (SGA → SB). O SB ainda não publica eventos nem há rota SB → SGA.
* O Pub/Sub do Redis **não guarda mensagens**: se o integrador estiver fora do ar durante a publicação, o evento
  se perde. Alternativas: Redis Streams, Kafka ou RabbitMQ.
* Retentativas são simples (3 tentativas) e não há fila persistente de reprocessamento.
* Estudante é a única entidade integrada; novas entidades exigem novos tradutores e rotas.
* Conflitos (alteração simultânea nos dois sistemas) e consistência forte não são tratados.

## 10. Referências

* HOHPE, G.; WOOLF, B. *Enterprise Integration Patterns*. Addison-Wesley, 2004.
  <https://www.enterpriseintegrationpatterns.com/>
* Tutoriais da disciplina: [Integrador Redis I](https://github.com/marceloakira/tutorials/tree/main/integrador-redis),
  [Integrador Redis II](https://github.com/marceloakira/tutorials/tree/main/integrador-redis2) e
  [Java ODM](https://github.com/marceloakira/tutorials/tree/main/java-odm).
* Apache Camel: <https://camel.apache.org/>
