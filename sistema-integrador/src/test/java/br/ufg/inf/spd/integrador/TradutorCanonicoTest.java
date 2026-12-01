package br.ufg.inf.spd.integrador;

import br.ufg.inf.spd.integrador.canonico.ParceiroCanonico;
import br.ufg.inf.spd.integrador.processador.TradutorCanonico;
import br.ufg.inf.spd.odm.documento.Destinatario;
import br.ufg.inf.spd.orm.dominio.Cliente;
import br.ufg.inf.spd.orm.dominio.SituacaoEntrega;
import br.ufg.inf.spd.orm.dominio.StatusConta;
import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TradutorCanonicoTest {

    private final TradutorCanonico tradutor = new TradutorCanonico();
    private final Gson gson = new Gson();

    @Test
    void deveTransformarClienteOrmEmParceiroCanonicoEDestinatarioOdm() {
        Cliente cliente = new Cliente(
                "Henrique Vasconcelos Duarte",
                "DOC-991.420/01",
                "2026-02-18",
                "CORPORATIVO",
                StatusConta.ATIVA
        );
        cliente.setId(15);

        ParceiroCanonico canonico = tradutor.clienteOrmParaCanonico(gson.toJson(cliente), null);

        assertNotNull(canonico.getIdCanonico());
        assertEquals("Henrique", canonico.getPrimeiroNome());
        assertEquals("Vasconcelos Duarte", canonico.getSobrenome());
        assertEquals("DOC99142001", canonico.getDocumentoNormalizado());
        assertTrue(canonico.isHabilitadoExpedicao());

        Destinatario destinatario = tradutor.canonicoParaDestinatarioOdm(canonico, null);
        assertEquals("Henrique", destinatario.getPrimeiroNome());
        assertEquals("Vasconcelos Duarte", destinatario.getSobrenome());
        assertEquals("DOC99142001", destinatario.getDocumentoBase());
        assertEquals("DEDICADA_PRIORITARIA", destinatario.getModalidadeAtendimento());
        assertTrue(destinatario.isAptoDespacho());
        assertEquals("SEM_OCORRENCIA", destinatario.getOcorrenciaLogistica());
    }

    @Test
    void devePreservarAtributosExclusivosDoOrmAoTraduzirDeOdmParaOrmViaModeloCanonico() {
        Cliente original = new Cliente(
                "Patricia Nogueira",
                "DOC-774.310-5",
                "2025-09-12",
                "ATACADO",
                StatusConta.ATIVA
        );
        ParceiroCanonico baseCanonica = tradutor.clienteOrmParaCanonico(gson.toJson(original), null);

        Destinatario alteracaoOdm = new Destinatario(
                "Patricia",
                "Nogueira",
                "DOC7743105",
                "DEDICADA_PRIORITARIA",
                true,
                "BLOQUEIO_ROTA"
        );
        alteracaoOdm.setId("674b9f00a1");

        ParceiroCanonico atualizado = tradutor.destinatarioOdmParaCanonico(gson.toJson(alteracaoOdm), baseCanonica);
        Cliente clienteResultante = tradutor.canonicoParaClienteOrm(atualizado, 42);

        assertEquals(42, clienteResultante.getId());
        assertEquals("2025-09-12", clienteResultante.getDataCadastro());
        assertEquals("DOC-774.310-5", clienteResultante.getCodigoFiscal());
        assertEquals("ATACADO", clienteResultante.getCategoriaComercial());
        assertEquals(SituacaoEntrega.RETIDA, clienteResultante.getSituacaoEntrega());
    }
}
