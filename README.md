# 🎨 Paper Art

Sistema desktop da **Paper Art**, uma papelaria, com duas áreas:
- **Compras**, pro **cliente**: a vitrine com os banners da loja, o carrinho e o pagamento (Pix, cartão ou dinheiro)
- **Gestão**, pra quem **trabalha na loja**: os pedidos e os cadastros de produtos, clientes e funcionários (este, só o gerente)

Projeto N2 de **Programação Orientada a Objetos** (UniEuro, prof. Aldo Henrique).

📄 [Visão do projeto](docs/visao.md) · 📏 [Regras de negócio](docs/regras-de-negocio.md) · 🧩 [Modelo: diagramas, camadas e banco](docs/modelo.md) · 🎨 [Design](Design/README.md)

## 👥 Integrantes
| Nome | Responsável por |
|---|---|
| Sebastião Brayan de Araújo Alves | Código |
| Brittany Morgana de Souza Marques | Documentação e design das telas |

## 🛠️ Tecnologias
- **Java 17+** e **Maven**
- **Swing** (as telas), com o **FlatLaf** (só a aparência: botões, campos e barras modernos)
- **PostgreSQL**, acessado via **JDBC**
- **JUnit 5** (testes)

## ▶️ Como executar

### 1. O que precisa estar instalado
- **Java 17** ou mais novo
- **PostgreSQL** (com o pgAdmin)
- **IntelliJ IDEA** (já vem com o Maven, que baixa sozinho o driver do PostgreSQL e o FlatLaf)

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
| Gerente | **Sou da loja** | `admin@paperart.com` | `Admin1234` | A área de gestão completa, com a seção **Funcionários** |
| Atendente | **Sou da loja** | `atendente@paperart.com` | `Admin1234` | Pedidos, produtos e clientes. **Não vê** a seção Funcionários (RN17) |
| Ex-atendente | **Sou da loja** | `ex.atendente@paperart.com` | `Admin1234` | Funcionária **desativada**: o login é barrado (RN14) |

### 🩺 Se der erro
| Mensagem | O que conferir |
|---|---|
| *Não foi possível conectar ao banco de dados* | O PostgreSQL está ligado? A porta e o **nome do banco** no `config.properties` estão certos? (No PostgreSQL, maiúscula faz diferença: `papperart` ≠ `PapperArt`) |
| *Arquivo config.properties não encontrado* | O arquivo precisa estar na **pasta do projeto**, ao lado do `pom.xml` |
| *Erro no banco de dados ao buscar...* | O banco pode estar com uma versão antiga das tabelas: rode o `banco.sql` de novo |
| *package com.formdev.flatlaf does not exist* (ao compilar) | O Maven ainda não baixou o FlatLaf: na aba **Maven** do IntelliJ, clique em **Reload All Maven Projects** (as setinhas em círculo) |

## 📂 Organização
O código é dividido em **camadas**. A tela só conversa com o `model` e com o `dao`: ela não tem regra de negócio nem SQL.

| Pacote / pasta | Camada | O que tem |
|---|---|---|
| `model` | Regras de negócio | As classes da loja: herança, classe abstrata, interface e composição |
| `exception` | Regras de negócio | As exceções personalizadas |
| `dao` | Acesso a dados | A conexão e o CRUD das 6 tabelas, com `PreparedStatement` e transação (**todo o SQL fica aqui**) |
| `seguranca` | Segurança | O hash das senhas (PBKDF2), o login e as permissões dos perfis (RN17) |
| `view` | Apresentação | As telas Swing, com a paleta da loja (FlatLaf) e as máscaras de digitação |
| `app` | — | O `Main`, que abre o sistema |
| `src/main/resources` | — | O logo e os banners |
| `docs/` | — | A documentação |
| `Design/` | — | A identidade visual da loja (paleta, banners e telas da loja virtual) |
| `banco.sql` | — | A criação do banco e os dados de exemplo |

## 🔒 Segurança
- **Senhas:** o sistema guarda só o hash (PBKDF2 com salt, 600 mil repetições), nunca a senha
- **Login:** a mensagem de erro é sempre a mesma e demora o mesmo tempo, pra não revelar quem tem conta
- **Perfis (RN17):** o atendente não mexe em funcionários. A permissão é conferida no banco a cada operação, e não só escondendo a tela. *Essa falha foi achada num teste manual nosso (OWASP A01: Broken Access Control) e corrigida*
- **SQL Injection:** todo SQL usa `PreparedStatement`. Testado com 8 ataques no login, nos cadastros e nas buscas: nenhum passou
- **Entradas:** cada campo só aceita o que faz sentido (máscaras), e as regras continuam conferidas no model e no banco

## 📌 Andamento
- [x] **Checkpoint (11/11):** diagrama de classes, classes de domínio com herança, `banco.sql` e commits dos integrantes
- [x] Camada de acesso a dados: conexão e CRUD das 6 tabelas, com transação e JOIN
- [x] Login das 2 áreas
- [x] Gestão: cadastros de produtos, clientes e funcionários
- [x] Compras: vitrine, carrinho e pagamento, com a finalização numa transação
- [x] Gestão: pedidos (lista com JOIN, entregar, cancelar e excluir)
- [x] Revisão depois dos testes manuais: perfis Gerente e Atendente (RN17), máscaras nos campos, teste de SQL Injection e o visual novo (FlatLaf, carrinho em gaveta)
- [ ] **Entrega e apresentação (02/12)**

## 🤖 Uso de IA
O projeto foi desenvolvido com apoio do **Claude** (Anthropic): na documentação, na modelagem, nas classes de domínio, no `banco.sql`, na camada de acesso a dados, nas telas, nas correções de segurança e nos testes. Os integrantes revisaram e testaram o código e tomaram as decisões do projeto; a falha de controle de acesso corrigida na RN17 foi encontrada num teste manual dos integrantes. O detalhamento fica na declaração de uso de IA do artigo.
