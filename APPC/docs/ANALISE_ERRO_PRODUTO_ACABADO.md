# Análise do Erro: Produto Acabado não existe: PK[10,808, ]

## Resumo dos Resultados das Queries

### Query 1: Verificar TPRIPA com PK[10,808, ]
**Resultado:** ❌ **Nenhum registro encontrado**
- Não existe registro em `TPRIPA` com `IDIPROC=10`, `CODPRODPA=808`, `CONTROLEPA=' '`

### Query 2: Verificar TPRIPROC com IDIPROC=10
**Resultado:** ✅ **Registro encontrado, mas com IDPROC diferente!**
- `IDIPROC = 10`
- `IDPROC = 5` ⚠️ (não 10!)
- `STATUSPROC = 'C'` (Concluído)
- `DHTERMINO = 24/11/2022 10:32` (já foi finalizado)

**CONCLUSÃO PARCIAL:** O `IDIPROC=10` existe, mas está associado a um processo diferente (`IDPROC=5`) e já foi concluído.

### Query 7: Verificar TPRPLOP com IDPROC=10 e CODPRODPA=808
**Resultado:** ✅ **5 registros encontrados**
- Existem 5 lançamentos de OP com `IDPROC=10` e `CODPRODPA=808`
- Todos têm `CONTROLEPA` vazio (espaço)
- `NULOP`: 228, 227, 226, 225, 224

### Query 8: Verificar TPRIPROC com IDPROC=10
**Resultado:** ✅ **2 instâncias encontradas**
- `IDIPROC = 26`, `IDPROC = 10`, `STATUSPROC = 'F'`, `QTD_PRODUTOS_ACABADOS = 1`
- `IDIPROC = 25`, `IDPROC = 10`, `STATUSPROC = 'F'`, `QTD_PRODUTOS_ACABADOS = 1`

**CONCLUSÃO PARCIAL:** Para `IDPROC=10`, os `IDIPROC` existentes são **26 e 25**, não **10**!

## Análise Crítica do Problema

### O Erro
```
Produto Acabado não existe: PK[10,808, ]
```

Isso significa que o Sankhya está tentando buscar em `TPRIPA`:
- `IDIPROC = 10`
- `CODPRODPA = 808`
- `CONTROLEPA = ' '` (espaço)

### O Problema Identificado

1. **IDIPROC=10 existe, mas está associado a IDPROC=5** (não 10!)
   - Esse `IDIPROC=10` já foi concluído em 24/11/2022
   - Não está relacionado ao processo que estamos tentando criar (`IDPROC=10`)

2. **Para IDPROC=10, os IDIPROC existentes são 26 e 25**
   - Ambos já têm produtos acabados cadastrados (`QTD_PRODUTOS_ACABADOS = 1`)
   - Ambos estão com status `'F'` (Finalizado)

3. **O Sankhya está criando uma NOVA instância de processo**
   - Durante o processamento (`lancarOrdensDeProducao()`), o Sankhya cria um novo `IDIPROC`
   - Esse novo `IDIPROC` provavelmente será o próximo número sequencial (27, 28, etc.)
   - **O problema:** O Sankhya está tentando buscar `TPRIPA` com `IDIPROC=10` **ANTES** de criar o registro `TPRIPA` para a nova instância

### Hipótese do Problema

O Sankhya está fazendo algo como:

1. Cria `TPRIPROC` com um novo `IDIPROC` (ex: 27)
2. Tenta buscar `TPRIPA` com `IDIPROC=10` (valor antigo/incorreto)
3. Não encontra o registro
4. Lança o erro: "Produto Acabado não existe: PK[10,808, ]"

**Possíveis causas:**
- Bug no Sankhya onde está usando um `IDIPROC` antigo/cached
- O `IDIPROC` está sendo passado incorretamente entre as classes internas
- Há uma inconsistência entre o `IDIPROC` criado e o `IDIPROC` usado para buscar `TPRIPA`

## Queries Corrigidas

Todas as queries foram corrigidas com os nomes corretos dos campos:

- `TPRPRC.DESCRICAO` → `TPRPRC.DESCRABREV` ou `TPRPRC.DESCRLONGA`
- `TPRILOP.CODPROD` → `TPRPLOP.CODPRODPA` (via JOIN)
- `TPRILOP.TAMLOTE` → `TPRPLOP.TAMLOTE` (via JOIN)

## Próximos Passos

1. **Verificar o código de processamento** para entender como o `IDIPROC` está sendo usado
2. **Adicionar logs** para capturar o `IDIPROC` real que está sendo criado vs. o `IDIPROC` usado na busca
3. **Verificar se há alguma configuração** no processo produtivo que possa estar causando essa inconsistência
4. **Considerar criar o registro TPRIPA manualmente** após a criação do `TPRIPROC`, mas antes do processamento (se possível)

## Query Adicional Recomendada

```sql
-- Verificar qual será o próximo IDIPROC criado
SELECT 
    NVL(MAX(IDIPROC), 0) + 1 AS PROXIMO_IDIPROC_ESPERADO,
    'Este será o IDIPROC da próxima instância criada' AS OBSERVACAO
FROM TPRIPROC;
```

Isso ajudará a identificar se o `IDIPROC=10` está sendo usado incorretamente ou se há algum problema na sequência.

