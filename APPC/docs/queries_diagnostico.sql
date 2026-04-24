-- ============================================================================
-- QUERIES DE DIAGNÓSTICO - Erro: Produto Acabado não existe: PK[10,808, ]
-- ============================================================================

-- 1. Verificar se existe registro em TPRIPA com a chave primária do erro
--    Erro: PK[10,808, ] = (IDIPROC=10, CODPRODPA=808, CONTROLEPA=' ')
SELECT 
    IDIPROC,
    CODPRODPA,
    CONTROLEPA,
    QTDPRODUZIR,
    CONCLUIDO,
    NROLOTE
FROM TPRIPA
WHERE IDIPROC = 10
  AND CODPRODPA = 808
  AND CONTROLEPA = ' ';

-- 2. Verificar se existe TPRIPROC (instância do processo) com IDIPROC = 10
SELECT 
    IDIPROC,
    IDPROC,
    CODPLP,
    STATUSPROC,
    DHINC,
    DHTERMINO
FROM TPRIPROC
WHERE IDIPROC = 10;

-- 3. Verificar todos os registros em TPRIPA para o produto 808
SELECT 
    PA.IDIPROC,
    PA.CODPRODPA,
    PA.CONTROLEPA,
    PA.QTDPRODUZIR,
    PA.CONCLUIDO,
    PA.NROLOTE,
    IP.IDPROC,
    IP.STATUSPROC
FROM TPRIPA PA
LEFT JOIN TPRIPROC IP ON IP.IDIPROC = PA.IDIPROC
WHERE PA.CODPRODPA = 808
ORDER BY PA.IDIPROC DESC;

-- 4. Verificar se o processo produtivo (IDPROC=10) existe e está ativo
SELECT 
    IDPROC,
    DESCRABREV,
    DESCRLONGA,
    ATIVO,
    PRODPARATERCEIRO
FROM TPRPRC
WHERE IDPROC = 10;

-- 5. Verificar produtos acabados cadastrados no processo produtivo IDPROC=10
--    (Verificar se há configuração de produto acabado no processo)
SELECT 
    PRC.IDPROC,
    PRC.DESCRABREV AS PROCESSO,
    PA.IDIPROC,
    PA.CODPRODPA,
    PRO.DESCRPROD,
    PA.CONTROLEPA,
    PA.QTDPRODUZIR,
    PA.CONCLUIDO
FROM TPRPRC PRC
LEFT JOIN TPRIPROC IP ON IP.IDPROC = PRC.IDPROC
LEFT JOIN TPRIPA PA ON PA.IDIPROC = IP.IDIPROC
LEFT JOIN TGFPRO PRO ON PRO.CODPROD = PA.CODPRODPA
WHERE PRC.IDPROC = 10
ORDER BY PA.IDIPROC DESC;

-- 6. Verificar ItemDeLancamentoDeOP criado (TPRILOP)
--    NOTA: TPRILOP não tem CODPROD nem TAMLOTE diretamente
--    Esses dados estão em TPRPLOP (ProdutoLancamentoDeOP)
SELECT 
    IL.NULOP,
    IL.SEQOP,
    IL.IDPROC,
    IL.CODPLP,
    IL.ORDEM,
    IL.COMPARTILHA,
    IL.CODPARCTERC,
    PL.CODPRODPA AS CODPROD,
    PL.TAMLOTE
FROM TPRILOP IL
LEFT JOIN TPRPLOP PL ON PL.NULOP = IL.NULOP AND PL.SEQOP = IL.SEQOP
WHERE IL.IDPROC = 10
ORDER BY IL.NULOP DESC, IL.SEQOP DESC;

-- 7. Verificar ProdutoLancamentoDeOP criado (TPRPLOP)
SELECT 
    PL.NULOP,
    PL.SEQOP,
    PL.CODPRODPA,
    PL.TAMLOTE,
    PL.CONTROLEPA,
    IL.IDPROC
FROM TPRPLOP PL
INNER JOIN TPRILOP IL ON IL.NULOP = PL.NULOP AND IL.SEQOP = PL.SEQOP
WHERE IL.IDPROC = 10
  AND PL.CODPRODPA = 808
ORDER BY PL.NULOP DESC, PL.SEQOP DESC;

-- 8. Verificar se existe instância de processo (TPRIPROC) para o IDPROC=10
--    que ainda não tem produto acabado cadastrado
SELECT 
    IP.IDIPROC,
    IP.IDPROC,
    IP.CODPLP,
    IP.STATUSPROC,
    COUNT(PA.IDIPROC) AS QTD_PRODUTOS_ACABADOS
FROM TPRIPROC IP
LEFT JOIN TPRIPA PA ON PA.IDIPROC = IP.IDIPROC
WHERE IP.IDPROC = 10
GROUP BY IP.IDIPROC, IP.IDPROC, IP.CODPLP, IP.STATUSPROC
ORDER BY IP.IDIPROC DESC;

-- 9. Verificar o último lançamento de OP criado
SELECT 
    LOP.NULOP,
    LOP.DESCRICAO,
    IL.SEQOP,
    IL.IDPROC,
    PL.CODPRODPA AS CODPROD,
    PL.TAMLOTE,
    IL.CODPARCTERC
FROM TPRILOP IL
INNER JOIN TPRLOP LOP ON LOP.NULOP = IL.NULOP
LEFT JOIN TPRPLOP PL ON PL.NULOP = IL.NULOP AND PL.SEQOP = IL.SEQOP
ORDER BY IL.NULOP DESC, IL.SEQOP DESC
FETCH FIRST 5 ROWS ONLY;

-- 10. Query completa para diagnóstico do erro específico
--     Verifica toda a cadeia: Processo -> Instância -> Produto Acabado
SELECT 
    'Processo Produtivo' AS TIPO,
    TO_CHAR(PRC.IDPROC) AS ID,
    PRC.DESCRABREV AS DESCRICAO,
    PRC.ATIVO AS STATUS
FROM TPRPRC PRC
WHERE PRC.IDPROC = 10

UNION ALL

SELECT 
    'Instância Processo' AS TIPO,
    TO_CHAR(IP.IDIPROC) AS ID,
    IP.STATUSPROC AS DESCRICAO,
    NULL AS STATUS
FROM TPRIPROC IP
WHERE IP.IDIPROC = 10

UNION ALL

SELECT 
    'Produto Acabado' AS TIPO,
    TO_CHAR(PA.CODPRODPA) AS ID,
    PRO.DESCRPROD AS DESCRICAO,
    PA.CONCLUIDO AS STATUS
FROM TPRIPA PA
LEFT JOIN TGFPRO PRO ON PRO.CODPROD = PA.CODPRODPA
WHERE PA.IDIPROC = 10
  AND PA.CODPRODPA = 808
  AND PA.CONTROLEPA = ' ';

-- 11. ANÁLISE CRÍTICA DO ERRO: PK[10,808, ]
--     O erro mostra que o Sankhya busca TPRIPA com IDIPROC=10
--     Mas quando verificamos TPRIPROC com IDIPROC=10, ele está associado a IDPROC=5 (não 10!)
--     E quando verificamos TPRIPROC com IDPROC=10, os IDIPROC são 26 e 25 (não 10!)
--     
--     CONCLUSÃO: O Sankhya está criando uma NOVA instância de processo durante o processamento
--     e essa instância ainda não tem o registro TPRIPA criado.
--     
--     Verificar qual IDIPROC será criado na próxima execução:
SELECT 
    NVL(MAX(IDIPROC), 0) + 1 AS PROXIMO_IDIPROC_ESPERADO,
    'Este será o IDIPROC da próxima instância criada' AS OBSERVACAO
FROM TPRIPROC;

