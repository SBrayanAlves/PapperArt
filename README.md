# 🎨 Paper Art

Sistema desktop da **Paper Art**, uma papelaria, com duas áreas:
- **Compras**, pro **cliente**: a vitrine com os banners da loja, o carrinho e o pagamento (Pix, cartão ou dinheiro)
- **Gestão**, pra quem **trabalha na loja**: os pedidos e os cadastros de produtos, clientes e funcionários

Projeto N2 de **Programação Orientada a Objetos** (UniEuro, prof. Aldo Henrique).

📄 [Visão do projeto](docs/visao.md) · 📏 [Regras de negócio](docs/regras-de-negocio.md) · 🧩 [Modelo: diagramas, camadas e banco](docs/modelo.md) · 🎨 [Design](Design/README.md)

## 👥 Integrantes
| Nome | Responsável por |
|---|---|
| Sebastião Brayan de Araújo Alves | Código |
| Brittany Morgana de Souza Marques | Documentação e design das telas |

## 🛠️ Tecnologias
- **Java 17+** e **Maven**
- **Swing** (as telas)
- **PostgreSQL**, acessado via **JDBC**
- **JUnit 5** (testes)

## ▶️ Como executar

### 1. O que precisa estar instalado
- **Java 17** ou mais novo
- **PostgreSQL** (com o pgAdmin)
- **IntelliJ IDEA** (já vem com o Maven, que baixa o driver do PostgreSQL sozinho)

### 2. Criar o banco
1. No pgAdmin, crie um banco vazio chamado **`papperart`** (*Databases → Create → Database*)
2. Clique no banco → **Query Tool** → abra o arquivo **`banco.sql`** → execute (▶)

O script cria as 6 tabelas e os dados de exemplo. Pode rodar de novo quando quiser: ele apaga as tabelas e recria tudo do zero.

### 3. Configurar a conexão
1. Copie o `config.exemplo.properties` com o nome **`config.properties`**, na mesma pasta
2. Preencha com os dados do seu PostgreSQL:
   ```properties
   db.url=jdbc:postgresql://localhost:5432/papperart
   db.usuario=postgres
   db.senha=SUA_SENHA
   ```

> 🔒 O `config.properties` está no `.gitignore`: **a senha do banco nunca vai pro Git**.

### 4. Rodar
1. No IntelliJ: **Open** → escolha a pasta do projeto. Se aparecer o aviso do Maven, clique em **Load**
2. Abra `src/main/java/br/com/papperart/app/Main.java` e clique no ▶ verde
3. Entre com uma conta de demonstração (abaixo)

### 🔑 Contas de demonstração
Criadas pelo `banco.sql`, só existem no banco local.

| Conta | Entre como | E-mail | Senha | Pra testar |
|---|---|---|---|---|
| Cliente | **Sou cliente** | `ana.souza@email.com` | `Cliente123` | A loja. A Ana já tem um **carrinho** com folhas que ela separou (RN03) |
| Gerente | **Sou da loja** | `admin@paperart.com` | `Admin1234` | A área de gestão completa |
| Ex-atendente | **Sou da loja** | `atendente@paperart.com` | `Admin1234` | Funcionária **desativada**: o login é barrado (RN14) |

### 🩺 Se der erro
| Mensagem | O que conferir |
|---|---|
| *Não foi possível conectar ao banco de dados* | O PostgreSQL está ligado? A porta e o **nome do banco** no `config.properties` estão certos? (No PostgreSQL, maiúscula faz diferença: `papperart` ≠ `PapperArt`) |
| *Arquivo config.properties não encontrado* | O arquivo precisa estar na **pasta do projeto**, ao lado do `pom.xml` |
| *Erro no banco de dados ao buscar...* | O banco pode estar com uma versão antiga das tabelas: rode o `banco.sql` de novo |

## 📂 Organização
O código é dividido em **camadas**. A tela só conversa com o `model` e com o `dao`: ela não tem regra de negócio nem SQL.

| Pacote / pasta | Camada | O que tem |
|---|---|---|
| `model` | Regras de negócio | As classes da loja: herança, classe abstrata, interface e composição |
| `exception` | Regras de negócio | As exceções personalizadas |
| `dao` | Acesso a dados | A conexão e o CRUD das 6 tabelas, com `PreparedStatement` e transação (**todo o SQL fica aqui**) |
| `seguranca` | Segurança | O hash das senhas (PBKDF2) e o login |
| `view` | Apresentação | As telas Swing, com a paleta da loja |
| `app` | — | O `Main`, que abre o sistema |
| `src/main/resources` | — | O logo |
| `docs/` | — | A documentação |
| `Design/` | — | A identidade visual da loja (paleta, banners e telas da loja virtual) |
| `banco.sql` | — | A criação do banco e os dados de exemplo |

## 📌 Andamento
- [x] **Checkpoint (11/11):** diagrama de classes, classes de domínio com herança, `banco.sql` e commits dos integrantes
- [x] Camada de acesso a dados: conexão e CRUD das 6 tabelas, com transação e JOIN
- [x] Login das 2 áreas
- [x] Gestão: cadastros de produtos, clientes e funcionários
- [x] Compras: vitrine, carrinho e pagamento, com a finalização numa transação
- [x] Gestão: pedidos (lista com JOIN, entregar, cancelar e excluir)
- [ ] **Entrega e apresentação (02/12)**

## 🤖 Uso de IA
O projeto foi desenvolvido com apoio do **Claude** (Anthropic): na documentação, na modelagem, nas classes de domínio, no `banco.sql`, na camada de acesso a dados, nas telas e nos testes. Os integrantes revisaram e testaram o código e tomaram as decisões do projeto. O detalhamento fica na declaração de uso de IA do artigo.
