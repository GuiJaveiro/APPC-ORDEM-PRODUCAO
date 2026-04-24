# APPC - Personalização Sankhya

Personalizações Sankhya para APPC.

## Estrutura do Projeto

```
APPC/
├── src/
│   └── br/com/appc/
│       ├── action/
│       │   └── botaoAcao/
│       │       └── GerarOrdemProducaoAcao.java
│       ├── service/
│       │   └── OrdemProducaoService.java
│       └── util/
│           ├── Constants.java
│           └── MessageHelper.java
├── lib/
│   └── README.md
├── docs/
├── pom.xml
└── README.md
```

## Funcionalidades

### GerarOrdemProducaoAcao

Ação de botão para geração automática de Ordem de Produção no Sankhya.

**Parâmetros:**
- `TipoOrdem`: Tipo da ordem (Produção Desmonte, Reprocessamento/Reparo, Produção Conjunta)
- `planta`: Código da planta
- `PRODUTO`: Código do produto
- `processo`: ID do processo
- `tamLote`: Tamanho do lote (deve ser múltiplo de 1.0)

**Funcionalidades:**
- Validação de parâmetros obrigatórios
- Validação de múltiplo do lote
- Criação de lançamento de OP (TPRLOP)
- Criação de item do lançamento (TPRILOP)
- Criação de produto do lançamento (TPRPLIOP)
- Processamento do lançamento via modelo interno Sankhya
- Retorno do número da OP gerada com mensagem formatada

## Arquitetura

O projeto segue os padrões do Template:
- **Action Layer**: `GerarOrdemProducaoAcao` - Botão de ação que orquestra o processo
- **Service Layer**: `OrdemProducaoService` - Lógica de negócio isolada
- **Util Layer**: Classes utilitárias (`Constants`, `MessageHelper`)

## Build

```bash
mvn clean package install
```

## Tecnologias

- Java 8
- Sankhya Framework
- Maven

## Padrões Aplicados

- ✅ ZERO comentários - Código autoexplicativo
- ✅ JDK8 máximo - Streams, Optional, method references
- ✅ Separação de responsabilidades - Action/Service/Util
- ✅ Mensagens formatadas - MessageHelper para feedback ao usuário
- ✅ Validação defensiva - Parâmetros validados no início
- ✅ Métodos concisos - < 30 linhas por método

