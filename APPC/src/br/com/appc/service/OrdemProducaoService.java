package br.com.appc.service;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import br.com.sankhya.jape.EntityFacade;
import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.jape.vo.DynamicVO;
import br.com.sankhya.jape.vo.EntityVO;
import br.com.sankhya.modelcore.MGEModelException;
import br.com.sankhya.modelcore.util.EntityFacadeFactory;
import com.sankhya.util.ClasspathUtils;

public class OrdemProducaoService {

  private static final String ENTIDADE_LANCAMENTO_OP = "LancamentoDeOP";
  private static final String ENTIDADE_ITEM_LANCAMENTO_OP = "ItemDeLancamentoDeOP";
  private static final String ENTIDADE_PRODUTO_LANCAMENTO_OP = "ProdutoLancamentoDeOP";
  private static final String ENTIDADE_PRODUTO_ACABADO_A_PRODUZIR = "ProdutoAcabadoAProduzir";
  private static final String ENTIDADE_PROCESSO_PRODUTIVO = "ProcessoProdutivo";

  public BigDecimal gerarOP(ParametrosOP params) throws Exception {
    System.out.println("[OP] === INICIO gerarOP ===");
    System.out.println("[OP] tipoOrdem: " + params.tipoOrdem);
    System.out.println("[OP] codPlp: " + params.codPlp);
    System.out.println("[OP] codProd: " + params.codProd);
    System.out.println("[OP] idProc (CODPRC): " + params.idProc);
    System.out.println("[OP] tamLote: " + params.tamLote);
    System.out.println("[OP] codParcTerc: " + params.codParcTerc);
    System.out.println("[OP] nrLote: " + params.nrLote);
    System.out.println("[OP] romaneio: " + params.romaneio);
    EntityFacade facade = EntityFacadeFactory.getDWFFacade();
    System.out.println("[OP] 1. Criando LancamentoOP...");
    BigDecimal nulop = criarLancamentoOP(facade, params);
    System.out.println("[OP] 2. NULOP criado: " + nulop);
    BigDecimal seqop = criarItemLancamentoOP(facade, nulop, params);
    System.out.println("[OP] 3. SEQOP criado: " + seqop);
    criarProdutoLancamentoOP(facade, nulop, seqop, params);
    System.out.println("[OP] 4. ProdutoLancamentoOP criado");
    BigDecimal result = processarLancamento(nulop, seqop, params);
    System.out.println("[OP] 5. IDIPROC resultado: " + result);
    gravarRomaneioAtv(result, params.romaneio);
    System.out.println("[OP] === FIM gerarOP ===");
    return result;
  }

  private BigDecimal criarLancamentoOP(EntityFacade facade, ParametrosOP params) throws Exception {
    DynamicVO lopVO = (DynamicVO) facade.getDefaultValueObjectInstance(ENTIDADE_LANCAMENTO_OP);
    lopVO.setProperty("DESCRICAO", "Lançamento OP - Produto " + params.codProd);
    facade.createEntity(ENTIDADE_LANCAMENTO_OP, (EntityVO) lopVO);
    return Optional.ofNullable(lopVO.asBigDecimal("NULOP"))
        .orElseThrow(() -> new MGEModelException("Falha ao gerar NULOP."));
  }

  private BigDecimal criarItemLancamentoOP(EntityFacade facade, BigDecimal nulop, ParametrosOP params)
      throws Exception {
    // Buscar IDPROC a partir do CODPRC
    BigDecimal idProc = obterIDPROCPorCODPRC(facade, params.idProc);
    System.out.println("[OP] IDPROC obtido do CODPRC " + params.idProc + ": " + idProc);

    DynamicVO ilopVO = (DynamicVO) facade.getDefaultValueObjectInstance(ENTIDADE_ITEM_LANCAMENTO_OP);
    ilopVO.setProperty("NULOP", nulop);
    ilopVO.setProperty("CODPLP", params.codPlp);
    ilopVO.setProperty("IDPROC", idProc);
    ilopVO.setProperty("ORDEM", BigDecimal.ONE);
    ilopVO.setProperty("COMPARTILHA", "N");
    ilopVO.setProperty("TEMPOATRAVESS", BigDecimal.ZERO);

    if (params.codParcTerc != null) {
      ilopVO.setProperty("CODPARCTERC", params.codParcTerc);
    } else {
      DynamicVO processoVO = (DynamicVO) facade.findEntityByPrimaryKeyAsVO(ENTIDADE_PROCESSO_PRODUTIVO,
          new Object[] { idProc });
      if ("S".equals(processoVO.asString("PRODPARATERCEIRO"))) {
        throw new MGEModelException(
            "Quando o processo produtivo está configurado como produção para terceiro, o parceiro deve ser preenchido.");
      }
    }

    facade.createEntity(ENTIDADE_ITEM_LANCAMENTO_OP, (EntityVO) ilopVO);
    return Optional.ofNullable(ilopVO.asBigDecimal("SEQOP"))
        .orElseThrow(() -> new MGEModelException("Falha ao gerar SEQOP."));
  }

  private void criarProdutoLancamentoOP(EntityFacade facade, BigDecimal nulop, BigDecimal seqop, ParametrosOP params)
      throws Exception {
    DynamicVO plioVO = (DynamicVO) facade.getDefaultValueObjectInstance(ENTIDADE_PRODUTO_LANCAMENTO_OP);
    plioVO.setProperty("NULOP", nulop);
    plioVO.setProperty("SEQOP", seqop);
    plioVO.setProperty("CODPRODPA", params.codProd);
    plioVO.setProperty("CONTROLEPA", " ");
    plioVO.setProperty("TAMLOTE", params.tamLote);
    plioVO.setProperty("EDITADO", "N");
    plioVO.setProperty("QTDPRODMIN", BigDecimal.ZERO);
    plioVO.setProperty("CALCTAMLOTE", BigDecimal.ZERO);
    Optional.ofNullable(params.nrLote)
        .filter(s -> !s.trim().isEmpty())
        .ifPresent(nrLote -> plioVO.setProperty("NROLOTE", nrLote));
    facade.createEntity(ENTIDADE_PRODUTO_LANCAMENTO_OP, (EntityVO) plioVO);
  }

  private BigDecimal obterIDPROCPorCODPRC(EntityFacade facade, BigDecimal codPrc) throws Exception {
    JdbcWrapper jdbc = facade.getJdbcWrapper();
    br.com.sankhya.jape.sql.NativeSql nativeSql = null;
    java.sql.ResultSet rs = null;
    try {
      nativeSql = new br.com.sankhya.jape.sql.NativeSql(jdbc);
      nativeSql.appendSql("SELECT MAX(IDPROC) AS IDPROC FROM TPRPRC WHERE CODPRC = :CODPRC");
      nativeSql.setNamedParameter("CODPRC", codPrc);
      rs = nativeSql.executeQuery();
      if (rs.next()) {
        BigDecimal idProc = rs.getBigDecimal("IDPROC");
        if (idProc != null) {
          return idProc;
        }
      }
      throw new MGEModelException("Processo produtivo não encontrado para CODPRC: " + codPrc);
    } finally {
      if (rs != null)
        rs.close();
      br.com.sankhya.jape.sql.NativeSql.releaseResources(nativeSql);
    }
  }

  private BigDecimal processarLancamento(BigDecimal nulop, BigDecimal seqop, ParametrosOP params) throws Exception {
    System.out.println("[OP] P0. processarLancamento iniciado - NULOP: " + nulop + ", SEQOP: " + seqop);
    EntityFacade facade = EntityFacadeFactory.getDWFFacade();
    JdbcWrapper jdbc = facade.getJdbcWrapper();
    try {
      jdbc.openSession();
      System.out.println("[OP] P1. garantirTPRIPAComIDPROC...");
      garantirTPRIPAComIDPROC(jdbc, params);
      System.out.println("[OP] P2. Carregando LancamentoOP...");
      Class<?> lancamentoOPClass = ClasspathUtils
          .getClassFromContextClassLoader("br.com.sankhya.mgeprod.model.lancamento.LancamentoOP");
      Object lancamentoOP = lancamentoOPClass.getMethod("load", BigDecimal.class, JdbcWrapper.class).invoke(null, nulop,
          jdbc);
      System.out.println("[OP] P3. Carregando helpers...");
      Class<?> controleProcessoHelperClass = ClasspathUtils
          .getClassFromContextClassLoader("br.com.sankhya.mgeprod.model.helper.ControleProcessoHelper");
      Object controleProcessoHelper = controleProcessoHelperClass.getDeclaredConstructor(JdbcWrapper.class)
          .newInstance(jdbc);
      Class<?> lancadorOPClass = ClasspathUtils
          .getClassFromContextClassLoader("br.com.sankhya.mgeprod.model.helper.LancadorOrdemDeProducao");
      Object lancadorOP = lancadorOPClass
          .getDeclaredConstructor(controleProcessoHelperClass, EntityFacade.class, JdbcWrapper.class)
          .newInstance(controleProcessoHelper, facade, jdbc);
      System.out.println("[OP] P4. Obtendo ultimo IDIPROC...");
      BigDecimal idiprocAntes = obterUltimoIDIPROC(jdbc);
      System.out.println("[OP] P5. lancarOrdensDeProducao... idiprocAntes=" + idiprocAntes);
      lancadorOPClass.getMethod("lancarOrdensDeProducao", lancamentoOPClass).invoke(lancadorOP, lancamentoOP);
      System.out.println("[OP] P6. Verificando IDIPROC criado...");
      BigDecimal idiprocCriado = obterIDIPROCCriado(jdbc, idiprocAntes, params.idProc);
      System.out.println("[OP] P7. idiprocCriado=" + idiprocCriado);
      if (idiprocCriado != null && !idiprocCriado.equals(params.idProc)) {
        System.out.println("[OP] P8. atualizarTPRIPAParaIDIPROCCorreto...");
        atualizarTPRIPAParaIDIPROCCorreto(jdbc, params.idProc, idiprocCriado, params);
      }
      System.out.println("[OP] P9. Verificando qtdOrdens...");
      int qtdOrdens = Integer
          .parseInt(lancadorOPClass.getMethod("getQtdOrdensIniciadas").invoke(lancadorOP).toString());
      System.out.println("[OP] P10. qtdOrdens=" + qtdOrdens);
      if (qtdOrdens == 0) {
        throw new MGEModelException("Nenhuma ordem de produção foi gerada.");
      }
      java.lang.reflect.Field field = lancadorOPClass.getDeclaredField("ordensDeProducaoLancadas");
      field.setAccessible(true);
      java.util.Map<?, ?> map = (java.util.Map<?, ?>) field.get(lancadorOP);
      BigDecimal idiproc = (BigDecimal) map.get(seqop);
      System.out.println("[OP] P11. idiproc final=" + idiproc);
      if (idiproc == null) {
        throw new MGEModelException("OP não foi gerada para SEQOP: " + seqop);
      }
      return idiproc;
    } catch (MGEModelException e) {
      System.out.println("[OP] ERRO MGEModelException: " + e.getMessage());
      throw e;
    } catch (Exception e) {
      System.out.println("[OP] ERRO Exception: " + e.getClass().getName() + " - " + e.getMessage());
      if (e.getCause() != null) {
        System.out.println("[OP] CAUSA: " + e.getCause().getClass().getName() + " - " + e.getCause().getMessage());
      }
      e.printStackTrace();
      String mensagemErro = Optional.ofNullable(e.getMessage())
          .filter(m -> !m.isEmpty())
          .orElse(e.getClass().getSimpleName() + ": " + Optional.ofNullable(e.getCause())
              .map(Throwable::getMessage)
              .orElse("Erro desconhecido"));
      throw new MGEModelException("Erro ao processar lançamento: " + mensagemErro, e);
    } finally {
      JdbcWrapper.closeSession(jdbc);
    }
  }

  private void gravarRomaneioAtv(BigDecimal idiproc, String romaneio) throws Exception {
    if (romaneio == null || romaneio.isEmpty()) {
      return;
    }
    EntityFacade facade = EntityFacadeFactory.getDWFFacade();
    JdbcWrapper jdbc = facade.getJdbcWrapper();
    try {
      jdbc.openSession();
      aplicarRomaneioTpreatv(jdbc, idiproc, romaneio);
    } finally {
      JdbcWrapper.closeSession(jdbc);
    }
  }

  private void aplicarRomaneioTpreatv(JdbcWrapper jdbc, BigDecimal idiproc, String romaneio) throws Exception {
    Set<String> existentes = new HashSet<>();
    br.com.sankhya.jape.sql.NativeSql nativeSql = null;
    java.sql.ResultSet rs = null;
    try {
      nativeSql = new br.com.sankhya.jape.sql.NativeSql(jdbc);
      nativeSql.appendSql(
          "SELECT DISTINCT TRIM(AD_ROMANEIO) AS R FROM TPRIATV WHERE IDIPROC = :IDIPROC AND AD_ROMANEIO IS NOT NULL AND LENGTH(TRIM(AD_ROMANEIO)) > 0");
      nativeSql.setNamedParameter("IDIPROC", idiproc);
      rs = nativeSql.executeQuery();
      while (rs.next()) {
        String r = rs.getString("R");
        if (r != null && !r.isEmpty()) {
          existentes.add(r);
        }
      }
    } finally {
      if (rs != null) {
        rs.close();
      }
      br.com.sankhya.jape.sql.NativeSql.releaseResources(nativeSql);
    }
    if (existentes.size() > 1) {
      throw new MGEModelException("Romaneio: há mais de um valor distinto na instância de atividade.");
    }
    if (existentes.size() == 1) {
      String atual = existentes.iterator().next();
      if (!atual.equals(romaneio)) {
        throw new MGEModelException(
            "Romaneio já informado na atividade (" + atual + "). Não é permitido substituir pelo parâmetro.");
      }
      return;
    }
    PreparedStatement ps = null;
    try {
      ps = jdbc.getConnection().prepareStatement(
          "UPDATE TPRIATV SET AD_ROMANEIO = ? WHERE IDIPROC = ? AND (AD_ROMANEIO IS NULL OR LENGTH(TRIM(AD_ROMANEIO)) = 0)");
      ps.setString(1, romaneio);
      ps.setBigDecimal(2, idiproc);
      ps.executeUpdate();
    } finally {
      if (ps != null) {
        ps.close();
      }
    }
  }

  private void garantirTPRIPAComIDPROC(JdbcWrapper jdbc, ParametrosOP params) throws Exception {
    br.com.sankhya.jape.sql.NativeSql nativeSql = null;
    java.sql.ResultSet rs = null;
    try {
      nativeSql = new br.com.sankhya.jape.sql.NativeSql(jdbc);
      nativeSql.appendSql(
          "SELECT COUNT(*) FROM TPRIPA WHERE IDIPROC = :IDIPROC AND CODPRODPA = :CODPRODPA AND CONTROLEPA = ' '");
      nativeSql.setNamedParameter("IDIPROC", params.idProc);
      nativeSql.setNamedParameter("CODPRODPA", params.codProd);
      rs = nativeSql.executeQuery();
      boolean existe = false;
      if (rs.next()) {
        existe = rs.getInt(1) > 0;
      }
      rs.close();
      rs = null;
      if (!existe) {
        StringBuilder sql = new StringBuilder(
            "INSERT INTO TPRIPA (IDIPROC, CODPRODPA, CONTROLEPA, QTDPRODUZIR, CONCLUIDO");
        if (params.nrLote != null && !params.nrLote.trim().isEmpty()) {
          sql.append(", NROLOTE");
        }
        sql.append(") VALUES (?, ?, ' ', ?, 'N'");
        if (params.nrLote != null && !params.nrLote.trim().isEmpty()) {
          sql.append(", ?");
        }
        sql.append(")");
        java.sql.PreparedStatement ps = null;
        try {
          ps = jdbc.getConnection().prepareStatement(sql.toString());
          ps.setBigDecimal(1, params.idProc);
          ps.setBigDecimal(2, params.codProd);
          ps.setBigDecimal(3, params.tamLote);
          if (params.nrLote != null && !params.nrLote.trim().isEmpty()) {
            ps.setString(4, params.nrLote);
          }
          ps.executeUpdate();
        } finally {
          if (ps != null) {
            ps.close();
          }
        }
      }
    } finally {
      if (rs != null) {
        rs.close();
      }
      br.com.sankhya.jape.sql.NativeSql.releaseResources(nativeSql);
    }
  }

  private BigDecimal obterUltimoIDIPROC(JdbcWrapper jdbc) throws Exception {
    br.com.sankhya.jape.sql.NativeSql nativeSql = null;
    try {
      nativeSql = new br.com.sankhya.jape.sql.NativeSql(jdbc);
      nativeSql.appendSql("SELECT NVL(MAX(IDIPROC), 0) AS MAX_IDIPROC FROM TPRIPROC");
      java.sql.ResultSet rs = nativeSql.executeQuery();
      BigDecimal maxIdiproc = BigDecimal.ZERO;
      if (rs.next()) {
        maxIdiproc = rs.getBigDecimal("MAX_IDIPROC");
      }
      rs.close();
      return maxIdiproc;
    } finally {
      br.com.sankhya.jape.sql.NativeSql.releaseResources(nativeSql);
    }
  }

  private BigDecimal obterIDIPROCCriado(JdbcWrapper jdbc, BigDecimal idiprocAntes, BigDecimal idProc) throws Exception {
    br.com.sankhya.jape.sql.NativeSql nativeSql = null;
    try {
      nativeSql = new br.com.sankhya.jape.sql.NativeSql(jdbc);
      nativeSql.appendSql(
          "SELECT IDIPROC FROM TPRIPROC WHERE IDIPROC > :IDIPROC_ANTES AND IDPROC = :IDPROC ORDER BY IDIPROC DESC");
      nativeSql.setNamedParameter("IDIPROC_ANTES", idiprocAntes);
      nativeSql.setNamedParameter("IDPROC", idProc);
      java.sql.ResultSet rs = nativeSql.executeQuery();
      BigDecimal idiprocCriado = null;
      if (rs.next()) {
        idiprocCriado = rs.getBigDecimal("IDIPROC");
      }
      rs.close();
      return idiprocCriado;
    } finally {
      br.com.sankhya.jape.sql.NativeSql.releaseResources(nativeSql);
    }
  }

  private void atualizarTPRIPAParaIDIPROCCorreto(JdbcWrapper jdbc, BigDecimal idProc, BigDecimal idiprocCorreto,
      ParametrosOP params) throws Exception {
    br.com.sankhya.jape.sql.NativeSql nativeSql = null;
    java.sql.ResultSet rs = null;
    try {
      nativeSql = new br.com.sankhya.jape.sql.NativeSql(jdbc);
      nativeSql.appendSql(
          "SELECT COUNT(*) FROM TPRIPA WHERE IDIPROC = :IDIPROC AND CODPRODPA = :CODPRODPA AND CONTROLEPA = ' '");
      nativeSql.setNamedParameter("IDIPROC", idiprocCorreto);
      nativeSql.setNamedParameter("CODPRODPA", params.codProd);
      rs = nativeSql.executeQuery();
      boolean existeCorreto = false;
      if (rs.next()) {
        existeCorreto = rs.getInt(1) > 0;
      }
      rs.close();
      rs = null;
      if (!existeCorreto) {
        java.sql.PreparedStatement ps = null;
        try {
          ps = jdbc.getConnection().prepareStatement(
              "UPDATE TPRIPA SET IDIPROC = ? WHERE IDIPROC = ? AND CODPRODPA = ? AND CONTROLEPA = ' '");
          ps.setBigDecimal(1, idiprocCorreto);
          ps.setBigDecimal(2, idProc);
          ps.setBigDecimal(3, params.codProd);
          ps.executeUpdate();
        } finally {
          if (ps != null) {
            ps.close();
          }
        }
      } else {
        java.sql.PreparedStatement ps = null;
        try {
          ps = jdbc.getConnection()
              .prepareStatement("DELETE FROM TPRIPA WHERE IDIPROC = ? AND CODPRODPA = ? AND CONTROLEPA = ' '");
          ps.setBigDecimal(1, idProc);
          ps.setBigDecimal(2, params.codProd);
          ps.executeUpdate();
        } finally {
          if (ps != null) {
            ps.close();
          }
        }
      }
    } finally {
      if (rs != null) {
        rs.close();
      }
      br.com.sankhya.jape.sql.NativeSql.releaseResources(nativeSql);
    }
  }

  public static class ParametrosOP {
    final String tipoOrdem;
    final BigDecimal codPlp;
    final BigDecimal codProd;
    final BigDecimal idProc;
    final BigDecimal tamLote;
    final BigDecimal codParcTerc;
    final String nrLote;
    final String romaneio;

    public ParametrosOP(String tipoOrdem, BigDecimal codPlp, BigDecimal codProd, BigDecimal idProc, BigDecimal tamLote,
        BigDecimal codParcTerc, String nrLote, String romaneio) {
      this.tipoOrdem = tipoOrdem;
      this.codPlp = codPlp;
      this.codProd = codProd;
      this.idProc = idProc;
      this.tamLote = tamLote;
      this.codParcTerc = codParcTerc;
      this.nrLote = nrLote;
      this.romaneio = romaneio;
    }
  }
}
