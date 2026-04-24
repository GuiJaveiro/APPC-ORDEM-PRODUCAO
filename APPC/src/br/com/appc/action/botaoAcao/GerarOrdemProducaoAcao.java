package br.com.appc.action.botaoAcao;

import java.math.BigDecimal;
import java.util.Optional;

import br.com.appc.service.OrdemProducaoService;
import br.com.appc.service.OrdemProducaoService.ParametrosOP;
import br.com.appc.util.MessageHelper;
import br.com.sankhya.extensions.actionbutton.AcaoRotinaJava;
import br.com.sankhya.extensions.actionbutton.ContextoAcao;
import br.com.sankhya.jape.core.JapeSession;
import br.com.sankhya.jape.core.JapeSession.SessionHandle;
import br.com.sankhya.modelcore.MGEModelException;

public class GerarOrdemProducaoAcao implements AcaoRotinaJava {

    @Override
    public void doAction(ContextoAcao ctx) throws Exception {
        SessionHandle hnd = null;
        try {
            hnd = JapeSession.open();
            ParametrosOP params = validarEObterParametros(ctx);
            BigDecimal nroOP = new OrdemProducaoService().gerarOP(params);
            MessageHelper.mostrarSucesso(ctx, "OP gerada com sucesso. Nº OP: " + nroOP);
        } catch (MGEModelException e) {
            MessageHelper.mostrarErro(ctx, e.getMessage());
        } catch (Exception e) {
            MessageHelper.mostrarErro(ctx, Optional.ofNullable(e.getMessage())
                    .filter(m -> !m.isEmpty())
                    .orElse("Erro inesperado: " + e.getClass().getSimpleName()));
        } finally {
            JapeSession.close(hnd);
        }
    }

    private ParametrosOP validarEObterParametros(ContextoAcao ctx) throws MGEModelException {
        String tipoOrdem = Optional.ofNullable(ctx.getParam("TIPOOP"))
                .map(Object::toString)
                .orElse(null);

        BigDecimal codPlp = Optional.ofNullable(ctx.getParam("CODPLP"))
                .map(p -> new BigDecimal(p.toString()))
                .orElse(null);

        BigDecimal codProd = Optional.ofNullable(ctx.getParam("CODPRODPA"))
                .map(p -> new BigDecimal(p.toString()))
                .orElse(null);

        BigDecimal idProc = Optional.ofNullable(ctx.getParam("CODPRC"))
                .map(p -> new BigDecimal(p.toString()))
                .orElse(null);

        BigDecimal tamLote = Optional.ofNullable(ctx.getParam("QTDPRODUZIR"))
                .map(p -> new BigDecimal(p.toString()))
                .orElse(null);

        BigDecimal codParcTerc = Optional.ofNullable(ctx.getParam("CODPARCTERC"))
                .map(p -> new BigDecimal(p.toString()))
                .orElse(null);

        String nrLote = Optional.ofNullable(ctx.getParam("NRLOTE"))
                .map(Object::toString)
                .orElse(null);

        String romaneio = validRomOpcional(Optional.ofNullable(ctx.getParam("ROMANEIO"))
                .map(Object::toString)
                .orElse(null));

        if (tamLote != null && tamLote.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) != 0) {
            throw new MGEModelException("O tamanho do lote deve ser múltiplo de 1.0");
        }

        return new ParametrosOP(tipoOrdem, codPlp, codProd, idProc, tamLote, codParcTerc, nrLote, romaneio);
    }

    /** Romaneio opcional: vazio ignora; se informado, só dígitos e tamanho máximo. */
    private String validRomOpcional(String bruto) throws MGEModelException {
        if (bruto == null) {
            return null;
        }
        String t = bruto.trim();
        if (t.isEmpty()) {
            return null;
        }
        if (t.length() > 60) {
            throw new MGEModelException("Romaneio: no máximo 60 caracteres.");
        }
        if (!t.matches("\\d+")) {
            throw new MGEModelException("Romaneio: informe apenas números.");
        }
        return t;
    }
}

