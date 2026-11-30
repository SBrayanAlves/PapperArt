# 🧩 Modelo do Sistema
← [README](../README.md) · [Visão do projeto](visao.md) · [Regras de negócio](regras-de-negocio.md)

> Atualizado em 30/11, igual ao código. A primeira versão foi a do checkpoint de 11/11.

## 📐 Diagrama de classes

```mermaid
classDiagram
    class Usuario {
        <<abstract>>
        -int id
        -String nome
        -String email
        -String senhaHash
        +definirSenha(String senha)
        +conferirSenha(String senha) boolean
        +autenticar(String senha)
        #podeEntrar() boolean
        +podeGerenciarLoja() boolean*
    }

    class Cliente {
        -String cpf
        -LocalDate dataNascimento
        -String telefone
        +setCpf(String cpf)
        +getCpfMascarado() String
        +getIdade() int
    }

    class Funcionario {
        -String cargo
        -boolean ativo
        +desativar()
        +ativar()
    }

    class Produto {
        -int id
        -String nome
        -String descricao
        -BigDecimal preco
        -int estoque
        -Categoria categoria
        +setPreco(BigDecimal preco)
        +setEstoque(int estoque)
        +baixarEstoque(int quantidade)
    }

    class Categoria {
        <<enumeration>>
        ESCOLAR
        ESCRITORIO
        ARTE
        PRESENTES
        OUTROS
    }

    class Precificavel {
        <<interface>>
        +calcularTotal() BigDecimal
    }

    class Pedido {
        -int id
        -Cliente cliente
        -LocalDateTime data
        -StatusPedido status
        -List~ItemPedido~ itens
        -List~Pagamento~ pagamentos
        +adicionarItem(Produto produto, int quantidade)
        +alterarQuantidade(Produto produto, int quantidade)
        +removerItem(Produto produto)
        +adicionarPagamento(Pagamento pagamento)
        +removerPagamento(Pagamento pagamento)
        +finalizar()
        +entregar()
        +cancelar()
        +podeSerExcluido() boolean
        +calcularTotalPago() BigDecimal
        +calcularFaltaPagar() BigDecimal
        +calcularTotal() BigDecimal
    }

    class StatusPedido {
        <<enumeration>>
        ABERTO
        PAGO
        ENTREGUE
        CANCELADO
    }

    class ItemPedido {
        -int id
        -Produto produto
        -int quantidade
        -BigDecimal precoUnitario
        +calcularTotal() BigDecimal
    }

    class Pagamento {
        <<abstract>>
        -int id
        -BigDecimal valor
        -LocalDateTime data
        +validar()*
        +getDescricao() String*
    }

    class PagamentoPix

    class PagamentoCartao {
        -TipoCartao tipo
        -int parcelas
    }

    class TipoCartao {
        <<enumeration>>
        CREDITO
        DEBITO
    }

    class PagamentoDinheiro {
        -BigDecimal valorRecebido
        +calcularTroco() BigDecimal
    }

    Usuario <|-- Cliente
    Usuario <|-- Funcionario
    Pedido "0..*" --> "1" Cliente : feito por
    Pedido "1" *-- "0..*" ItemPedido : itens
    Pedido "1" *-- "0..*" Pagamento : pagamentos
    ItemPedido "0..*" --> "1" Produto
    Produto --> Categoria
    Pedido --> StatusPedido
    PagamentoCartao --> TipoCartao
    Pagamento <|-- PagamentoPix
    Pagamento <|-- PagamentoCartao
    Pagamento <|-- PagamentoDinheiro
    Precificavel <|.. Pedido
    Precificavel <|.. ItemPedido
```

**Exceções** (pacote `exception`):
- `EstoqueInsuficienteException`: pedir mais unidades do que tem em estoque
- `PagamentoInvalidoException`: pagamento que quebra a própria regra (ex: débito parcelado, dinheiro que não cobre o valor)
- `LoginInvalidoException`: e-mail ou senha errados, ou funcionário desativado
- `BancoDeDadosException`: problema no banco (fora do ar, e-mail repetido, registro ligado a um pedido). Não é regra de negócio: é o erro técnico do banco traduzido numa mensagem que o usuário entende

> Entrada inválida (preço negativo, e-mail sem @, CPF errado) usa a `IllegalArgumentException` do próprio Java. As exceções personalizadas ficam pras **regras de negócio**.

**Segurança** (pacote `seguranca`):
- `HashSenha` gera e confere o hash das senhas com PBKDF2, que já vem no Java
- `Autenticacao` faz o login das 2 áreas. Quando o e-mail não existe, ela confere a senha contra um hash falso mesmo assim: o login demora o mesmo tempo nos dois casos, e ninguém descobre quais e-mails têm conta medindo a resposta

## 🔐 Login e áreas do sistema
| Área | Quem entra | O que faz |
|---|---|---|
| **Compras** | Cliente | Vê a vitrine (banners e produtos), monta o carrinho (o pedido `ABERTO`) e paga |
| **Gestão** | Funcionário ativo | Acompanha os pedidos (entregar, cancelar, excluir) e cadastra produtos, clientes e funcionários |

- Na tela de login, a pessoa escolhe **"Sou cliente"** ou **"Sou da loja"**, e cada área procura o e-mail **só na tabela dela**: uma conta de cliente nunca entra na gestão.
- Cliente e funcionário ficam em **tabelas separadas**: uma conta de cliente nunca vira conta de funcionário.
- O que cada usuário pode fazer vem do **tipo** dele (`podeGerenciarLoja()`), e não de um campo de permissão que alguém poderia alterar.

## 🏗️ As camadas do sistema
A tela só conversa com o `model` e com o `dao`. **Ela não tem regra de negócio nem SQL.**

```mermaid
flowchart LR
    view["view<br/>telas Swing"] --> model["model<br/>regras de negócio"]
    view --> dao["dao<br/>todo o SQL"]
    view --> seguranca["seguranca<br/>login"]
    seguranca --> dao
    dao --> model
    dao --> banco[("PostgreSQL")]
```

### Acesso a dados (pacote `dao`)
```mermaid
classDiagram
    class Dao~T~ {
        <<interface>>
        +inserir(T objeto)
        +listar() List~T~
        +buscarPorId(int id) T
        +alterar(T objeto)
        +excluir(int id)
    }
    class Conexao {
        +abrir() Connection$
    }
    class PedidoDAO {
        +salvarFinalizacao(Pedido pedido)
        +buscarAbertoDoCliente(int clienteId) Pedido
        +listarResumo() List~PedidoResumo~
        +listarResumoDoCliente(int clienteId) List~PedidoResumo~
    }
    class ClienteDAO {
        +buscarPorEmail(String email) Cliente
    }
    class FuncionarioDAO {
        +buscarPorEmail(String email) Funcionario
    }
    Dao <|.. ProdutoDAO
    Dao <|.. ClienteDAO
    Dao <|.. FuncionarioDAO
    Dao <|.. PedidoDAO
    PedidoDAO --> ItemPedidoDAO
    PedidoDAO --> PagamentoDAO
```

- **`Conexao`** lê o `config.properties` e abre a conexão.
- **`Dao<T>`** é o contrato do CRUD. As 4 classes que o implementam têm todo o SQL, sempre com `PreparedStatement`: o que o usuário digita nunca vira código SQL (proteção contra *SQL Injection*).
- **`ItemPedidoDAO` e `PagamentoDAO` não são públicos:** item e pagamento só existem dentro do pedido (composição), então só o `PedidoDAO` mexe neles, sempre dentro de uma transação.
- **Transação (`commit`/`rollback`):** `PedidoDAO.salvarFinalizacao()` muda o pedido pra `PAGO` e baixa o estoque dos produtos. Se faltar estoque em qualquer item, o `rollback` desfaz também a mudança do pedido.
- **JOIN:** `PedidoDAO.listarResumo()` junta `pedido`, `cliente` e `item_pedido` pra mostrar o nome do cliente e o total de cada pedido. Aparece na aba Pedidos da gestão e nos "Meus pedidos" do cliente.
- **RN16 também no banco:** o `DELETE` do pedido só apaga se ele estiver `ABERTO` ou `CANCELADO`.

### Telas (pacote `view`)
```mermaid
classDiagram
    class PainelCadastro~T~ {
        <<abstract>>
        #montarObjeto() T*
        #preencherCampos(T objeto)*
        #valorDaColuna(T objeto, int coluna) Object*
        +carregar()
    }
    PainelCadastro <|-- PainelProdutos
    PainelCadastro <|-- PainelClientes
    PainelCadastro <|-- PainelFuncionarios
    TelaLogin --> TelaLoja : cliente
    TelaLogin --> TelaGestao : funcionário
    TelaLoja *-- PainelBanner
    TelaLoja *-- CartaoProduto
    TelaLoja --> DialogoPagamento : finalizar compra
    TelaGestao *-- PainelPedidos
    TelaGestao *-- PainelProdutos
    TelaGestao *-- PainelClientes
    TelaGestao *-- PainelFuncionarios
```

- **Área de compras (`TelaLoja`):** o carrossel de banners (`PainelBanner`), a vitrine de produtos (`CartaoProduto`) e o carrinho, que é o pedido `ABERTO` do cliente, **salvo no banco a cada mudança**. O `DialogoPagamento` recebe um ou mais pagamentos e, ao confirmar, chama `pedido.finalizar()` (as regras) e `PedidoDAO.salvarFinalizacao()` (a transação).
- **Área de gestão (`TelaGestao`):** os pedidos (`PainelPedidos`) e os 3 cadastros.
- **`PainelCadastro<T>` é abstrata:** a tela comum aos 3 cadastros (formulário, lista, busca, Salvar, Novo e Excluir) fica nela, e cada filha diz só os campos e as colunas.
- **`Estilo`** reúne as cores da paleta da loja, as fontes e os componentes prontos; **`Formato`** converte o que a pessoa digita (dinheiro, data e telefone).

## 🗄️ Modelo do banco

```mermaid
erDiagram
    CLIENTE ||--o{ PEDIDO : "faz"
    PEDIDO ||--o{ ITEM_PEDIDO : "contém"
    PRODUTO ||--o{ ITEM_PEDIDO : "aparece em"
    PEDIDO ||--o{ PAGAMENTO : "recebe"

    CLIENTE {
        int id PK
        varchar nome
        varchar email UK
        varchar senha_hash
        char cpf UK
        date data_nascimento
        varchar telefone
    }
    FUNCIONARIO {
        int id PK
        varchar nome
        varchar email UK
        varchar senha_hash
        varchar cargo
        boolean ativo
    }
    PRODUTO {
        int id PK
        varchar nome
        text descricao
        numeric preco
        int estoque
        varchar categoria
    }
    PEDIDO {
        int id PK
        int cliente_id FK
        timestamp data
        varchar status
    }
    ITEM_PEDIDO {
        int id PK
        int pedido_id FK
        int produto_id FK
        int quantidade
        numeric preco_unitario
    }
    PAGAMENTO {
        int id PK
        int pedido_id FK
        varchar tipo
        numeric valor
        timestamp data
        varchar tipo_cartao
        int parcelas
        numeric valor_recebido
    }
```

- **Os 3 tipos de pagamento ficam numa tabela só**, com a coluna `tipo` (`PIX`, `CARTAO`, `DINHEIRO`). As colunas que não servem pra um tipo ficam vazias. É a forma mais simples de guardar uma hierarquia no banco quando os tipos são consultados juntos.
- **Já os usuários ficam em 2 tabelas** (`cliente` e `funcionario`), mesmo sendo uma herança no Java: são contas que nunca podem se misturar.
- `item_pedido` não aceita o mesmo produto duas vezes no mesmo pedido (`UNIQUE (pedido_id, produto_id)`): adicionar de novo aumenta a quantidade.

## 📏 Regras de negócio
As regras (RN01 a RN16) estão em [regras-de-negocio.md](regras-de-negocio.md). No código, os comentários usam os mesmos códigos.

O banco também garante parte delas: `UNIQUE` no e-mail e no CPF (RN02, RN11), um índice que só permite 1 pedido `ABERTO` por cliente (RN03) e `CHECK` em preço, estoque, quantidade, telefone, CPF e pagamentos.

### 🔄 Vida de um pedido, no código
```
ABERTO (carrinho) ──finalizar()──▶ PAGO ──entregar()──▶ ENTREGUE
      └──cancelar()──▶ CANCELADO

Só pedido ABERTO ou CANCELADO pode ser excluído (RN16): podeSerExcluido()
```

## 🎓 Conceitos de POO (pra tabela do artigo)

| Conceito | Onde | Por quê |
|---|---|---|
| Encapsulamento | Atributos `private`; `setPreco`, `setEstoque`, `setEmail` e `setCpf` validam; `precoUnitario` **não tem setter**; a senha **nunca é guardada**, só o `senhaHash` | Os objetos nunca ficam em estado inválido, e o pedido antigo não muda se o preço mudar |
| Herança | `Usuario` → `Cliente` e `Funcionario`; `Pagamento` → `PagamentoPix`, `PagamentoCartao` e `PagamentoDinheiro` | Cada um **é um** usuário (ou pagamento), com o seu próprio comportamento |
| Classe abstrata | `Usuario` e `Pagamento`; nas telas, `PainelCadastro` | Não existe "usuário genérico" nem "pagamento genérico" |
| Polimorfismo | `Pedido.finalizar()` chama `validar()` em cada item da `List<Pagamento>`; nas telas, o `salvar()` do `PainelCadastro` chama `montarObjeto()`, e roda a versão de cada filha | Cada tipo responde do seu jeito |
| Interface | `Precificavel`, em `Pedido` e `ItemPedido`; `Dao<T>`, nos 4 DAOs | Classes diferentes cumprem o mesmo contrato |
| Composição | `Pedido` ◆ `ItemPedido` e `Pedido` ◆ `Pagamento` | Item e pagamento não existem sem o pedido |
| Exceção personalizada | `EstoqueInsuficienteException`, `PagamentoInvalidoException` e `LoginInvalidoException` (regras de negócio); `BancoDeDadosException` (erros do banco) | Mostradas na tela, sem fechar o sistema |

### Por que o modelo é assim
- **`Produto` não tem subclasses:** caneta e caderno se comportam igual no sistema; só os dados mudam. Herança é pra quando o **comportamento** muda, então a diferença virou o atributo `categoria`.
- **Crédito e débito são atributo, não classe:** pela mesma regra, só muda o número de parcelas.
- **Não tem classe `Carrinho`:** o carrinho é o pedido `ABERTO` (RN03). Uma classe separada repetiria `Pedido` e `ItemPedido`.
- **A permissão vem do tipo do usuário**, não de um atributo: um cliente não vira funcionário mudando um campo.
- **Senha com hash, não criptografia:** criptografia pode ser desfeita com a chave; hash não volta. O PBKDF2 usa salt e 600 mil repetições, pra deixar ataques de força bruta lentos.
- **Dinheiro em `BigDecimal`, não `double`:** `double` erra centavos (`0.1 + 0.2` dá `0.30000000000000004`).
