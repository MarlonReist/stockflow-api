# StockFlow API

**Backend do StockFlow, sistema de gestão de estoque e ordens de serviço para empresas de telecomunicações.** Uma ordem aberta no painel web pode ser atendida pelo técnico no Android e voltar para conferência administrativa com os materiais, as evidências e os responsáveis registrados.

Projeto de conclusão do Bacharelado em Sistemas de Informação da Faculdade de Apucarana (FAP), 2026. Desenvolvido por [Marlon Milton dos Reis](https://github.com/MarlonReist).

**Repositórios** · **API** · [Frontend web](https://github.com/MarlonReist/stockflow-frontend) · [Aplicativo Android](https://github.com/MarlonReist/stockflow-android)

## O que a API resolve

- **Estoque por almoxarifado.** Registra compras, entradas, saídas, transferências, conferências, ajustes e histórico de movimentações. Uma divergência na contagem vira informação para conferência e ajuste do saldo.
- **Ordens de serviço (OS).** Centraliza abertura, agendamento, início, conclusão técnica e finalização administrativa, com materiais consumidos, ajudante, observação e anexos.
- **Roteador principal do cliente.** Valida modelo e propriedade na conclusão técnica e registra o histórico de alterações com responsável e ordem de origem quando aplicável. O consumo de material é registrado nos itens da OS.
- **Cadastros e acesso.** Valida CPF e CNPJ no cadastro e na edição, oferece consultas de CNPJ e endereço para apoiar o preenchimento e controla permissões pelos perfis `ADMIN`, `USUARIO` e `TECNICO`.
- **Acompanhamento.** Fornece indicadores, relatórios de estoque e atendimento, além de PDFs de ordens e relatórios. Convites e recuperação de senha usam SMTP.

## Arquitetura

```mermaid
flowchart LR
    WEB["Navegador · React"] --> NGINX["Nginx · frontend e proxy /api/"]
    NGINX --> API["API REST · Spring Boot"]
    APP["App Android · Kotlin"] --> API
    API --> DB[("MySQL")]
    API --> FILES["Volume de anexos"]
    API --> MAIL["Servidor SMTP"]
    API --> EXT["BrasilAPI · ViaCEP · IBGE"]
```

No backend, os **controladores** recebem as requisições e usam **DTOs** para definir os dados de entrada e saída. Os **serviços** concentram regras de negócio. Os **repositórios** fazem a persistência com Spring Data JPA e Hibernate. O Spring Security verifica o **JWT**, o token enviado nas chamadas autenticadas, e aplica as permissões de cada perfil. As senhas são armazenadas como hashes BCrypt.

**Tecnologias** · Java 25 · Spring Boot 4.0.3 · Spring Security · Spring Data JPA · MySQL 8.0 · OpenPDF · Maven Wrapper · Docker Compose. Versões e dependências no [pom.xml](pom.xml).

## Executar localmente

### 1. Clonar os repositórios

Com Docker e Docker Compose disponíveis, clone os repositórios na mesma pasta. O Compose procura o frontend no diretório vizinho `stockflow-front`.

```bash
git clone https://github.com/MarlonReist/stockflow-api.git
git clone https://github.com/MarlonReist/stockflow-frontend.git stockflow-front
cd stockflow-api
```

### 2. Configurar o ambiente

Crie um `.env` local ao lado de [docker-compose.yml](docker-compose.yml). Substitua os valores de exemplo por uma senha local e um segredo aleatório com pelo menos 32 bytes. Mantenha o nome do banco como `stockflow`, conforme o [JDBC configurado na aplicação](src/main/resources/application.properties).

```dotenv
MYSQL_DATABASE=stockflow
MYSQL_ROOT_PASSWORD=troque-por-uma-senha-local
MYSQL_USER=root
MYSQL_PASSWORD=troque-por-uma-senha-local
JWT_SECRET=troque-por-um-segredo-aleatorio-de-pelo-menos-32-bytes
JWT_EXPIRATION_MS=86400000
FRONTEND_URL=http://localhost:5173
MAIL_USERNAME=
MAIL_PASSWORD=
```

Com `MYSQL_USER=root`, use a mesma senha em `MYSQL_ROOT_PASSWORD` e `MYSQL_PASSWORD`. Para testar convites ou recuperação de senha, configure credenciais SMTP e um remetente autorizado no ambiente local.

### 3. Subir o ambiente

```bash
docker compose up -d mysql
docker compose exec mysql mysql --protocol=TCP -h 127.0.0.1 -u root -p -e "SELECT 1"
docker compose up -d --build backend frontend
docker compose ps
```

Execute o segundo comando quando o MySQL estiver aceitando conexões. No primeiro uso, o banco pode demorar a inicializar. O painel fica em [localhost:5173](http://localhost:5173), a API direta em `http://localhost:8080` e o MySQL fica acessível no host pela porta `3307`. Use `docker compose logs -f backend` para acompanhar a inicialização e `docker compose stop` para parar os serviços preservando os dados.

### 4. Preparar o primeiro acesso

Para um banco local novo, crie uma conta administrativa após o backend criar o esquema. O login exige uma conta ativa e uma senha armazenada em BCrypt.

```bash
docker run --rm -it httpd:2.4-alpine htpasswd -nBC 12 admin
docker compose exec mysql mysql -u root -p stockflow
```

O primeiro comando pede uma senha de teste. Copie o trecho da saída após `admin:` e use-o no lugar de `COLE_O_HASH_BCRYPT` na instrução SQL.

```sql
INSERT INTO usuario (nome, login, senha, perfil, status)
VALUES ('Admin local', 'admin', 'COLE_O_HASH_BCRYPT', 'ADMIN', 'ATIVO');
```

Entre no painel com `admin` e a senha escolhida.

<details>
<summary>Preparar uma conta técnica para testar o Android</summary>

Cadastre um colaborador pelo painel. Com SMTP configurado, convide na tela **Acessos** uma conta com perfil `TECNICO` vinculada a esse colaborador e ative-a pelo e-mail.

Para um teste local sem SMTP, consulte o ID do colaborador de demonstração no cliente SQL. Gere outro hash com `docker run --rm -it httpd:2.4-alpine htpasswd -nBC 12 tecnico`. No exemplo abaixo, troque `1` pelo ID do colaborador e substitua o valor do hash.

```sql
SELECT id, nome FROM colaborador;

INSERT INTO usuario (nome, login, senha, perfil, status, colaborador_id)
VALUES ('Técnico local', 'tecnico', 'COLE_O_HASH_BCRYPT', 'TECNICO', 'ATIVO', 1);
```

Atribua uma OS ao colaborador pelo painel. Entre no Android com o login técnico e a senha definida para essa conta.

</details>

## Rotas para explorar

Os caminhos abaixo são relativos à API direta. No Docker Compose, o navegador envia as mesmas chamadas com o prefixo `/api`, que é removido pelo Nginx. Após `POST /auth/login`, envie o valor de `token` no cabeçalho `Authorization: Bearer <token>` das rotas autenticadas.

| Operação | Rota |
| --- | --- |
| Entrar com as chaves JSON `login` e `senha` | `POST /auth/login` |
| Consultar saldos | `GET /estoques` |
| Criar uma conferência de estoque | `POST /conferencias-estoque` |
| Agendar uma OS | `PATCH /os/{id}/agendar` |
| Listar as ordens do técnico autenticado | `GET /tecnico/minhas-os` |
| Concluir o atendimento no aplicativo | `PATCH /tecnico/os/{id}/concluir-atendimento` |
| Finalizar a OS na operação administrativa | `PATCH /os/{id}/finalizar` |

## Testes e integração contínua

Com o JDK 25, execute `./mvnw test` no Linux/macOS ou `.\mvnw.cmd test` no Windows. A suíte usa JUnit 5, Mockito e H2 nos cenários integrados com banco. O [workflow do GitHub Actions](.github/workflows/ci.yml) executa a suíte e a análise estática com Semgrep na branch `main`.

Na validação complementar da pré-banca de **01/12/2026**, foram aprovados os **118 testes de backend** e os **25 de frontend**, totalizando **143 de 143** naquela execução. Entre os cenários verificados estão conferência de estoque, agendamento de OS, conclusão com roteador e validação de CPF/CNPJ.

## Por onde ler o código

| O que você quer ver | Código |
| --- | --- |
| Contagem, divergências e finalização da conferência | [ConferenciaEstoqueService](src/main/java/com/marlondev/stockflow/services/ConferenciaEstoqueService.java) |
| Estados, agenda e conclusão de uma ordem | [OrdemDeServicoService](src/main/java/com/marlondev/stockflow/services/OrdemDeServicoService.java) |
| Atualização e histórico do roteador principal | [RoteadorPrincipalService](src/main/java/com/marlondev/stockflow/services/RoteadorPrincipalService.java) |
| Regras de acesso por rota | [SecurityConfig](src/main/java/com/marlondev/stockflow/config/SecurityConfig.java) |
| Cenários automatizados | [Suíte de testes](src/test/java/com/marlondev/stockflow) |
