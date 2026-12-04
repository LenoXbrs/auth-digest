# Doa+ · Doações de itens com autenticação HTTP Digest

![O caminho de uma requisição: o login Digest acontece uma vez e devolve um JWT; depois, cada requisição à Donations API leva o JWT, e a Donations API confere a sessão na Auth API](docs/fluxo-autenticacao.png)

Sistema de **campanhas de doação de itens** (alimentos, roupas, material escolar...) formado por três APIs REST em Spring Boot que conversam por **REST** (síncrono) e por **mensageria com RabbitMQ** (assíncrono):

```
Cliente (curl, Postman, Swagger)
   │ 1. POST /auth/login  (HTTP Digest)         │ 3. Authorization: Bearer <JWT>
   ▼                                            ▼
Auth API :8081  ◄── 4. GET /auth/sessao ─────  Donations API :8082 ── 6. "empresa.{id}.*" ──►  RabbitMQ
   │            ◄── 5. GET /auth/usuarios/{u} ─      │                                              │
 auth_db           (repassando o JWT)          donations_db                                         │ 7. fila
   │                                                                                                ▼
   └─ 2. devolve um JWT (HS256)                         API Usuário :8083 (seguir instituições, avisos)
                                                                 │
                                                             usuario_db
```

| | Auth API | Donations API | API Usuário |
|---|---|---|---|
| Pasta | raiz do repositório | `donations-api/` | `usuario-api/` |
| Função | autentica com **HTTP Digest**, emite e encerra JWTs, informa dados de usuários | lado da instituição: campanhas, itens pedidos e doações; **publica** eventos | lado do doador: seguir instituições; **consome** os eventos e avisa os seguidores |
| Banco | `auth_db` (PostgreSQL) | `donations_db` (PostgreSQL) | `usuario_db` (PostgreSQL) |
| Swagger | `/swagger-ui.html` | `/swagger-ui.html` | `/swagger-ui.html` |

**Versão online:** Auth API https://auth-api-production-7a68.up.railway.app · Donations API https://donations-api-production.up.railway.app

---

## 1. Apresentação do sistema

**Nome:** Doa+ · rede de doações de itens para instituições.

Igrejas, ONGs e escolas (perfil `EMPRESA`) abrem campanhas dizendo **o que precisam e quanto** ("Arroz 5 kg, 50 pacotes"). Pessoas (perfil `DOADOR`) escolhem um item e **prometem** uma quantidade; quando levam os itens ao local, a instituição marca a doação como **entregue**. A administração (perfil `ADMIN`) supervisiona tudo.

### Casos de uso principais

1. O doador se cadastra e faz login com HTTP Digest (a senha não trafega).
2. A igreja cria a campanha "Cestas de Natal" com a lista de itens pedidos, o local e o horário de entrega.
3. O doador vê as campanhas ativas, quanto falta de cada item e quem é o responsável, e promete doar 5 pacotes de arroz. O sistema não deixa prometer mais do que falta.
4. A igreja vê quem prometeu o quê (com telefone, para combinar a entrega) e marca como entregue quando recebe.
5. O doador acompanha o próprio histórico e cancela uma promessa que ainda não entregou.
6. O admin vê todas as doações e edita, encerra ou exclui campanhas.
7. Qualquer usuário faz logout, e o token deixa de valer nas duas APIs.

### Tipos de usuário e permissões

| Ação | DOADOR | EMPRESA | ADMIN |
|---|:-:|:-:|:-:|
| Cadastrar-se (`POST /auth/registro`) | ✅ | ✅ | ❌ (só pelo banco) |
| Login / logout | ✅ | ✅ | ✅ |
| Listar e ver campanhas, itens e progresso | ✅ | ✅ | ✅ |
| Criar campanha com itens | ❌ | ✅ | ❌ |
| Editar campanha, adicionar e remover itens | ❌ | só as suas | ✅ |
| Excluir campanha sem doações | ❌ | ❌ | ✅ |
| Prometer doação de um item | ✅ | ❌ | ❌ |
| Ver o próprio histórico | ✅ | ❌ | ❌ |
| Ver doações de uma campanha | ❌ | só das suas | ✅ |
| Ver todas as doações | ❌ | ❌ | ✅ |
| Marcar doação como entregue | ❌ | das suas campanhas | ✅ |
| Cancelar doação não entregue | só as suas | ❌ | ✅ |

### Dados gerenciados

**Auth API**

| Recurso | Campos |
|---|---|
| Usuário (`usuarios`) | id, username, email, ha1, realm, perfil, ativo |
| Perfil (`perfis`) | id, nome (ADMIN, EMPRESA, DOADOR) |
| Nonce Digest (`digest_nonces`) | id, nonce, expira_em, ultimo_nc |
| Token revogado (`tokens_revogados`) | id, jti, expira_em, revogado_em |

**Donations API**

| Recurso | Campos | Registros iniciais |
|---|---|---|
| Campanha (`campanhas`) | id, título, descrição, categoria, status, empresa responsável, local de entrega, horário de entrega, criado em, atualizado em (10) | 4 |
| Item pedido (`itens_campanha`) | id, campanha, nome, unidade, quantidade meta, observação, criado em (7) | 9 |
| Doação (`doacoes`) | id, item, username do doador, nome do doador, telefone do doador, quantidade, mensagem, anônima, status, criado em, entregue em (11) | 5 |

O progresso de cada item (prometido, entregue, restante e %) é calculado a partir das doações.

### Dados protegidos

- **Senhas:** nunca são guardadas nem trafegam. A Auth API guarda só o HA1 = SHA-256(`username:realm:senha`).
- **Nome e telefone do doador:** o ADMIN e o próprio doador sempre veem. A instituição vê para combinar a entrega, **exceto em doações anônimas** (aparece "Doador anônimo").
- **Histórico de doações:** cada doador só vê o próprio; o ADMIN vê todos.

---

## 2. Autenticação: HTTP Digest (RFC 7616)

### Como funciona, passo a passo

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
7. O cliente usa `Authorization: Bearer <JWT>` na Donations API. A cada requisição, a Donations API:
   - verifica assinatura, `exp` e `iss` com o segredo compartilhado (`JWT_SECRET`) → senão **401**;
   - aplica rate limiting por usuário → **429**;
   - pergunta à Auth API (`GET /auth/sessao`) se o token não foi encerrado por logout → senão **401**;
   - confere se o perfil pode usar a rota (`@PerfisPermitidos`) → senão **403**.
8. `POST /auth/logout` guarda o `jti` em `tokens_revogados`; a partir daí o token é recusado nas duas APIs.

### Por que escolhemos Digest

- A senha **não trafega** em nenhum formato, ao contrário do Basic Auth (que só codifica em Base64).
- O servidor não precisa guardar a senha: guarda só o HA1.
- O nonce com validade e o contador `nc` impedem que uma requisição capturada seja reaproveitada.
- É um padrão HTTP (RFC 7616) suportado por `curl --digest`, Postman e bibliotecas HTTP, sem depender de provedor externo.

O Digest é usado **uma vez**, no login. Depois a Auth API troca a prova de identidade por um JWT curto, porque repetir o desafio Digest a cada requisição e compartilhar nonces entre duas APIs não escala.

### Pontos fortes

- Senha nunca trafega nem é armazenada em texto.
- Proteção contra replay (nonce com validade + `nc` crescente + trava pessimista no banco).
- Mesma mensagem para usuário inexistente e senha errada (evita descobrir usernames).
- Comparação do hash em tempo constante (evita ataque de tempo).
- Logout de verdade: o token é revogado e a Donations API descobre na hora.

### Pontos fracos e quando não usar

- O HA1 é um hash rápido (SHA-256). Se o `auth_db` vazar, senhas fracas podem ser descobertas por força bruta, e o Digest não permite bcrypt/argon2 no servidor.
- Exige um vai-e-volta (desafio + resposta) e guardar nonces no servidor.
- Navegadores e bibliotecas front-end têm suporte ruim a Digest com SHA-256; é mais natural em Postman, curl e integrações.
- **Segredo compartilhado (HS256):** a Donations API tem o mesmo segredo que assina os tokens, então também conseguiria criar tokens. Com mais serviços, o ideal é assinatura assimétrica (RS256), em que só a Auth API tem a chave privada.
- Sem HTTPS, o JWT pode ser capturado e usado até expirar (15 min) ou até o logout. Em produção, HTTPS é obrigatório.
- Não use quando o sistema precisa de login social, delegação de acesso a terceiros ou SSO; aí OAuth2/OIDC encaixa melhor.

### Implementação

Tecnologias: Java 17, Spring Boot 4.1, Spring Web MVC, Spring Data JPA, PostgreSQL 16, Flyway, jjwt 0.13, springdoc-openapi.

| Peça | Arquivo |
|---|---|
| Desafio e validação Digest | `src/.../service/DigestService.java` |
| Leitura do cabeçalho `Authorization: Digest` | `src/.../dto/DigestCredenciais.java` |
| Emissão do JWT | `src/.../service/JwtService.java` |
| Logout, sessão e revogação | `src/.../service/SessaoService.java`, `controller/SessaoController.java` |
| 401 com novo desafio Digest | `src/.../exception/GlobalExceptionHandler.java` |
| Interceptador da Donations API | `donations-api/src/.../security/AutenticacaoInterceptor.java` |
| Validação do JWT na Donations API | `donations-api/src/.../security/JwtValidador.java` |
| Consulta de sessão na Auth API | `donations-api/src/.../security/VerificadorSessaoAuthApi.java` |
| Permissões por perfil | `@PerfisPermitidos` e regras de dono nos serviços |
| Rate limiting | `donations-api/src/.../security/RateLimiter.java` |

### Segurança

| Pergunta | Resposta |
|---|---|
| Como as senhas são protegidas? | Só o HA1 é guardado; a senha não trafega. Mínimo de 8 caracteres no cadastro. |
| Os tokens expiram? | Sim: JWT em 15 min (`JWT_EXPIRACAO`), nonce Digest em 5 min (`DIGEST_NONCE_VALIDADE`). Nonces e tokens revogados vencidos são apagados periodicamente. |
| Dá para encerrar um token antes de expirar? | Sim, `POST /auth/logout`. |
| Rate limiting? | Donations API: 60 requisições/minuto por usuário; tentativas sem token ou com token inválido contam por IP. Excedeu: 429 com `Retry-After`. |
| E o replay de um login capturado? | Recusado: o `nc` precisa crescer a cada uso do nonce. |
| ADMIN pode se cadastrar sozinho? | Não: `POST /auth/registro` recusa o perfil ADMIN (403). |
| Erros vazam detalhes internos? | Não: erros inesperados viram 500 genérico e vão só para o log. |

---

## 3. Documentação de uso

### Rodando localmente

**Opção A: Docker (sobe tudo com um comando)**

```bash
git clone https://github.com/LenoXbrs/auth-digest.git
cd auth-digest
docker compose up --build
```

Auth API em http://localhost:8081, Donations API em http://localhost:8082/swagger-ui.html. O Flyway cria as tabelas e os dados de exemplo.

**Opção B: sem Docker**

Pré-requisitos: Java 17+ (JDK) e PostgreSQL 16.

```bash
createdb auth_db
createdb donations_db

# Terminal 1: Auth API (raiz)
./mvnw spring-boot:run

# Terminal 2: Donations API
cd donations-api
./mvnw spring-boot:run
```

> Se o Maven reclamar de `release version 17 not supported`, ele está usando um Java antigo. Rode `export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` antes.

Testes da Donations API: `cd donations-api && ./mvnw test` (não precisam de banco). O teste da Auth API sobe a aplicação inteira e precisa do PostgreSQL rodando.

### Variáveis de ambiente

As APIs funcionam localmente sem configurar nada (os padrões apontam para `localhost`). Em produção, defina:

| Variável | API | Padrão | Descrição |
|---|---|---|---|
| `PORT` | ambas | 8081 / 8082 | Porta HTTP |
| `DB_URL` | ambas | `jdbc:postgresql://localhost:5432/auth_db` ou `.../donations_db` | Banco de cada API |
| `DB_USERNAME`, `DB_PASSWORD` | ambas | `postgres` / `postgres` | Credenciais do banco |
| `JWT_SECRET` | **ambas, mesmo valor** | segredo de desenvolvimento | Base64 com 32+ bytes. Gere com `openssl rand -base64 32` |
| `JWT_ISSUER` | ambas | `auth-api` | Emissor do token |
| `JWT_EXPIRACAO` | Auth | `PT15M` | Validade do JWT |
| `DIGEST_NONCE_VALIDADE` | Auth | `PT5M` | Validade do nonce Digest |
| `DIGEST_REALM` | Auth | `doacoes@auth-api` | Não altere: os usuários de demonstração dependem dele |
| `AUTH_API_URL` | Donations | `http://localhost:8081` | Endereço da Auth API |
| `AUTH_SESSAO_PATH`, `AUTH_USUARIOS_PATH` | Donations | `/auth/sessao`, `/auth/usuarios` | Rotas consultadas na Auth API |
| `AUTH_CACHE_USUARIO_SEGUNDOS` | Donations | `300` | Cache dos dados do responsável |
| `INTEGRACAO_TIMEOUT_MS` | Donations | `5000` | Timeout das chamadas à Auth API |
| `RATE_LIMIT_POR_MINUTO` | Donations | `60` | Limite por usuário |
| `RABBITMQ_URL` | Donations, Usuário | `amqp://guest:guest@localhost:5672` | Conexão com o RabbitMQ (`amqp://usuario:senha@host:5672`) |
| `MENSAGERIA_EXCHANGE` | Donations, Usuário | `doamais.eventos` | Exchange (topic) onde os eventos são publicados |
| `MENSAGERIA_FILA` | Usuário | `usuario-api.notificacoes` | Fila da API Usuário (ligada a `empresa.#`) |

A API Usuário usa as mesmas variáveis da Donations API para banco, Auth API, JWT e rate limiting (porta padrão `8083`, banco `usuario_db`).

Há modelos em `.env.example` (Auth), `donations-api/.env.example` e `usuario-api/.env.example`. Para carregar um `.env`: `set -a; source .env; set +a`.

### Usuários de demonstração

Senha de todos: **`Doacao@2026`**

| Username | Perfil | Nos dados de exemplo |
|---|---|---|
| `admin` | ADMIN | |
| `igreja.sao.jose` | EMPRESA | responsável pelas campanhas 1 (cestas de Natal) e 2 (agasalho) |
| `escola.esperanca` | EMPRESA | responsável pelas campanhas 3 (volta às aulas) e 4 (kits de higiene, encerrada) |
| `maria.souza` | DOADOR | doações 1, 3 e 5 |
| `joao.lima` | DOADOR | doações 2 (anônima) e 4 |

### Endpoints

**Auth API**

| Método | Rota | Autenticação |
|---|---|---|
| POST | `/auth/registro` | pública |
| POST | `/auth/login` | **HTTP Digest** |
| POST | `/auth/logout` | Bearer |
| GET | `/auth/sessao` | Bearer |
| GET | `/auth/usuarios/{username}` | Bearer |

**Donations API** (todas exigem Bearer, menos `/status`)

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
| POST | `/avisos` | EMPRESA (avisa os seguidores do que está precisando; responde `202`) |

### Como autenticar em cada endpoint protegido

Todos seguem o mesmo fluxo: login Digest na Auth API, depois o token no cabeçalho `Authorization: Bearer`.

```bash
AUTH=http://localhost:8081
DON=http://localhost:8082

# 1. Login Digest (o curl faz o desafio e a resposta sozinho com --digest)
TOKEN=$(curl -s --digest -u maria.souza:Doacao@2026 -X POST $AUTH/auth/login \
        | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')

# 2. Usar o token
curl -H "Authorization: Bearer $TOKEN" $DON/me
```

**Postman:** no login, aba *Authorization* → *Digest Auth* (username, password; em *Advanced*, algorithm `SHA-256`). Copie o `access_token` e use *Bearer Token* nas outras chamadas.
**Swagger da Donations API:** botão **Authorize**, cole o `access_token`.

### Exemplos de requisição

**Cadastro (público)**
```bash
curl -X POST $AUTH/auth/registro -H "Content-Type: application/json" \
  -d '{"username":"ana.costa","email":"ana@email.exemplo","senha":"MinhaSenha123","perfil":"DOADOR"}'
```

**Criar campanha (EMPRESA)**
```bash
curl -X POST $DON/campanhas -H "Authorization: Bearer $TOKEN_IGREJA" -H "Content-Type: application/json" \
  -d '{
    "titulo": "Páscoa solidária",
    "descricao": "Chocolates e alimentos para as crianças do bairro",
    "categoria": "ALIMENTOS",
    "localEntrega": "Igreja São José, Rua das Flores 120, Centro, Fortaleza-CE",
    "horarioEntrega": "Seg a sex, 8h às 17h",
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
     "quantidadePrometida": 0, "quantidadeEntregue": 5, "quantidadeRestante": 45, "percentualEntregue": 10},
    {"id": 2, "nome": "Feijão 1 kg", "unidade": "PACOTE", "quantidadeMeta": 80,
     "quantidadePrometida": 10, "quantidadeEntregue": 0, "quantidadeRestante": 70, "percentualEntregue": 0}
  ]
}
```

**Prometer doação (DOADOR)**
```bash
curl -X POST $DON/doacoes -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"itemId": 1, "quantidade": 5, "nomeCompleto": "Maria Souza",
       "telefone": "(85) 98888-7777", "mensagem": "Levo na sexta!", "anonima": false}'
```

**Histórico** · `curl -H "Authorization: Bearer $TOKEN" $DON/doacoes/minhas`
**Marcar como entregue (EMPRESA)** · `curl -X PATCH -H "Authorization: Bearer $TOKEN_IGREJA" $DON/doacoes/2/entregue`
**Logout** · `curl -X POST -H "Authorization: Bearer $TOKEN" $AUTH/auth/logout` → `204`

### Exemplos de erro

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

**401: token usado depois do logout** → `"Sessão encerrada na Auth API (logout). Faça login novamente"`
**401: token expirado** → `"Token expirado. Faça login novamente na Auth API"`

**403: perfil sem permissão** (DOADOR criando campanha)
```json
{"status":403,"erro":"Forbidden",
 "mensagem":"Perfil DOADOR não tem permissão para este recurso. Perfis permitidos: EMPRESA"}
```

**403: não é o responsável** (EMPRESA editando campanha de outra) → `"Apenas a empresa responsável pela campanha ou um ADMIN pode fazer isso"`
**422: quantidade acima do que falta** → `"Faltam apenas 45 PACOTE de \"Arroz 5 kg\". Ajuste a quantidade"`
**Outros:** `400` dados inválidos · `404` não encontrado · `409` doação já entregue ou cancelada, username repetido · `429` rate limit · `503` Auth API fora do ar.

### Testando a versão online

1. Abra `<url-donations>/status` e `<url-auth>/swagger-ui.html` para "acordar" os serviços (no plano gratuito eles dormem e levam cerca de 1 minuto para subir).
2. Faça o login Digest com `curl` ou Postman em `<url-auth>/auth/login` com um usuário de demonstração.
3. Abra `<url-donations>/swagger-ui.html`, clique em **Authorize**, cole o `access_token` e teste as rotas.

---

## 4. Integração com API externa

A API externa da Donations API é a **Auth API**, criada pelo próprio grupo. São duas requisições diferentes, ambas repassando o JWT do usuário:

| # | Requisição | Quando | Dados usados |
|---|---|---|---|
| 1 | `GET /auth/sessao` | em toda requisição autenticada | se o token ainda vale (detecta logout) |
| 2 | `GET /auth/usuarios/{username}` | ao listar ou detalhar campanhas | e-mail e perfil da instituição responsável |

### Como os dados são combinados

`GET /campanhas/{id}` junta:
- do **donations_db**: campanha, itens pedidos e o progresso de cada item (soma das doações prometidas e entregues);
- da **Auth API**: e-mail e perfil do responsável, para o doador saber com quem falar.

Além disso, cada doação é ligada ao usuário identificado pelo token emitido pela Auth API.

### Falhas e desempenho

- Os dados do responsável ficam em cache por 5 minutos, então listar campanhas não gera uma chamada por campanha toda vez.
- Se a Auth API não responder ao buscar o responsável, a campanha aparece com `"fonte": "Auth API indisponível"` e sem o e-mail.
- Se a Auth API não responder à verificação de sessão, as rotas protegidas devolvem `503` (sem confirmar a sessão, a Donations API não arrisca aceitar um token encerrado).

---

## 5. Deploy

Sugestão gratuita: bancos no **Neon** e as duas APIs no **Render**, ambos com o `Dockerfile` que já está no repositório.

1. **Bancos (Neon):** crie um projeto e, dentro dele, os bancos `auth_db` e `donations_db`. Anote host, usuário e senha.
2. **Segredo:** gere um com `openssl rand -base64 32`. Ele vai nas duas APIs.
3. **Auth API (Render → New → Web Service):** conecte o repositório, *Root Directory* vazio (raiz), runtime **Docker**. Variáveis:
   `DB_URL=jdbc:postgresql://<host-neon>/auth_db?sslmode=require`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`.
4. **Donations API (outro Web Service):** mesmo repositório, *Root Directory* `donations-api`, runtime **Docker**. Variáveis:
   `DB_URL=jdbc:postgresql://<host-neon>/donations_db?sslmode=require`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (o mesmo), `AUTH_API_URL=https://<url-da-auth-api>`.
5. O Render define `PORT` sozinho. Depois do deploy, confira `/status` na Donations API e rode o teste de login acima com as URLs públicas.
6. Coloque os links no topo deste README.

---

## 6. Mensageria (RabbitMQ) e API Usuário

### O que muda para o usuário

O doador **segue** as instituições que quer acompanhar, como o sininho do YouTube. Quando uma delas publica uma campanha, ou manda um aviso avulso pelo `POST /avisos` ("faltam cobertores"), a Donations API publica um evento no RabbitMQ e a API Usuário cria uma **notificação para cada seguidor**, com o que a instituição precisa e o local de entrega.

### Por que um broker (e não uma chamada REST)

A Donations API não precisa saber quem segue a instituição, quantas pessoas são, nem se o serviço de avisos está no ar. Ela só anuncia que **uma campanha foi publicada**.

- **Desacoplamento:** se a Donations API chamasse a API Usuário por REST, publicar uma campanha dependeria dela estar no ar.
- **Tolerância a falhas:** a fila é durável. Se a API Usuário cair, as mensagens esperam na fila e são processadas quando ela voltar.
- **Resposta rápida:** a instituição recebe `201` na hora; avisar os seguidores acontece depois.
- **Extensível:** outro serviço (e-mail, WhatsApp, estatísticas) pode assinar o mesmo evento sem mudar a Donations API.

REST continua onde a resposta é necessária na hora: login, consultas e conferência da sessão.

### Como a mensagem viaja

| Peça | Nome | Quem declara |
|---|---|---|
| Exchange (topic, durável) | `doamais.eventos` | Donations API e API Usuário |
| Routing key | `empresa.{id}.campanha` | Donations API, ao criar uma campanha |
| Routing key | `empresa.{id}.aviso` | Donations API, no `POST /avisos` |
| Fila (durável) | `usuario-api.notificacoes`, ligada com `empresa.#` | API Usuário |
| Fila de erros (dead letter) | `usuario-api.notificacoes.dlq`, via exchange `doamais.eventos.dlx` | API Usuário |

Cada instituição tem o **seu tópico** (`empresa.{id}.*`, com o id numérico, porque o ponto do username quebraria a separação de palavras do topic). Não existe fila por usuário: a API Usuário tem **uma fila** que recebe os eventos de todas as empresas, e quem decide os destinatários é a tabela `inscricoes`. Outro serviço pode assinar só uma empresa (`empresa.2.#`) ou só os avisos (`empresa.*.aviso`) sem mudar a Donations API.

1. `POST /campanhas` salva a campanha. **Depois do commit** (`@TransactionalEventListener(AFTER_COMMIT)`), o `PublicadorEventos` envia o evento em JSON. Se o RabbitMQ estiver fora do ar, a campanha continua criada e o erro vai para o log.
2. `POST /avisos` confere que a campanha citada (opcional) é da própria empresa e publica na hora. Se o RabbitMQ estiver fora do ar, responde `503`, porque o aviso não tem outro lugar onde ficar guardado.
3. A exchange entrega a mensagem à fila `usuario-api.notificacoes`.
4. O `ConsumidorNotificacoes` grava uma linha em `notificacoes` para cada seguidor, num único `INSERT ... SELECT FROM inscricoes`. Uma mensagem que falhar 3 vezes vai para a fila de erros; uma mensagem sem `eventoId`, empresa ou título vai direto para lá.

Conteúdo do evento (`CampanhaPublicadaEvento`):

```json
{
  "eventoId": "2b1f0c9e-6a43-4c4f-9a59-0e5f1f6d8a10",
  "tipo": "campanha.publicada",
  "ocorridoEm": "2026-11-28T15:04:05Z",
  "campanhaId": 5,
  "titulo": "Páscoa solidária",
  "descricao": "Chocolates e alimentos para as crianças do bairro",
  "categoria": "ALIMENTOS",
  "empresaUsername": "igreja.sao.jose",
  "localEntrega": "Igreja São José, Rua das Flores 120, Centro, Fortaleza-CE",
  "horarioEntrega": "Seg a sex, 8h às 17h",
  "itens": [{"nome": "Ovo de Páscoa", "unidade": "UNIDADE", "quantidadeMeta": 100, "observacao": null}]
}
```

O evento também leva `empresaId`. O aviso (`aviso.publicado`) tem o mesmo formato, com `mensagem` no lugar de `descricao` e `campanhaId`/`itens` opcionais:

```json
{"titulo": "Faltam cobertores", "mensagem": "A noite vai ser fria", "campanhaId": 5,
 "itens": [{"nome": "Cobertor", "unidade": "UNIDADE", "quantidadeMeta": 30}]}
```

O `eventoId` é único por mensagem e a tabela `notificacoes` tem `UNIQUE (evento_id, doador_username)` com `ON CONFLICT DO NOTHING`: se a mesma mensagem chegar de novo, ninguém é notificado duas vezes.

### Endpoints da API Usuário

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
| PATCH | `/notificacoes/{id}/lida` | DOADOR (só as próprias; `404` nas dos outros) |
| PATCH | `/notificacoes/lidas` | DOADOR (`{"marcadas": 3}`) |
| GET | `/mensageria/filas` | ADMIN (mensagens aguardando e consumidores de cada fila) |

Inscrições de exemplo: `maria.souza` e `joao.lima` seguem `igreja.sao.jose`; `joao.lima` também segue `escola.esperanca`.

Erros: `404` instituição inexistente, `409` já segue, `422` o usuário não é uma instituição (perfil EMPRESA), `403` empresa vendo seguidores de outra.

### Testando a mensageria

```bash
# Token da igreja (Digest) e criação de uma campanha
TOKEN_IGREJA=$(curl -s --digest -u igreja.sao.jose:Doacao@2026 -X POST $AUTH/auth/login \
        | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')
curl -X POST $DON/campanhas -H "Authorization: Bearer $TOKEN_IGREJA" -H "Content-Type: application/json" \
  -d '{"titulo":"Páscoa solidária","descricao":"Chocolates","categoria":"ALIMENTOS",
       "localEntrega":"Igreja São José, Rua das Flores 120","horarioEntrega":"Seg a sex",
       "itens":[{"nome":"Ovo de Páscoa","unidade":"UNIDADE","quantidadeMeta":100}]}'

# Aviso avulso para os seguidores
curl -X POST $DON/avisos -H "Authorization: Bearer $TOKEN_IGREJA" -H "Content-Type: application/json"   -d '{"titulo":"Faltam cobertores","mensagem":"A noite vai ser fria"}'

# O sininho da maria (que segue a igreja)
TOKEN_MARIA=$(curl -s --digest -u maria.souza:Doacao@2026 -X POST $AUTH/auth/login \
        | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')
curl -H "Authorization: Bearer $TOKEN_MARIA" http://localhost:8083/notificacoes/nao-lidas
curl -H "Authorization: Bearer $TOKEN_MARIA" http://localhost:8083/notificacoes

# Filas (ou no painel do RabbitMQ, aba Queues)
TOKEN_ADMIN=$(curl -s --digest -u admin:Doacao@2026 -X POST $AUTH/auth/login \
        | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')
curl -H "Authorization: Bearer $TOKEN_ADMIN" http://localhost:8083/mensageria/filas
```

### Deploy no Railway

1. **RabbitMQ:** no projeto, *New → Docker Image* `rabbitmq:4-management`, com o nome de serviço `rabbitmq`. Variáveis `RABBITMQ_DEFAULT_USER` e `RABBITMQ_DEFAULT_PASS` (senha forte) e um volume em `/var/lib/rabbitmq`. Para abrir o painel, gere um domínio na porta `15672`.
2. **Donations API:** acrescente
   `RABBITMQ_URL=amqp://${{rabbitmq.RABBITMQ_DEFAULT_USER}}:${{rabbitmq.RABBITMQ_DEFAULT_PASS}}@${{rabbitmq.RAILWAY_PRIVATE_DOMAIN}}:5672`.
3. **Banco da API Usuário:** *New → Database → PostgreSQL*.
4. **API Usuário:** *New → GitHub Repo*, mesmo repositório, *Root Directory* `usuario-api` (usa o `Dockerfile` da pasta). Variáveis: `DB_URL=jdbc:postgresql://<host>:<porta>/<banco>`, `DB_USERNAME`, `DB_PASSWORD` (do Postgres do passo 3), `RABBITMQ_URL` (igual ao passo 2), `AUTH_API_URL=https://auth-api-production-7a68.up.railway.app` e `JWT_SECRET` (o mesmo das outras APIs). Gere um domínio público.
5. Confira `/status` da API Usuário e, logado como admin, `/mensageria/filas`.

---

## Estrutura do repositório

```
auth-digest/
├── src/main/java/.../authdonation      Auth API
│   ├── controller/   AuthController (login, registro), SessaoController (logout, sessão, usuários)
│   ├── service/      DigestService, JwtService, SessaoService, UsuarioService
│   └── dto/  model/  repository/  exception/
├── src/main/resources/db/migration     V1..V8 (perfis, usuários, nonces, tokens revogados, usuários demo)
├── Dockerfile  docker-compose.yml  .env.example
├── donations-api/                      Donations API (lado da instituição)
│   ├── src/main/java/.../donations
│   │   ├── config/       WebConfig (registra o interceptador), OpenApiConfig, RabbitConfig
│   │   ├── controller/   CampanhaController, DoacaoController, UsuarioController
│   │   ├── security/     AutenticacaoInterceptor, JwtValidador, VerificadorSessaoAuthApi, RateLimiter
│   │   ├── integration/  AuthApiClient
│   │   ├── mensageria/   CampanhaPublicadaEvento, PublicadorEventos (publica no RabbitMQ)
│   │   ├── service/      CampanhaService, DoacaoService, ResponsavelService
│   │   └── dto/  model/  repository/  exception/
│   ├── src/main/resources/db/migration V1..V6 (campanhas, itens, doações e dados de exemplo)
│   └── Dockerfile  .env.example
└── usuario-api/                        API Usuário (lado do doador)
    ├── src/main/java/.../usuarios
    │   ├── controller/   InscricaoController, MensageriaController, UsuarioController
    │   ├── mensageria/   RabbitConfig (exchange, fila, fila de erros), DeclaracaoFilas, CampanhaPublicadaEvento
    │   ├── security/     mesmo interceptador e validação de JWT da Donations API
    │   ├── service/      InscricaoService
    │   └── dto/  model/  repository/  exception/  integration/
    ├── src/main/resources/db/migration V1..V2 (inscrições e dados de exemplo)
    └── Dockerfile  .env.example
```

## Equipe

| Integrante 
|---|---|
| Luis Eduardo | 
| Thiago Mattos | 
