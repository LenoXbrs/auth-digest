# Doa+ · Doações de itens com autenticação HTTP Digest

![O caminho de uma requisição: o login Digest acontece uma vez e devolve um JWT; depois, cada requisição à Donations API leva o JWT, e a Donations API confere a sessão na Auth API](docs/fluxo-autenticacao.png)

Sistema de **campanhas de doação de itens** (alimentos, roupas, material escolar...) formado por três APIs REST em Spring Boot. Elas conversam por **REST** (síncrono), por **mensageria com RabbitMQ** (assíncrono) e com uma API pública externa, a **Google Geocoding API**.

**Versão online:** Auth API https://auth-api-production-7a68.up.railway.app · Donations API https://donations-api-production.up.railway.app

| Seção | Conteúdo |
|---|---|
| [1. Descrição técnica e arquitetura](#1-descrição-técnica-e-arquitetura) | o problema, os serviços, os bancos, a autenticação Digest e a segurança |
| [2. Ferramentas e tecnologias](#2-ferramentas-e-tecnologias) | linguagem, frameworks, banco, broker, infraestrutura e testes |
| [3. Execução e implantação](#3-execução-e-implantação) | rodar localmente, rodar os testes, variáveis de ambiente e deploy no Railway |
| [4. Endpoints e fluxos de integração](#4-endpoints-e-fluxos-de-integração) | todas as rotas, exemplos, erros e os fluxos entre os serviços |
| [5. Informações para a avaliação](#5-informações-para-a-avaliação) | usuários de teste, roteiro de teste, Postman, decisões, limitações, estrutura e equipe |

---

## 1. Descrição técnica e arquitetura

### O problema

Igrejas, ONGs e escolas (perfil `EMPRESA`) abrem campanhas dizendo **o que precisam e quanto** ("Arroz 5 kg, 50 pacotes"). Pessoas (perfil `DOADOR`) escolhem um item e **prometem** uma quantidade; quando levam os itens ao local, a instituição marca a doação como **entregue**. O doador pode **seguir** instituições e é notificado quando elas publicam uma campanha ou mandam um aviso. A administração (perfil `ADMIN`) supervisiona tudo.

Casos de uso principais:

1. O doador se cadastra e faz login com HTTP Digest (a senha não trafega).
2. A igreja cadastra seus dados e endereço; o Google Geocoding transforma o endereço em coordenadas.
3. A igreja cria a campanha "Cestas de Natal" com a lista de itens pedidos. Se não informar local de entrega, vale o endereço cadastrado.
4. Quem segue a igreja recebe uma notificação da campanha nova. A igreja também pode mandar avisos avulsos ("faltam cobertores").
5. O doador vê as campanhas ativas, quanto falta de cada item, as instituições perto dele, e promete doar 5 pacotes de arroz. O sistema não deixa prometer mais do que falta.
6. A igreja vê quem prometeu o quê (com telefone, para combinar a entrega) e marca como entregue quando recebe.
7. O doador acompanha o próprio histórico e cancela uma promessa que ainda não entregou.
8. O admin vê todas as doações e edita, encerra ou exclui campanhas.
9. Qualquer usuário faz logout, e o token deixa de valer em todas as APIs.

### Arquitetura

```
                         Cliente (Postman, curl, Swagger)
        1. POST /auth/login (Digest)  │            │ 3. Authorization: Bearer <JWT>
                                      ▼            ▼
┌──────────────┐  4. GET /auth/sessao   ┌────────────────┐  geocode   ┌────────────────────┐
│  Auth API    │ ◄───────────────────── │ Donations API  │ ─────────► │ Google Geocoding   │
│  :8081       │  5. GET /auth/usuarios │ :8082          │            │ API (externa)      │
│              │ ◄───────────────────── │                │            └────────────────────┘
└──────┬───────┘                        └───────┬────────┘
       │ 2. devolve JWT (HS256)                 │ 6. publica empresa.{id}.campanha / .aviso
    auth_db                              donations_db   ▼
                                       ┌──────────────────────────────┐
       ▲  4. GET /auth/sessao          │ RabbitMQ · exchange topic    │
       └────────────────────────────── │ doamais.eventos              │
                                       └──────────────┬───────────────┘
                                                      │ 7. fila usuario-api.notificacoes (empresa.#)
                                                      ▼
                                       ┌──────────────────────────────┐
                                       │ API Usuário :8083            │
                                       │ seguir instituições,         │
                                       │ notificações (sininho)       │
                                       └──────────────┬───────────────┘
                                                  usuario_db
```

| | Auth API | Donations API | API Usuário |
|---|---|---|---|
| Pasta | raiz do repositório | `donations-api/` | `usuario-api/` |
| Responsabilidade | autentica com **HTTP Digest**, emite e revoga JWTs, informa dados de usuários | lado da instituição: cadastro e endereço, campanhas, itens, doações e avisos; **publica** eventos | lado do doador: seguir instituições; **consome** os eventos e cria as notificações |
| Banco | `auth_db` | `donations_db` | `usuario_db` |
| Fala com | ninguém (é chamada pelas outras) | Auth API (REST), RabbitMQ (publica), Google Geocoding (REST) | Auth API (REST), RabbitMQ (consome) |
| Swagger | `/swagger-ui.html` | `/swagger-ui.html` | `/swagger-ui.html` |

Princípios da arquitetura:

- **Um banco por serviço.** Nenhuma API lê o banco da outra; dados de outro serviço chegam por REST ou por evento. Os usuários são ligados entre os bancos pelo `username` do JWT.
- **Síncrono quando a resposta é necessária na hora:** login, conferência de sessão, dados do responsável pela campanha.
- **Assíncrono quando o emissor não precisa esperar:** avisar os seguidores. A Donations API não sabe quem segue a instituição nem se a API Usuário está no ar.
- **Autenticação centralizada, autorização local.** A Auth API é a única que conhece senhas (HA1). As outras validam a assinatura do JWT com o segredo compartilhado, perguntam à Auth API se a sessão ainda vale e decidem as permissões por perfil.

Organização interna de cada API (camadas):

| Pacote | Papel |
|---|---|
| `controller` | rotas REST, validação da entrada (`@Valid`) e documentação OpenAPI |
| `service` | regras de negócio e permissões de dono |
| `repository` | acesso ao banco com Spring Data JPA |
| `model` | entidades JPA |
| `dto` | corpo das requisições e respostas (records) |
| `security` | interceptador que valida o JWT, rate limiting, `@PerfisPermitidos`, `@Publico` |
| `integration` | clientes HTTP de serviços externos (Auth API, Google) |
| `mensageria` | eventos, publicador e consumidor do RabbitMQ |
| `exception` | erros de negócio com status HTTP e o tratador global |

### Dados gerenciados

O schema de cada banco é criado pelo **Flyway**, com migrations separadas por função (criar tabela, constraints, índices, dados iniciais) e escritas de forma idempotente (`IF NOT EXISTS`, `DROP CONSTRAINT IF EXISTS` + `ADD`, `ON CONFLICT DO NOTHING`).

**Auth API (`auth_db`)**

| Tabela | Campos |
|---|---|
| `perfis` | id, nome (ADMIN, EMPRESA, DOADOR) |
| `usuarios` | id, username, email, ha1, realm, perfil, ativo |
| `digest_nonces` | id, nonce, expira_em, ultimo_nc |
| `tokens_revogados` | id, jti, expira_em, revogado_em |

**Donations API (`donations_db`)**

| Tabela | Campos | Registros iniciais |
|---|---|---|
| `campanhas` | id, título, descrição, categoria, status, empresa responsável, local de entrega, horário de entrega, criado em, atualizado em | 4 |
| `itens_campanha` | id, campanha, nome, unidade, quantidade meta, observação, criado em | 9 |
| `doacoes` | id, item, username do doador, nome, telefone, quantidade, mensagem, anônima, status, criado em, entregue em | 5 |
| `instituicoes` | id, username, nome, CNPJ, telefone, CEP, logradouro, número, complemento, bairro, cidade, UF, horário de atendimento, latitude, longitude | 2 |

O progresso de cada item (prometido, entregue, restante e %) é calculado a partir das doações.

**API Usuário (`usuario_db`)**

| Tabela | Campos | Registros iniciais |
|---|---|---|
| `inscricoes` | id, doador, empresa seguida, data | 3 |
| `notificacoes` | id, evento_id, doador, empresa, tipo (CAMPANHA/AVISO), título, mensagem, campanha, local e horário de entrega, itens, lida, criada em | 0 |

### Perfis e permissões

| Ação | DOADOR | EMPRESA | ADMIN |
|---|:-:|:-:|:-:|
| Cadastrar-se (`POST /auth/registro`) | ✅ | ✅ | ❌ (só pelo banco) |
| Login / logout | ✅ | ✅ | ✅ |
| Listar e ver campanhas, itens e progresso | ✅ | ✅ | ✅ |
| Ver dados de instituições e buscar as próximas | ✅ | ✅ | ✅ (público) |
| Cadastrar dados e endereço da própria instituição | ❌ | ✅ | ❌ |
| Criar campanha com itens | ❌ | ✅ | ❌ |
| Editar campanha, adicionar e remover itens | ❌ | só as suas | ✅ |
| Excluir campanha sem doações | ❌ | ❌ | ✅ |
| Enviar aviso aos seguidores | ❌ | ✅ | ❌ |
| Prometer doação de um item | ✅ | ❌ | ❌ |
| Ver o próprio histórico | ✅ | ❌ | ❌ |
| Ver doações de uma campanha | ❌ | só das suas | ✅ |
| Ver todas as doações | ❌ | ❌ | ✅ |
| Marcar doação como entregue | ❌ | das suas campanhas | ✅ |
| Cancelar doação não entregue | só as suas | ❌ | ✅ |
| Seguir / deixar de seguir instituições | ✅ | ❌ | ❌ |
| Ver e marcar notificações como lidas | ✅ | ❌ | ❌ |
| Ver quantos seguidores a instituição tem | ❌ | só a sua | ✅ |

### Dados protegidos

- **Senhas:** nunca são guardadas nem trafegam. A Auth API guarda só o HA1 = SHA-256(`username:realm:senha`).
- **Nome e telefone do doador:** o ADMIN e o próprio doador sempre veem. A instituição vê para combinar a entrega, **exceto em doações anônimas** (aparece "Doador anônimo").
- **Histórico e notificações:** cada doador só vê os próprios; o ADMIN vê todas as doações.
- **Chaves e segredos** (`JWT_SECRET`, `GOOGLE_MAPS_API_KEY`, senhas de banco e do RabbitMQ) ficam em variáveis de ambiente, nunca no Git.

### Autenticação: HTTP Digest (RFC 7616)

1. O cliente chama `POST /auth/login` sem credenciais.
2. A Auth API responde **401** com o desafio:
   `WWW-Authenticate: Digest realm="doacoes@auth-api", qop="auth", algorithm=SHA-256, nonce="<64 hex aleatórios>"`.
   O nonce é guardado em `digest_nonces` com validade de 5 minutos.
3. O cliente calcula, sem nunca enviar a senha:
   - `HA1 = SHA-256(username:realm:senha)`
   - `HA2 = SHA-256(POST:/auth/login)`
   - `response = SHA-256(HA1:nonce:nc:cnonce:qop:HA2)`
4. O cliente reenvia com `Authorization: Digest username="...", realm="...", nonce="...", uri="/auth/login", qop=auth, nc=00000001, cnonce="...", response="...", algorithm=SHA-256`.
5. A Auth API (`DigestService`) confere algoritmo, qop, realm e uri; procura o nonce (com trava de linha no banco); recusa nonce expirado (401 com `stale=true`) e `nc` repetido (**replay**); recalcula o `response` com o HA1 guardado e compara em **tempo constante**.
6. Se tudo bate, devolve um **JWT HS256** com `sub` (id), `username`, `email`, `role` (perfil), `jti`, `iss` e `exp` (15 min).
7. O cliente usa `Authorization: Bearer <JWT>` na Donations API e na API Usuário. A cada requisição, o `AutenticacaoInterceptor`:
   - verifica assinatura, `exp` e `iss` com o segredo compartilhado (`JWT_SECRET`) → senão **401**;
   - aplica rate limiting por usuário → **429**;
   - pergunta à Auth API (`GET /auth/sessao`) se o token não foi encerrado por logout → senão **401**;
   - confere se o perfil pode usar a rota (`@PerfisPermitidos`) → senão **403**.
8. `POST /auth/logout` guarda o `jti` em `tokens_revogados`; a partir daí o token é recusado em todas as APIs.

**Por que Digest:** a senha não trafega em nenhum formato (ao contrário do Basic, que só codifica em Base64), o servidor guarda só o HA1, e o nonce com validade mais o contador `nc` impedem reaproveitar uma requisição capturada. É um padrão HTTP suportado por `curl --digest` e pelo Postman. O Digest é usado **uma vez**, no login: depois a Auth API troca a prova de identidade por um JWT curto, porque repetir o desafio a cada requisição e compartilhar nonces entre várias APIs não escala.

**Pontos fracos:** o HA1 é um hash rápido (SHA-256), então, se o `auth_db` vazar, senhas fracas podem ser descobertas por força bruta (o Digest não permite bcrypt no servidor). O segredo HS256 é compartilhado: as outras APIs também conseguiriam assinar tokens; com mais serviços, o ideal é RS256. Sem HTTPS, o JWT pode ser capturado e usado até expirar ou até o logout.

| Peça | Arquivo |
|---|---|
| Desafio e validação Digest | `src/.../service/DigestService.java` |
| Leitura do cabeçalho `Authorization: Digest` | `src/.../dto/DigestCredenciais.java` |
| Emissão do JWT | `src/.../service/JwtService.java` |
| Logout, sessão e revogação | `src/.../service/SessaoService.java`, `controller/SessaoController.java` |
| Interceptador das outras APIs | `*/security/AutenticacaoInterceptor.java` |
| Validação do JWT | `*/security/JwtValidador.java` |
| Consulta de sessão na Auth API | `*/security/VerificadorSessaoAuthApi.java` |
| Rate limiting | `*/security/RateLimiter.java` |

### Segurança

| Pergunta | Resposta |
|---|---|
| Como as senhas são protegidas? | Só o HA1 é guardado; a senha não trafega. Mínimo de 8 caracteres no cadastro. |
| Os tokens expiram? | Sim: JWT em 15 min (`JWT_EXPIRACAO`), nonce Digest em 5 min (`DIGEST_NONCE_VALIDADE`). Nonces e tokens revogados vencidos são apagados periodicamente. |
| Dá para encerrar um token antes de expirar? | Sim, `POST /auth/logout`. |
| Rate limiting? | 60 requisições/minuto por usuário; tentativas sem token ou com token inválido contam por IP. Excedeu: 429 com `Retry-After`. |
| E o replay de um login capturado? | Recusado: o `nc` precisa crescer a cada uso do nonce. |
| ADMIN pode se cadastrar sozinho? | Não: `POST /auth/registro` recusa o perfil ADMIN (403). |
| Erros vazam detalhes internos? | Não: erros inesperados viram 500 genérico e vão só para o log. |
| A chave do Google fica exposta? | Não: só a Donations API chama o Google, com a chave em variável de ambiente; o cliente recebe só as coordenadas. |

---

## 2. Ferramentas e tecnologias

| Categoria | Ferramenta | Versão | Uso |
|---|---|---|---|
| Linguagem | Java | 17 | as três APIs |
| Framework | Spring Boot | 4.1.1 | Web MVC, Data JPA, Validation, AMQP |
| Persistência | Spring Data JPA / Hibernate | do Spring Boot | entidades e repositórios |
| Banco de dados | PostgreSQL | 16 | um banco por API |
| Migrations | Flyway | do Spring Boot | versionamento do schema e dados iniciais |
| Mensageria | RabbitMQ + Spring AMQP | 4 (imagem `rabbitmq:4-management`) | eventos de campanha e aviso, exchange topic, fila de erros (DLQ) |
| Token | JJWT | 0.13.0 | emissão e validação de JWT HS256 |
| Hash Digest | `java.security.MessageDigest` | JDK | SHA-256 do Digest, escrito à mão (sem biblioteca) |
| Validação | Bean Validation (Jakarta) | do Spring Boot | `@NotBlank`, `@Size`, `@Pattern`... |
| Documentação da API | springdoc-openapi (Swagger UI) | 3.1.1 | `/swagger-ui.html` em cada API |
| API externa | Google Geocoding API | v1 (JSON) | endereço → latitude/longitude |
| Cliente HTTP | Spring `RestClient` | do Spring Boot | chamadas à Auth API e ao Google, com timeout |
| Testes | JUnit 5, Mockito, AssertJ | do Spring Boot | testes de unidade e do interceptador |
| Build | Maven Wrapper (`mvnw`) | Maven 3.10 | build sem instalar o Maven |
| Containers | Docker e Docker Compose | | `Dockerfile` por API e `docker-compose.yml` com tudo |
| Implantação | Railway | | APIs, bancos e RabbitMQ em produção |
| Testes manuais | Postman, curl | | coleção em `docs/postman/` |

---

## 3. Execução e implantação

### Opção A: Docker (sobe tudo com um comando)

Pré-requisito: Docker com Docker Compose.

```bash
git clone https://github.com/LenoXbrs/auth-digest.git
cd auth-digest
docker compose up --build
```

| Serviço | Endereço |
|---|---|
| Auth API | http://localhost:8081/swagger-ui.html |
| Donations API | http://localhost:8082/swagger-ui.html |
| API Usuário | http://localhost:8083/swagger-ui.html |
| Painel do RabbitMQ | http://localhost:15672 (usuário `doamais`, senha `doamais`, só para desenvolvimento) |
| Bancos | `localhost:5433` (auth), `5434` (donations), `5435` (usuário), usuário e senha `postgres` |

O Flyway cria as tabelas e os dados de exemplo na primeira subida. Para ligar o Google Geocoding, rode com a chave: `GOOGLE_MAPS_API_KEY=sua-chave docker compose up --build`.

### Opção B: sem Docker

Pré-requisitos: JDK 17+, PostgreSQL 16 e RabbitMQ 4 rodando localmente (o RabbitMQ pode ser só o container: `docker run -d -p 5672:5672 -p 15672:15672 rabbitmq:4-management`).

```bash
createdb auth_db
createdb donations_db
createdb usuario_db

# Terminal 1: Auth API (raiz)
./mvnw spring-boot:run

# Terminal 2: Donations API
cd donations-api && ./mvnw spring-boot:run

# Terminal 3: API Usuário
cd usuario-api && ./mvnw spring-boot:run
```

Sem variáveis, as APIs usam `localhost`, usuário e senha `postgres` e o RabbitMQ com `guest/guest`. No Windows, use `mvnw.cmd` no lugar de `./mvnw`.

> Se o Maven reclamar de `release version 17 not supported`, ele está usando um Java antigo. Aponte o `JAVA_HOME` para um JDK 17 ou mais novo.

### Testes automatizados

```bash
cd donations-api && ./mvnw test   # 47 testes, não precisam de banco
cd usuario-api && ./mvnw test     # 24 testes, não precisam de banco
./mvnw test                       # Auth API: sobe a aplicação e precisa do PostgreSQL
```

Os testes cobrem: validação do JWT, o interceptador (401, 403, 429, rotas públicas), privacidade do doador anônimo, publicação dos eventos com a routing key da empresa, o consumidor que cria as notificações, o cadastro da instituição, o cliente do Google (com um servidor HTTP falso: sucesso, `ZERO_RESULTS`, chave recusada, erro 500, sem chave) e o cálculo de distância.

### Variáveis de ambiente

Localmente nada precisa ser configurado. Em produção, defina:

| Variável | API | Padrão | Descrição |
|---|---|---|---|
| `PORT` | todas | 8081 / 8082 / 8083 | Porta HTTP |
| `DB_URL` | todas | `jdbc:postgresql://localhost:5432/<banco>` | Banco de cada API |
| `DB_USERNAME`, `DB_PASSWORD` | todas | `postgres` / `postgres` | Credenciais do banco |
| `JWT_SECRET` | **todas, mesmo valor** | segredo de desenvolvimento | Base64 com 32+ bytes. Gere com `openssl rand -base64 32` |
| `JWT_ISSUER` | todas | `auth-api` | Emissor do token |
| `JWT_EXPIRACAO` | Auth | `PT15M` | Validade do JWT |
| `DIGEST_NONCE_VALIDADE` | Auth | `PT5M` | Validade do nonce Digest |
| `DIGEST_REALM` | Auth | `doacoes@auth-api` | Não altere: os usuários de demonstração dependem dele |
| `AUTH_API_URL` | Donations, Usuário | `http://localhost:8081` | Endereço da Auth API |
| `AUTH_SESSAO_PATH`, `AUTH_USUARIOS_PATH` | Donations, Usuário | `/auth/sessao`, `/auth/usuarios` | Rotas consultadas na Auth API |
| `AUTH_CACHE_USUARIO_SEGUNDOS` | Donations | `300` | Cache dos dados do responsável |
| `INTEGRACAO_TIMEOUT_MS` | Donations, Usuário | `5000` | Timeout das chamadas à Auth API e ao Google |
| `RATE_LIMIT_POR_MINUTO` | Donations, Usuário | `60` | Limite por usuário |
| `RABBITMQ_URL` | Donations, Usuário | `amqp://guest:guest@localhost:5672` | Conexão com o RabbitMQ |
| `MENSAGERIA_EXCHANGE` | Donations, Usuário | `doamais.eventos` | Exchange (topic) dos eventos |
| `MENSAGERIA_FILA` | Usuário | `usuario-api.notificacoes` | Fila da API Usuário (ligada a `empresa.#`) |
| `GOOGLE_MAPS_API_KEY` | Donations | vazio (desligado) | Chave da Google Geocoding API; sem ela, instituições ficam sem coordenadas |

Há modelos em `.env.example`, `donations-api/.env.example` e `usuario-api/.env.example`. Para carregar um `.env` no bash: `set -a; source .env; set +a`.

### Implantação no Railway

Cada API tem seu `Dockerfile`; o Railway constrói a imagem a partir da pasta indicada em *Root Directory*. Os serviços se encontram pela rede privada do Railway (`*.railway.internal`), e as variáveis usam referências como `${{auth-db.PGHOST}}`.

1. **Bancos:** *New → Database → PostgreSQL* três vezes, com os nomes de serviço `auth-db`, `donations-db` e `usuario-db`.
2. **RabbitMQ:** *New → Docker Image* `rabbitmq:4-management`, nome de serviço `rabbitmq`, variáveis `RABBITMQ_DEFAULT_USER` e `RABBITMQ_DEFAULT_PASS` (senha forte) e um volume em `/var/lib/rabbitmq`. Para abrir o painel, gere um domínio na porta `15672`.
3. **Segredo do JWT:** gere um com `openssl rand -base64 32`; o mesmo valor vai nas três APIs.
4. **Auth API:** *New → GitHub Repo*, *Root Directory* vazio (raiz).
   `DB_URL=jdbc:postgresql://${{auth-db.PGHOST}}:${{auth-db.PGPORT}}/${{auth-db.PGDATABASE}}`, `DB_USERNAME=${{auth-db.PGUSER}}`, `DB_PASSWORD=${{auth-db.PGPASSWORD}}`, `JWT_SECRET`.
5. **Donations API:** mesmo repositório, *Root Directory* `donations-api`. Variáveis de banco apontando para `donations-db`, `JWT_SECRET`, e:
   `AUTH_API_URL=http://${{auth-api.RAILWAY_PRIVATE_DOMAIN}}:${{auth-api.PORT}}`,
   `RABBITMQ_URL=amqp://${{rabbitmq.RABBITMQ_DEFAULT_USER}}:${{rabbitmq.RABBITMQ_DEFAULT_PASS}}@${{rabbitmq.RAILWAY_PRIVATE_DOMAIN}}:5672`,
   `GOOGLE_MAPS_API_KEY` (opcional).
6. **API Usuário:** mesmo repositório, *Root Directory* `usuario-api`. Variáveis de banco apontando para `usuario-db`, `JWT_SECRET`, `AUTH_API_URL` e `RABBITMQ_URL` iguais aos do passo 5.
7. Gere um domínio público para cada API e confira `GET /status` em cada uma. Logado como admin, `GET /mensageria/filas` na API Usuário mostra a fila e o consumidor conectados.

**Chave do Google:** no Google Cloud Console, ative a **Geocoding API** num projeto com faturamento, crie uma chave em *Credenciais* e restrinja-a só à Geocoding API.

---

## 4. Endpoints e fluxos de integração

### Como autenticar

Login Digest na Auth API, depois o token no cabeçalho `Authorization: Bearer` nas outras APIs.

```bash
AUTH=http://localhost:8081
DON=http://localhost:8082
USU=http://localhost:8083

# 1. Login Digest (o curl faz o desafio e a resposta sozinho com --digest)
TOKEN=$(curl -s --digest -u maria.souza:Doacao@2026 -X POST $AUTH/auth/login \
        | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')

# 2. Usar o token
curl -H "Authorization: Bearer $TOKEN" $DON/me
```

**Postman:** a coleção em `docs/postman/` já faz o Digest sozinha (script de pré-requisição). Manualmente: aba *Authorization* → *Digest Auth* (em *Advanced*, algorithm `SHA-256`), depois *Bearer Token* com o `access_token`.
**Swagger:** botão **Authorize**, cole o `access_token`.

### Auth API (:8081)

| Método | Rota | Autenticação | Descrição |
|---|---|---|---|
| POST | `/auth/registro` | pública | cria usuário DOADOR ou EMPRESA |
| POST | `/auth/login` | **HTTP Digest** | 401 com desafio; com a resposta certa, devolve o JWT |
| POST | `/auth/logout` | Bearer | revoga o token (204) |
| GET | `/auth/sessao` | Bearer | diz se o token ainda vale (usada pelas outras APIs) |
| GET | `/auth/usuarios/{username}` | Bearer | e-mail e perfil de um usuário (usada pela Donations API) |

### Donations API (:8082)

Todas exigem Bearer, exceto as marcadas como públicas.

| Método | Rota | Quem pode |
|---|---|---|
| GET | `/status` | público |
| GET | `/me` | autenticado |
| GET | `/campanhas?status=&categoria=` | autenticado |
| GET | `/campanhas/{id}` | autenticado |
| POST | `/campanhas` | EMPRESA |
| PUT | `/campanhas/{id}` | EMPRESA responsável, ADMIN |
| DELETE | `/campanhas/{id}` | ADMIN |
| POST | `/campanhas/{id}/itens` | EMPRESA responsável, ADMIN |
| DELETE | `/campanhas/{id}/itens/{itemId}` | EMPRESA responsável, ADMIN |
| GET | `/campanhas/{id}/doacoes` | EMPRESA responsável, ADMIN |
| POST | `/doacoes` | DOADOR |
| GET | `/doacoes/minhas` | DOADOR |
| GET | `/doacoes` | ADMIN |
| GET | `/doacoes/{id}` | doador, EMPRESA responsável, ADMIN |
| PATCH | `/doacoes/{id}/entregue` | EMPRESA responsável, ADMIN |
| PATCH | `/doacoes/{id}/cancelar` | doador, ADMIN |
| POST | `/avisos` | EMPRESA (responde `202`) |
| PUT | `/instituicoes/minha` | EMPRESA |
| GET | `/instituicoes/minha` | EMPRESA |
| GET | `/instituicoes/proximas?lat=&lng=&raioKm=5` | público (raio máximo 50 km, até 50 resultados) |
| GET | `/instituicoes/{username}` | público |

### API Usuário (:8083)

| Método | Rota | Quem pode |
|---|---|---|
| GET | `/status` | público |
| GET | `/me` | autenticado |
| POST | `/inscricoes` `{"empresaUsername": "igreja.sao.jose"}` | DOADOR (a instituição é conferida na Auth API) |
| GET | `/inscricoes/minhas` | DOADOR |
| DELETE | `/inscricoes/{empresaUsername}` | DOADOR |
| GET | `/empresas/{username}/seguidores` | a própria EMPRESA, ADMIN |
| GET | `/notificacoes?naoLidas=false` | DOADOR (as 100 mais recentes) |
| GET | `/notificacoes/nao-lidas` | DOADOR (`{"naoLidas": 3}`, o número do sininho) |
| PATCH | `/notificacoes/{id}/lida` | DOADOR (só as próprias) |
| PATCH | `/notificacoes/lidas` | DOADOR (`{"marcadas": 3}`) |
| GET | `/mensageria/filas` | ADMIN (mensagens aguardando e consumidores de cada fila) |

### Exemplos de requisição

**Cadastro (público)**
```bash
curl -X POST $AUTH/auth/registro -H "Content-Type: application/json" \
  -d '{"username":"ana.costa","email":"ana@email.exemplo","senha":"MinhaSenha123","perfil":"DOADOR"}'
```

**Cadastrar dados e endereço da instituição (EMPRESA)**
```bash
curl -X PUT $DON/instituicoes/minha -H "Authorization: Bearer $TOKEN_IGREJA" -H "Content-Type: application/json" \
  -d '{"nome": "Igreja São José", "cnpj": "12.345.678/0001-90", "telefone": "(85) 3222-1100",
       "cep": "60010-000", "logradouro": "Rua das Flores", "numero": "120", "bairro": "Centro",
       "cidade": "Fortaleza", "uf": "CE", "horarioAtendimento": "Seg a sex, 8h às 17h"}'
```

CEP, CNPJ e telefone são guardados só com os dígitos e devolvidos formatados. A resposta traz `latitude`, `longitude` (se o Google encontrou) e `mapsUrl`, um link "Como chegar".

**Criar campanha (EMPRESA)**: `localEntrega` e `horarioEntrega` são opcionais; vazios, valem os da instituição (sem cadastro, `422`).
```bash
curl -X POST $DON/campanhas -H "Authorization: Bearer $TOKEN_IGREJA" -H "Content-Type: application/json" \
  -d '{
    "titulo": "Páscoa solidária",
    "descricao": "Chocolates e alimentos para as crianças do bairro",
    "categoria": "ALIMENTOS",
    "itens": [
      {"nome": "Ovo de Páscoa", "unidade": "UNIDADE", "quantidadeMeta": 100},
      {"nome": "Leite em pó 400 g", "unidade": "PACOTE", "quantidadeMeta": 40, "observacao": "Dentro da validade"}
    ]
  }'
```

**Ver campanha** (`GET /campanhas/1`): dados locais combinados com o responsável vindo da Auth API.
```json
{
  "id": 1,
  "titulo": "Cestas básicas de Natal",
  "status": "ATIVA",
  "aceitandoDoacoes": true,
  "localEntrega": "Igreja São José, Rua das Flores 120, Centro, Fortaleza-CE",
  "horarioEntrega": "Seg a sex, 8h às 17h",
  "responsavel": {"username": "igreja.sao.jose", "email": "contato@igrejasaojose.exemplo", "perfil": "EMPRESA", "fonte": "Auth API"},
  "itens": [
    {"id": 1, "nome": "Arroz 5 kg", "unidade": "PACOTE", "quantidadeMeta": 50,
     "quantidadePrometida": 0, "quantidadeEntregue": 5, "quantidadeRestante": 45, "percentualEntregue": 10}
  ]
}
```

**Instituições perto de mim (público)**
```bash
curl "$DON/instituicoes/proximas?lat=-3.7319&lng=-38.5267&raioKm=5"
```
```json
[{"username": "igreja.sao.jose", "nome": "Igreja São José",
  "enderecoCompleto": "Rua das Flores, 120, Centro, Fortaleza-CE", "distanciaKm": 0.5,
  "mapsUrl": "https://www.google.com/maps/dir/?api=1&destination=-3.727500,-38.527500"}]
```

**Prometer doação (DOADOR)**
```bash
curl -X POST $DON/doacoes -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"itemId": 1, "quantidade": 5, "nomeCompleto": "Maria Souza",
       "telefone": "(85) 98888-7777", "mensagem": "Levo na sexta!", "anonima": false}'
```

**Aviso aos seguidores (EMPRESA)**
```bash
curl -X POST $DON/avisos -H "Authorization: Bearer $TOKEN_IGREJA" -H "Content-Type: application/json" \
  -d '{"titulo": "Faltam cobertores", "mensagem": "A noite vai ser fria", "campanhaId": 2,
       "itens": [{"nome": "Cobertor", "unidade": "UNIDADE", "quantidadeMeta": 30}]}'
```
```json
{"eventoId": "2b1f0c9e-6a43-4c4f-9a59-0e5f1f6d8a10", "routingKey": "empresa.2.aviso", "publicadoEm": "2026-12-03T15:04:05Z"}
```

**Seguir, sininho e notificações (DOADOR)**
```bash
curl -X POST $USU/inscricoes -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"empresaUsername": "igreja.sao.jose"}'
curl -H "Authorization: Bearer $TOKEN" $USU/notificacoes/nao-lidas
curl -H "Authorization: Bearer $TOKEN" $USU/notificacoes
```

**Outros** · histórico `GET $DON/doacoes/minhas` · entregue `PATCH $DON/doacoes/2/entregue` · logout `POST $AUTH/auth/logout` → `204`.

### Exemplos de erro

Todas as APIs respondem erros no mesmo formato: `{"timestamp", "status", "erro", "mensagem", "detalhes"}` (`detalhes` lista os campos inválidos em erros 400).

**401: login sem credenciais** (é assim que o Digest começa)
```
HTTP/1.1 401
WWW-Authenticate: Digest realm="doacoes@auth-api", qop="auth", algorithm=SHA-256, nonce="9f2c...e41a"

{"status":401,"erro":"Unauthorized","mensagem":"Autenticação Digest necessária"}
```

**401: Donations API sem token**
```
HTTP/1.1 401
WWW-Authenticate: Bearer realm="donations-api", error="invalid_request"

{"status":401,"erro":"Unauthorized",
 "mensagem":"Envie o JWT obtido no login Digest da Auth API no cabeçalho Authorization: Bearer <token>"}
```

**403: perfil sem permissão** (DOADOR criando campanha)
```json
{"status":403,"erro":"Forbidden",
 "mensagem":"Perfil DOADOR não tem permissão para este recurso. Perfis permitidos: EMPRESA"}
```

| Status | Exemplo |
|---|---|
| 400 | dados inválidos, CEP com menos de 8 dígitos, telefone sem DDD, raio acima de 50 km |
| 401 | token expirado, token usado depois do logout, senha errada no Digest |
| 403 | EMPRESA editando campanha de outra, ADMIN tentando se cadastrar |
| 404 | campanha, doação, notificação ou instituição não encontrada |
| 409 | doação já entregue ou cancelada, username repetido, já segue a instituição |
| 422 | quantidade acima do que falta, campanha sem local e instituição sem endereço cadastrado |
| 429 | rate limit (com `Retry-After`) |
| 503 | Auth API ou RabbitMQ fora do ar |

### Fluxos de integração

#### Fluxo 1: login e conferência de sessão (REST, síncrono)

1. Cliente → Auth API: `POST /auth/login` (Digest) → JWT.
2. Cliente → Donations API ou API Usuário: requisição com `Bearer <JWT>`.
3. A API valida a assinatura localmente e chama `GET /auth/sessao` na Auth API repassando o mesmo JWT.
4. Se a Auth API responder 401 (logout), a requisição é recusada com 401. Se a Auth API não responder, a resposta é 503: sem confirmar a sessão, a API não arrisca aceitar um token encerrado.

#### Fluxo 2: dados do responsável pela campanha (REST, síncrono)

`GET /campanhas/{id}` na Donations API junta:
- do **donations_db**: campanha, itens e o progresso de cada item;
- da **Auth API** (`GET /auth/usuarios/{username}`): e-mail e perfil do responsável.

Os dados do responsável ficam em cache por 5 minutos. Se a Auth API não responder, a campanha aparece com `"fonte": "Auth API indisponível"` e sem o e-mail, em vez de falhar.

#### Fluxo 3: campanha ou aviso → notificação dos seguidores (RabbitMQ, assíncrono)

| Peça | Nome | Quem declara |
|---|---|---|
| Exchange (topic, durável) | `doamais.eventos` | Donations API e API Usuário |
| Routing key | `empresa.{id}.campanha` | Donations API, ao criar uma campanha |
| Routing key | `empresa.{id}.aviso` | Donations API, no `POST /avisos` |
| Fila (durável) | `usuario-api.notificacoes`, ligada com `empresa.#` | API Usuário |
| Fila de erros (dead letter) | `usuario-api.notificacoes.dlq`, via exchange `doamais.eventos.dlx` | API Usuário |

1. `POST /campanhas` salva a campanha. **Depois do commit** (`@TransactionalEventListener(AFTER_COMMIT)`), o `PublicadorEventos` envia o evento em JSON. Se o RabbitMQ estiver fora do ar, a campanha continua criada e o erro vai para o log.
2. `POST /avisos` confere que a campanha citada (opcional) é da própria empresa e publica na hora. Se o RabbitMQ estiver fora do ar, responde `503`, porque o aviso não tem outro lugar onde ficar guardado.
3. A exchange entrega a mensagem à fila `usuario-api.notificacoes`.
4. O `ConsumidorNotificacoes` grava uma notificação para cada seguidor da empresa num único `INSERT ... SELECT FROM inscricoes`.
5. Uma mensagem que falhar 3 vezes vai para a fila de erros, sem travar as outras; uma mensagem sem `eventoId`, empresa ou título vai direto para lá.

Cada instituição tem **o seu tópico** (`empresa.{id}.*`, com o id numérico, porque o ponto do username quebraria a separação de palavras do topic). Não existe fila por usuário: a API Usuário tem uma fila para os eventos de todas as empresas, e quem decide os destinatários é a tabela `inscricoes`. Outro serviço pode assinar só uma empresa (`empresa.2.#`) ou só os avisos (`empresa.*.aviso`) sem mudar a Donations API.

**Idempotência:** o `eventoId` é único por mensagem e `notificacoes` tem `UNIQUE (evento_id, doador_username)` com `ON CONFLICT DO NOTHING`. Se a mesma mensagem chegar de novo, ninguém é notificado duas vezes.

Evento de campanha (`campanha.publicada`):

```json
{
  "eventoId": "2b1f0c9e-6a43-4c4f-9a59-0e5f1f6d8a10",
  "tipo": "campanha.publicada",
  "ocorridoEm": "2026-11-28T15:04:05Z",
  "campanhaId": 5,
  "titulo": "Páscoa solidária",
  "descricao": "Chocolates e alimentos para as crianças do bairro",
  "categoria": "ALIMENTOS",
  "empresaId": 2,
  "empresaUsername": "igreja.sao.jose",
  "localEntrega": "Igreja São José, Rua das Flores, 120, Centro, Fortaleza-CE",
  "horarioEntrega": "Seg a sex, 8h às 17h",
  "itens": [{"nome": "Ovo de Páscoa", "unidade": "UNIDADE", "quantidadeMeta": 100, "observacao": null}]
}
```

O evento de aviso (`aviso.publicado`) tem o mesmo formato, com `mensagem` no lugar de `descricao` e `campanhaId`/`itens` opcionais.

Por que um broker e não uma chamada REST: a Donations API não depende da API Usuário estar no ar (a fila é durável e guarda as mensagens até ela voltar), a instituição recebe a resposta na hora, e outros serviços (e-mail, WhatsApp, estatísticas) podem assinar os mesmos eventos sem mudar quem publica.

#### Fluxo 4: endereço → coordenadas (Google Geocoding, REST externo)

| Requisição | Quando | Dados usados |
|---|---|---|
| `GET https://maps.googleapis.com/maps/api/geocode/json?address=...&key=...&region=br` | em `PUT /instituicoes/minha`, só se o endereço mudou ou ainda não tem coordenadas | `results[0].geometry.location` (lat/lng) |

1. A instituição salva o endereço; a Donations API monta "logradouro, número, bairro, cidade-UF, CEP, Brasil" e chama o Google (`GoogleGeocodingClient`, com timeout).
2. As coordenadas são gravadas em `instituicoes`.
3. `GET /instituicoes/proximas` calcula a distância no PostgreSQL pela fórmula de Haversine, sem chamar o Google a cada busca.
4. As respostas trazem `mapsUrl`, um link de rota do Google Maps que não usa chave nem tem custo.

Falhas: sem chave, endereço não encontrado (`ZERO_RESULTS`), chave recusada (`REQUEST_DENIED`) ou timeout, o cadastro é salvo do mesmo jeito, sem coordenadas, e o erro vai para o log. Se o endereço mudou e o Google falhou, as coordenadas antigas são apagadas, para a instituição não aparecer no lugar errado. Sem coordenadas, ela só não entra na busca por proximidade.

---

## 5. Informações para a avaliação

### Usuários de demonstração

Senha de todos: **`Doacao@2026`**

| Username | Perfil | Nos dados de exemplo |
|---|---|---|
| `admin` | ADMIN | |
| `igreja.sao.jose` | EMPRESA | campanhas 1 (cestas de Natal) e 2 (agasalho); endereço cadastrado em Fortaleza-CE |
| `escola.esperanca` | EMPRESA | campanhas 3 (volta às aulas) e 4 (kits de higiene, encerrada); endereço cadastrado |
| `maria.souza` | DOADOR | doações 1, 3 e 5; segue `igreja.sao.jose` |
| `joao.lima` | DOADOR | doações 2 (anônima) e 4; segue `igreja.sao.jose` e `escola.esperanca` |

### Roteiro de teste rápido

Com o sistema no ar (`docker compose up --build`):

```bash
AUTH=http://localhost:8081; DON=http://localhost:8082; USU=http://localhost:8083
login() { curl -s --digest -u $1:Doacao@2026 -X POST $AUTH/auth/login | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p'; }

TOKEN_IGREJA=$(login igreja.sao.jose)
TOKEN_MARIA=$(login maria.souza)

# 1. Login Digest sem credenciais: 401 com o desafio
curl -i -X POST $AUTH/auth/login

# 2. Instituições perto de um ponto no centro de Fortaleza (público)
curl "$DON/instituicoes/proximas?lat=-3.7319&lng=-38.5267&raioKm=5"

# 3. A igreja cria uma campanha sem endereço (usa o cadastrado) e manda um aviso
curl -X POST $DON/campanhas -H "Authorization: Bearer $TOKEN_IGREJA" -H "Content-Type: application/json" \
  -d '{"titulo":"Agasalho 2","descricao":"Cobertores","categoria":"ROUPAS","itens":[{"nome":"Cobertor","unidade":"UNIDADE","quantidadeMeta":10}]}'
curl -X POST $DON/avisos -H "Authorization: Bearer $TOKEN_IGREJA" -H "Content-Type: application/json" \
  -d '{"titulo":"Faltam cobertores","mensagem":"A noite vai ser fria"}'

# 4. A maria, que segue a igreja, recebeu as duas notificações
curl -H "Authorization: Bearer $TOKEN_MARIA" $USU/notificacoes/nao-lidas
curl -H "Authorization: Bearer $TOKEN_MARIA" $USU/notificacoes

# 5. Doação e permissão: a maria doa (201) e não consegue criar campanha (403)
curl -X POST $DON/doacoes -H "Authorization: Bearer $TOKEN_MARIA" -H "Content-Type: application/json" \
  -d '{"itemId":1,"quantidade":2,"nomeCompleto":"Maria Souza","telefone":"(85) 98888-7777","anonima":false}'
curl -X POST $DON/campanhas -H "Authorization: Bearer $TOKEN_MARIA" -H "Content-Type: application/json" -d '{}'

# 6. Logout: o mesmo token passa a ser recusado nas outras APIs (401)
curl -X POST -H "Authorization: Bearer $TOKEN_MARIA" $AUTH/auth/logout
curl -H "Authorization: Bearer $TOKEN_MARIA" $DON/me
```

### Postman e Swagger

- **Postman:** importe `docs/postman/sistema-doacoes.postman_collection.json`. As variáveis `authUrl`, `donationsUrl` e `usuarioUrl` apontam para as URLs; troque para `localhost` para testar localmente. O login Digest é feito por um script de pré-requisição, e a pasta "Fluxo: registro + login" roda em sequência (cadastro, erros, login, sessão, logout).
- **Swagger:** `/swagger-ui.html` em cada API, com o botão **Authorize** para colar o token.

### Decisões de projeto

| Decisão | Motivo |
|---|---|
| Digest só no login, JWT depois | a senha não trafega, e o JWT evita um desafio Digest a cada requisição em cada API |
| Logout com lista de tokens revogados | JWT não expira antes do `exp` sozinho; as APIs consultam `GET /auth/sessao` |
| Um banco por API | serviços independentes; dados de outro serviço chegam por REST ou evento |
| Um tópico por empresa, uma fila por serviço | a empresa publica sem saber quem a segue; os destinatários saem da tabela `inscricoes` |
| Evento publicado depois do commit | nunca anunciar uma campanha que sofreu rollback |
| Fila de erros (DLQ) | uma mensagem com defeito não trava as outras |
| Idempotência por `UNIQUE` + `ON CONFLICT` | a mesma mensagem entregue duas vezes não duplica notificações |
| Geocoding só ao salvar | custo baixo no Google; a busca por proximidade roda no PostgreSQL |
| Migrations idempotentes e separadas por função | podem rodar em bancos já existentes sem quebrar |

### Limitações conhecidas

- O HA1 é SHA-256 sem custo computacional: um vazamento do `auth_db` expõe senhas fracas à força bruta (limitação do próprio Digest).
- O segredo do JWT (HS256) é compartilhado entre as APIs; o ideal com mais serviços seria RS256.
- As notificações ficam guardadas e o cliente busca (`GET /notificacoes/nao-lidas`); não há push, e-mail ou WebSocket.
- Quem passa a seguir uma instituição não recebe as notificações anteriores à inscrição.
- A campanha guarda uma cópia do endereço quando é criada; mudar o endereço da instituição não altera campanhas antigas.
- A busca por proximidade só encontra instituições com coordenadas (é preciso a chave do Google, exceto para os dados de exemplo, que já vêm com coordenadas aproximadas).

### Estrutura do repositório

```
auth-digest/
├── src/main/java/.../authdonation      Auth API
│   ├── controller/   AuthController (login, registro), SessaoController (logout, sessão, usuários)
│   ├── service/      DigestService, JwtService, SessaoService, UsuarioService
│   └── dto/  model/  repository/  exception/
├── src/main/resources/db/migration     V1..V8 (tabelas, constraints, índices, perfis, usuários demo)
├── Dockerfile  docker-compose.yml  .env.example
├── docs/                               imagem do fluxo de autenticação e coleção do Postman
├── donations-api/                      Donations API (lado da instituição)
│   ├── src/main/java/.../donations
│   │   ├── config/       WebConfig (registra o interceptador), OpenApiConfig, RabbitConfig
│   │   ├── controller/   CampanhaController, DoacaoController, AvisoController, InstituicaoController, UsuarioController
│   │   ├── security/     AutenticacaoInterceptor, JwtValidador, VerificadorSessaoAuthApi, RateLimiter
│   │   ├── integration/  AuthApiClient, GoogleGeocodingClient
│   │   ├── mensageria/   RotasEmpresa, CampanhaPublicadaEvento, AvisoPublicadoEvento, PublicadorEventos
│   │   ├── service/      CampanhaService, DoacaoService, AvisoService, InstituicaoService, ResponsavelService
│   │   └── dto/  model/  repository/  exception/
│   ├── src/main/resources/db/migration V1..V10 (campanhas, itens, doações, instituições, coordenadas)
│   └── Dockerfile  .env.example
└── usuario-api/                        API Usuário (lado do doador)
    ├── src/main/java/.../usuarios
    │   ├── controller/   InscricaoController, NotificacaoController, MensageriaController, UsuarioController
    │   ├── mensageria/   RabbitConfig (exchange, fila, DLQ), DeclaracaoFilas, EventoEmpresa, ConsumidorNotificacoes
    │   ├── security/     mesmo interceptador e validação de JWT da Donations API
    │   ├── service/      InscricaoService, NotificacaoService
    │   └── dto/  model/  repository/  exception/  integration/
    ├── src/main/resources/db/migration V1..V5 (inscrições, notificações, constraints e índices)
    └── Dockerfile  .env.example
```

### Equipe

| Integrante |
|---|
| Luis Eduardo |
| Thiago Mattos |
