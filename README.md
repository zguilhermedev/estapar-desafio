# Estapar Garage Backend

Backend em Kotlin e Micronaut para controlar setores, vagas, entrada e saida de veiculos e faturamento de um estacionamento.

A aplicacao busca a configuracao da garagem no simulador, recebe eventos pelo webhook e persiste o estado no MySQL. O ambiente completo pode ser iniciado com Docker Compose.

## Tecnologias

- Java 21
- Kotlin 2.1.21
- Micronaut
- Micronaut Data JDBC
- MySQL 8.4
- Flyway
- Gradle Kotlin DSL
- Docker e Docker Compose
- JUnit 5 e Micronaut Test Resources

## Execucao rapida

### Requisito

- Docker com suporte a Docker Compose

### Iniciar todo o ambiente

```shell
docker compose up --build
```

O comando constroi o backend e inicia:

| Servico | Endereco |
| --- | --- |
| Backend | `http://localhost:3003` |
| Simulador | `http://localhost:3000` |
| MySQL | `localhost:3306` |

A primeira build pode levar alguns minutos para baixar as imagens JDK/JRE e as dependencias Gradle. As builds seguintes reutilizam o cache.

Para executar em segundo plano:

```shell
docker compose up -d --build
```

Para acompanhar os eventos:

```shell
docker compose logs -f app simulator
```

Para verificar o estado dos servicos:

```shell
docker compose ps
```

Para encerrar preservando os dados do MySQL:

```shell
docker compose down
```

Para descartar tambem o volume do banco:

```shell
docker compose down -v
```

O comando com `-v` remove todo o historico persistido no volume dedicado do projeto.

## Fluxo dos eventos

```text
ENTRY -> PARKED -> EXIT
  |         |        |
  |         |        +-- calcula valor, libera vaga e registra receita
  |         +----------- identifica vaga/setor e fixa preco dinamico
  +--------------------- abre a sessao do veiculo
```

As alteracoes de vaga, sessao e receita executadas por um evento acontecem na mesma transacao.

## API

### Entrada

```http
POST /webhook
Content-Type: application/json
```

```json
{
  "license_plate": "ZUL0001",
  "entry_time": "2025-01-01T12:00:00Z",
  "event_type": "ENTRY"
}
```

Resposta: HTTP 200.

### Estacionamento

```http
POST /webhook
Content-Type: application/json
```

```json
{
  "license_plate": "ZUL0001",
  "lat": -23.561684,
  "lng": -46.655981,
  "event_type": "PARKED"
}
```

Resposta: HTTP 200.

### Saida

```http
POST /webhook
Content-Type: application/json
```

```json
{
  "license_plate": "ZUL0001",
  "exit_time": "2025-01-01T13:01:00Z",
  "event_type": "EXIT"
}
```

Resposta: HTTP 200.

### Faturamento

```http
GET /revenue?date=2025-01-01&sector=A
```

```json
{
  "amount": 81.00,
  "currency": "BRL",
  "timestamp": "2025-01-01T15:30:00Z"
}
```

Quando o setor e a data nao possuem receitas, `amount` e `0.00`. Um setor inexistente retorna HTTP 404.

O enunciado apresenta filtros no corpo de um `GET`. A implementacao usa query parameters porque corpos em requisicoes `GET` nao sao processados de forma consistente por clientes e intermediarios HTTP.

## Regras de negocio

### Permanencia

- ate 30 minutos: gratuito;
- acima de 30 minutos: cobra desde a primeira hora;
- horas incompletas sao arredondadas para cima;
- o valor usa o preco dinamico fixado para a sessao.

| Permanencia | Horas cobradas |
| --- | ---: |
| 30 minutos | 0 |
| 31 minutos | 1 |
| 60 minutos | 1 |
| 61 minutos | 2 |

Sessoes gratuitas tambem geram um registro de receita com valor `0.00`, preservando o historico de encerramentos.

### Preco dinamico

A lotacao considerada e a existente imediatamente antes da nova ocupacao.

| Lotacao atual | Multiplicador |
| --- | ---: |
| menor que 25% | `0.90` |
| de 25% ate 50% | `1.00` |
| acima de 50% ate 75% | `1.10` |
| acima de 75% e menor que 100% | `1.25` |
| 100% | ocupacao bloqueada |

O preco e arredondado para duas casas com `HALF_UP` e salvo em `parking_sessions.price_per_hour`. Mudancas posteriores na lotacao nao alteram o preco da sessao.

## Assuncoes do desafio

### Setor desconhecido no ENTRY

O evento `ENTRY` informa apenas placa e horario. Nao ha setor, vaga ou coordenadas suficientes para ocupar uma vaga especifica.

Por isso:

- `ENTRY` abre uma sessao no estado `OPEN`;
- `PARKED` identifica a vaga pelas coordenadas, descobre o setor, ocupa a vaga e fixa o preco;
- `EXIT` exige uma sessao `PARKED`, libera a vaga e registra a receita.

A validacao de setor cheio ocorre no `PARKED`, primeiro momento em que o setor e conhecido.

### Horarios

Datas de receita sao calculadas em UTC. O backend aceita timestamps ISO-8601 com offset, como `2025-01-01T12:00:00Z`, e timestamps sem offset enviados pelo simulador. Na ausencia de offset, o horario e interpretado como UTC.

### Idempotencia

Um `ENTRY` repetido para uma placa com sessao ativa retorna HTTP 200 e nao cria outra sessao. A deduplicacao completa de todos os eventos nao faz parte desta versao.

## Erros

Erros esperados possuem um contrato unico:

```json
{
  "status": 409,
  "code": "PARKING_SPOT_OCCUPIED",
  "message": "Parking spot is already occupied",
  "path": "/webhook",
  "timestamp": "2025-01-01T12:00:00Z"
}
```

| Situacao | HTTP |
| --- | ---: |
| payload ou parametro invalido | 400 |
| sessao, vaga ou setor inexistente | 404 |
| vaga ocupada, setor cheio ou transicao invalida | 409 |
| inconsistencia interna | 500 |

Stack traces, SQL e detalhes internos nao sao enviados ao cliente.

## Arquitetura

O projeto usa uma separacao simples por responsabilidade:

```text
parking
|-- api            controllers, DTOs, serde e handlers de erro
|-- domain         entidades, enums e excecoes de negocio
|-- repository     acesso ao MySQL com Micronaut Data JDBC
|-- service        regras, transacoes e orquestracao
|-- simulator      cliente HTTP e DTOs do simulador
`-- Application.kt
```

Principais entidades:

| Entidade | Responsabilidade |
| --- | --- |
| `Sector` | preco base e capacidade do setor |
| `ParkingSpot` | coordenadas e ocupacao atual da vaga |
| `ParkingSession` | ciclo `OPEN`, `PARKED` e `CLOSED` do veiculo |
| `RevenueRecord` | receita vinculada a uma sessao, setor e data |

O Flyway cria o schema na inicializacao. A consulta de faturamento executa `SUM` no MySQL e usa o indice composto por setor e data.

## Testes

Com Java 21 e Docker ativos:

```shell
# Windows
.\gradlew.bat test

# Linux/macOS
./gradlew test
```

A suite usa um MySQL 8.4 efemero criado pelo Micronaut Test Resources. Ela nao usa nem limpa o banco local de desenvolvimento.

Cobertura atual: 14 testes, incluindo:

- limites de 25%, 50%, 75% e 100% da lotacao;
- gratuidade e arredondamento de horas;
- fluxo HTTP completo `ENTRY`, `PARKED` e `EXIT`;
- ocupacao e liberacao de vagas;
- persistencia e consulta de receitas;
- setor cheio, vaga ocupada e transicoes invalidas;
- contrato padronizado de erros;
- JSON e timestamps reais enviados pelo simulador.

## Execucao local sem Docker para o backend

O caminho recomendado e o Compose completo. Para executar o backend pela JVM:

```powershell
docker compose up -d mysql

docker run -d --name estapar-garage-simulator-local `
  -e CLIENT_WEBHOOK_URL=http://host.docker.internal:3003/webhook `
  -p 3000:3000 `
  cfontes0estapar/garage-sim:1.0.0

.\gradlew.bat run
```

A task `run` ativa o ambiente `dev`, usa Java 21 e conecta ao MySQL em `localhost:3306/garage`.

Variaveis aceitas:

| Variavel | Uso |
| --- | --- |
| `JDBC_URL` | URL JDBC no ambiente `dev` |
| `JDBC_USER` | usuario MySQL no ambiente `dev` |
| `JDBC_PASSWORD` | senha MySQL no ambiente `dev` |
| `SIMULATOR_URL` | URL base do simulador |
| `GARAGE_INITIALIZATION_ENABLED` | habilita a carga de `/garage` |

## Compatibilidade com o simulador

A imagem `cfontes0estapar/garage-sim:1.0.0` apresentou diferencas em relacao aos exemplos do enunciado:

- `/garage` retorna `base_price`, e nao `basePrice`;
- eventos usam timestamps sem offset;
- o metadata da imagem declara `EXTERNAL_API_URL`, mas o binario usa `CLIENT_WEBHOOK_URL`.

O Compose configura as duas variaveis do webhook. O backend suporta os dois formatos de timestamp e o nome real `base_price`.

O simulador tambem exibe uma receita propria para permanencias de poucos segundos. A aplicacao mantem a regra explicita do desafio: os primeiros 30 minutos sao gratuitos. A fonte de verdade da entrega e a receita persistida no MySQL e retornada por `/revenue`.

## Limites atuais e evolucao para alto volume

A implementacao atual e sincrona e adequada ao escopo do teste. Para carga elevada, os proximos pontos seriam:

1. Substituir a contagem seguida de atualizacao por reserva atomica de vaga ou contador transacional por setor.
2. Adicionar identificador e deduplicacao persistente para todos os eventos, nao apenas `ENTRY` repetido.
3. Receber eventos rapidamente e processa-los por fila, com retry, dead-letter queue e controle de ordenacao por placa.
4. Usar outbox transacional para publicar eventos sem perder consistencia com o banco.
5. Manter agregados diarios ou cache para faturamento com alto volume de historico.
6. Executar multiplas instancias stateless do backend com balanceamento de carga.
7. Adicionar metricas, tracing, alertas e testes de carga para medir throughput e contencao.
8. Particionar ou arquivar sessoes e receitas antigas conforme o crescimento do historico.

Essas evolucoes podem ser introduzidas nos repositorios e services sem alterar os contratos HTTP atuais.
