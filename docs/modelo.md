# 🧩 Modelo do Sistema
← [README](../README.md) · [Visão do projeto](visao.md) · [Regras de negócio](regras-de-negocio.md)

> Atualizado em 30/11 (noite), igual ao código: perfis de acesso (RN17), máscaras de digitação e o visual novo. A primeira versão foi a do checkpoint de 11/11.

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
        -Perfil perfil
        -boolean ativo
        +podeGerenciarFuncionarios() boolean
        +desativar()
        +ativar()
    }

    class Perfil {
        <<enumeration>>
        GERENTE
        ATENDENTE
        -String nome
        +podeGerenciarFuncionarios() boolean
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
    Funcionario --> Perfil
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
- `AcessoNegadoException`: alguém tentou fazer o que o perfil dele não permite (RN17), ex: um atendente desativando a gerente. **É a única que estende `RuntimeException`**: numa tela certa ela nunca acontece (o atendente nem vê a seção Funcionários). Se acontecer, é erro de programação ou alguém burlando a tela, como a `SecurityException` do próprio Java

> Entrada inválida (preço negativo, e-mail sem @, CPF errado) usa a `IllegalArgumentException` do próprio Java. As exceções personalizadas ficam pras **regras de negócio**.

**Segurança** (pacote `seguranca`):
- `HashSenha` gera e confere o hash das senhas com PBKDF2, que já vem no Java
- `Autenticacao` faz o login das 2 áreas. Quando o e-mail não existe, ela confere a senha contra um hash falso mesmo assim: o login demora o mesmo tempo nos dois casos, e ninguém descobre quais e-mails têm conta medindo a resposta
- `FuncionarioDAOProtegido` faz a **autorização** do cadastro de funcionários (RN17): implementa a mesma interface `Dao` e, antes de cada operação, confere **no banco** se quem está logado é gerente ativo. Não tem SQL: depois de conferir, repassa pro `FuncionarioDAO`

## 🔐 Login e áreas do sistema
| Área | Quem entra | O que faz |
|---|---|---|
| **Compras** | Cliente | Vê a vitrine (banners e produtos), monta o carrinho (o pedido `ABERTO`) e paga |
| **Gestão** | Funcionário ativo, **perfil Atendente** | Acompanha os pedidos (entregar, cancelar, excluir) e cadastra produtos e clientes |
| **Gestão** | Funcionário ativo, **perfil Gerente** | Tudo o que o atendente faz, **e também** cadastra, altera, desativa e exclui funcionários (RN17) |

- Na tela de login, a pessoa escolhe **"Sou cliente"** ou **"Sou da loja"**, e cada área procura o e-mail **só na tabela dela**: uma conta de cliente nunca entra na gestão.
- Cliente e funcionário ficam em **tabelas separadas**: uma conta de cliente nunca vira conta de funcionário.
- **A área vem do tipo do usuário** (`Cliente` ou `Funcionario`). **Dentro da gestão, o que o funcionário pode fazer vem do `Perfil`**, que só o gerente altera.

### 🛡️ Perfis e autorização (RN17)
**Autenticação** é provar **quem** você é (o login). **Autorização** é o que você **pode fazer**. No teste manual de 30/11, um atendente conseguiu desativar a conta da gerente: a autenticação estava certa, mas não existia autorização (é a falha nº 1 da lista OWASP Top 10, *A01: Broken Access Control*). A correção tem 3 barreiras:

| # | Barreira | Onde | O que faz |
|:-:|---|---|---|
| 1 | **A tela** | `TelaGestao` | O atendente nem vê a seção Funcionários |
| 2 | **A regra** | `FuncionarioDAOProtegido` | Antes de **toda** operação com funcionários, confere **no banco** (e não no objeto guardado no login) se quem está logado é gerente ativo. Se não for, lança `AcessoNegadoException`. Também não deixa a loja ficar **sem nenhum gerente ativo** |
| 3 | **O banco** | `CHECK (perfil IN ('GERENTE', 'ATENDENTE'))` | Nenhum outro perfil existe |

- **Por que conferir no banco:** se a gerente rebaixa ou desativa alguém, a mudança vale **na hora**, mesmo com a pessoa ainda logada.
- **Ninguém desativa, exclui nem muda o perfil da própria conta** (senão se trancaria pra fora do sistema).

## 🏗️ As camadas do sistema
A tela só conversa com o `model` e com o `dao`. **Ela não tem regra de negócio nem SQL.**

```mermaid
flowchart LR
    view["view<br/>telas Swing"] --> model["model<br/>regras de negócio"]
    view --> dao["dao<br/>todo o SQL"]
    view --> seguranca["seguranca<br/>login e permissões"]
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
        +contarGerentesAtivos() int
    }
    class FuncionarioDAOProtegido {
        -int idDoLogado
        -exigirGerente()
        -exigirOutroGerenteAtivo()
    }
    Dao <|.. ProdutoDAO
    Dao <|.. ClienteDAO
    Dao <|.. FuncionarioDAO
    Dao <|.. PedidoDAO
    Dao <|.. FuncionarioDAOProtegido
    FuncionarioDAOProtegido --> FuncionarioDAO : confere a permissão e repassa
    PedidoDAO --> ItemPedidoDAO
    PedidoDAO --> PagamentoDAO
```

- **`Conexao`** lê o `config.properties` e abre a conexão.
- **`Dao<T>`** é o contrato do CRUD. Os 4 DAOs têm todo o SQL, sempre com `PreparedStatement`: o que o usuário digita nunca vira código SQL (proteção contra *SQL Injection*). O `FuncionarioDAOProtegido` (pacote `seguranca`) também implementa `Dao`, mas **não tem SQL**: ele confere a permissão (RN17) e repassa pro `FuncionarioDAO`. A tela de funcionários recebe um `Dao<Funcionario>` e não percebe a diferença.
- **SQL Injection, testado:** os 34 `prepareStatement` do sistema usam SQL fixo, com `?`. Um teste tentou 8 ataques clássicos (`' OR '1'='1' --`, `'); DROP TABLE produto; --`...) no login, nos cadastros e nas buscas: todos foram barrados ou gravados como texto, e nenhuma tabela foi afetada. Na contraprova, o mesmo ataque num `SELECT` montado com `+` devolveu todos os funcionários.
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
    class PainelComGaveta {
        +abrir(String titulo, JComponent conteudo, int largura)
        +fechar()
        +isAberta() boolean
        +getTitulo() String
        +doLayout()
    }
    class PainelPagamento {
        -Pedido pedido
        -Pagamento emEdicao
        +isFinalizado() boolean
        +descrever(Pagamento pagamento) String$
    }
    class BarraFina {
        #paintThumb(Graphics g, JComponent c, Rectangle polegar)
        #paintTrack(Graphics g, JComponent c, Rectangle trilho)
    }
    class BasicScrollBarUI
    BasicScrollBarUI <|-- BarraFina
    class BotaoCarrinho {
        +setQuantidade(int quantidade)
    }
    class Icon {
        <<interface>>
        +paintIcon(Component c, Graphics g, int x, int y)
        +getIconWidth() int
        +getIconHeight() int
    }
    class IconeCategoria {
        -Categoria categoria
        -int tamanho
    }
    class Mascara {
        +cpf(JTextField campo)$
        +data(JTextField campo)$
        +telefone(JTextField campo)$
        +dinheiro(JTextField campo)$
        +inteiro(JTextField campo, int maximo)$
        +limite(JTextField campo, int maximo)$
    }
    PainelCadastro <|-- PainelProdutos
    PainelCadastro <|-- PainelClientes
    PainelCadastro <|-- PainelFuncionarios
    Icon <|.. IconeCategoria
    TelaLogin --> TelaLoja : cliente
    TelaLogin --> TelaGestao : funcionário
    TelaLoja *-- PainelComGaveta : carrinho, meus pedidos e pagamento
    TelaLoja *-- BotaoCarrinho
    TelaLoja *-- PainelBanner
    TelaLoja *-- CartaoProduto
    TelaLoja --> BarraFina : a barra da vitrine
    CartaoProduto --> IconeCategoria
    TelaLoja --> PainelPagamento : finalizar compra
    TelaGestao *-- PainelPedidos
    TelaGestao *-- PainelProdutos
    TelaGestao *-- PainelClientes
    TelaGestao *-- PainelFuncionarios : só o gerente
    PainelClientes ..> Mascara
    PainelProdutos ..> Mascara
    PainelPagamento ..> Mascara
```

- **Área de compras (`TelaLoja`):** o carrossel de banners (`PainelBanner`), a vitrine de produtos (`CartaoProduto`) e o carrinho, que é o pedido `ABERTO` do cliente, **salvo no banco a cada mudança**. O carrinho, os "Meus pedidos" e o pagamento abrem numa **gaveta lateral** (`PainelComGaveta`), que fecha no X, no Esc ou com um clique fora. O carrinho abre pelo ícone do cabeçalho (`BotaoCarrinho`, com o número de itens); nos "Meus pedidos", quem tem carrinho vê o botão **"Seguir para pagamento"**.
- **O pagamento (`PainelPagamento`)** abre na gaveta larga, pelo "Finalizar compra". Recebe um ou mais pagamentos (incluir, alterar, cancelar a alteração e remover) e, ao confirmar, chama `pedido.finalizar()` (as regras) e `PedidoDAO.salvarFinalizacao()` (a transação). **No dinheiro, o valor é quanto o cliente entrega, e o troco é calculado sozinho:** falta R$ 100 e ele dá R$ 200 → paga R$ 100, troco de R$ 100. Deu certo, a gaveta mostra o número do pedido.
- **A barra da vitrine (`BarraFina`)** é uma linha rosa fininha, que engrossa com o mouse em cima, como nas lojas virtuais. Ela existe sempre, com a mesma largura: assim a largura da vitrine nunca muda (com a barra aparecendo e sumindo, as abas tremiam).
- **Área de gestão (`TelaGestao`):** os pedidos (`PainelPedidos`) e os cadastros. A seção Funcionários só aparece pro gerente (RN17), e ela grava pelo `FuncionarioDAOProtegido`.
- **`PainelCadastro<T>` é abstrata:** a tela comum aos 3 cadastros (formulário, lista, busca, Salvar, Novo e Excluir) fica nela, e cada filha diz só os campos e as colunas.
- **`PainelComGaveta`** herda de `JLayeredPane` (as camadas do Swing): a loja fica embaixo, e o fundo escurecido e a gaveta, em cima. Ele sobrescreve o `doLayout()`, que posiciona a gaveta durante a animação.
- **`IconeCategoria`** implementa a interface `Icon` do Swing: desenha a ilustração de cada categoria (caderno, caneta, pincel, presente e sacola) no card e no carrinho, no lugar das fotos.
- **`Mascara`** limita o que cada campo aceita enquanto a pessoa digita, com um `DocumentFilter` do Swing: o CPF, a data e o telefone ganham os pontos e traços sozinhos, o preço e o estoque não aceitam letra nem sinal de menos, e os textos têm o mesmo tamanho máximo do banco. **A máscara ajuda quem digita, mas não substitui a validação:** a regra continua no model.
- **`Estilo`** configura o **FlatLaf** (a biblioteca de aparência do Swing) com a paleta da loja e reúne as fontes e os componentes prontos; **`Formato`** converte o que a pessoa digita (dinheiro, data e telefone).
- **`PainelBanner`** desenha os banners (2560 px) já no tamanho dos pixels reais da tela: com o zoom do Windows em 125%, uma imagem do tamanho "normal" seria esticada e borraria.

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
        varchar perfil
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
- **`funcionario.perfil`** só aceita `GERENTE` ou `ATENDENTE` (`CHECK`), os mesmos valores do enum `Perfil`. No banco vai o nome do valor (`name()`), que nunca muda.
- `item_pedido` não aceita o mesmo produto duas vezes no mesmo pedido (`UNIQUE (pedido_id, produto_id)`): adicionar de novo aumenta a quantidade.

## 📏 Regras de negócio
As regras (RN01 a RN16) estão em [regras-de-negocio.md](regras-de-negocio.md). No código, os comentários usam os mesmos códigos.

> **RN17 (nova, 30/11):** só o **gerente** cadastra, altera, desativa e exclui funcionários, e a loja sempre tem **pelo menos 1 gerente ativo**. Veio do teste manual que achou a falha de controle de acesso (ver a seção *Perfis e autorização*, acima). *Entra no `regras-de-negocio.md` quando ele for pra pasta `docs/`.*

O banco também garante parte delas: `UNIQUE` no e-mail e no CPF (RN02, RN11), um índice que só permite 1 pedido `ABERTO` por cliente (RN03) e `CHECK` em preço, estoque, quantidade, telefone, CPF, perfil (RN17) e pagamentos.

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
| Herança | `Usuario` → `Cliente` e `Funcionario`; `Pagamento` → `PagamentoPix`, `PagamentoCartao` e `PagamentoDinheiro`; nas telas, `BotaoArredondado` e `BotaoCarrinho` herdam de `JButton` e `PainelComGaveta`, de `JLayeredPane` | Cada um **é um** usuário (ou pagamento, ou botão), com o seu próprio comportamento |
| Classe abstrata | `Usuario` e `Pagamento`; nas telas, `PainelCadastro` | Não existe "usuário genérico" nem "pagamento genérico" |
| Polimorfismo | `Pedido.finalizar()` chama `validar()` em cada item da `List<Pagamento>`; nas telas, o `salvar()` do `PainelCadastro` chama `montarObjeto()`, e roda a versão de cada filha; o `PainelFuncionarios` recebe um `Dao<Funcionario>` que, na verdade, é o `FuncionarioDAOProtegido` | Cada tipo responde do seu jeito |
| Interface | `Precificavel`, em `Pedido` e `ItemPedido`; `Dao<T>`, nos 4 DAOs e no `FuncionarioDAOProtegido`; `Icon` (do Swing), no `IconeCategoria` | Classes diferentes cumprem o mesmo contrato |
| Composição | `Pedido` ◆ `ItemPedido` e `Pedido` ◆ `Pagamento` | Item e pagamento não existem sem o pedido |
| Exceção personalizada | `EstoqueInsuficienteException`, `PagamentoInvalidoException`, `LoginInvalidoException` e `AcessoNegadoException` (regras de negócio); `BancoDeDadosException` (erros do banco) | Mostradas na tela, sem fechar o sistema |

### Por que o modelo é assim
- **`Produto` não tem subclasses:** caneta e caderno se comportam igual no sistema; só os dados mudam. Herança é pra quando o **comportamento** muda, então a diferença virou o atributo `categoria`.
- **Crédito e débito são atributo, não classe:** pela mesma regra, só muda o número de parcelas.
- **Não tem classe `Carrinho`:** o carrinho é o pedido `ABERTO` (RN03). Uma classe separada repetiria `Pedido` e `ItemPedido`.
- **A área vem do tipo do usuário**, não de um atributo: um cliente não vira funcionário mudando um campo.
- **O perfil é um enum, não subclasses `Gerente` e `Atendente`:** pela mesma regra do `Produto`, os dois se comportam igual em quase tudo; só muda o que podem acessar. E o enum fecha a lista: não existe um perfil "ADMIN" digitado errado. (Antes era o `cargo`, um texto livre, e o sistema não diferenciava ninguém: foi isso que o teste manual achou.)
- **A permissão é conferida no banco a cada operação**, e não só no login: assim, uma mudança de perfil vale na hora.
- **Senha com hash, não criptografia:** criptografia pode ser desfeita com a chave; hash não volta. O PBKDF2 usa salt e 600 mil repetições, pra deixar ataques de força bruta lentos.
- **Dinheiro em `BigDecimal`, não `double`:** `double` erra centavos (`0.1 + 0.2` dá `0.30000000000000004`).
