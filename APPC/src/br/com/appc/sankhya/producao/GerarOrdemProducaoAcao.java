package br.com.appc.sankhya.producao;

import br.com.sankhya.extensions.actionbutton.AcaoRotinaJava;
import br.com.sankhya.extensions.actionbutton.ContextoAcao;

public class GerarOrdemProducaoAcao implements AcaoRotinaJava {

    private final br.com.appc.action.botaoAcao.GerarOrdemProducaoAcao delegate = new br.com.appc.action.botaoAcao.GerarOrdemProducaoAcao();

    @Override
    public void doAction(ContextoAcao ctx) throws Exception {
        delegate.doAction(ctx);
    }
}

