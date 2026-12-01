package br.ufg.inf.spd.odm;

import br.ufg.inf.spd.odm.controller.DestinatarioController;
import br.ufg.inf.spd.odm.documento.Destinatario;
import br.ufg.inf.spd.odm.eventos.PublicadorRedisOdm;
import br.ufg.inf.spd.odm.repositorio.DestinatarioRepository;
import br.ufg.inf.spd.odm.servico.DestinatarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class DestinatarioServiceTest {

    private DestinatarioRepository repository;
    private PublicadorRedisOdm publicador;
    private DestinatarioController controller;

    @BeforeEach
    void configurar() {
        repository = Mockito.mock(DestinatarioRepository.class);
        publicador = Mockito.mock(PublicadorRedisOdm.class);
        DestinatarioService service = new DestinatarioService(repository, publicador);
        controller = new DestinatarioController(service);
    }

    @Test
    void deveSalvarSemRepublicarEventoQuandoOrigemForSincronizada() {
        when(repository.findByDocumentoBase("2026001")).thenReturn(Optional.empty());
        when(repository.save(any(Destinatario.class))).thenAnswer(inv -> {
            Destinatario arg = inv.getArgument(0);
            arg.setId("674b9a1f001");
            return arg;
        });

        Destinatario entrada = new Destinatario("Mariana", "Ferreira Costa", "2026001", "CORPORATIVO", true, null);
        Destinatario salvo = controller.salvar(entrada, true);

        assertEquals("674b9a1f001", salvo.getId());
        assertEquals("SEM_OCORRENCIA", salvo.getOcorrenciaLogistica());
        verifyNoInteractions(publicador);
    }

    @Test
    void devePublicarEventoUpdateQuandoAlteracaoOcorrerDiretamenteNoOdm() {
        Destinatario existente = new Destinatario("Mariana", "Ferreira Costa", "2026001", "CORPORATIVO", true, "SEM_OCORRENCIA");
        existente.setId("674b9a1f001");

        when(repository.findById("674b9a1f001")).thenReturn(Optional.of(existente));
        when(repository.save(any(Destinatario.class))).thenAnswer(inv -> inv.getArgument(0));

        Destinatario alteracao = new Destinatario();
        alteracao.setAptoDespacho(true);
        alteracao.setOcorrenciaLogistica("REVISAO_ENDERECO");

        Destinatario atualizado = controller.atualizar("674b9a1f001", alteracao, false);

        assertEquals("REVISAO_ENDERECO", atualizado.getOcorrenciaLogistica());
        verify(publicador, times(1)).publicar(eq("Destinatario"), eq("UPDATE"), any(Destinatario.class));
    }

    @Test
    void deveGarantirIdempotenciaReaproveitandoIdQuandoDocumentoBaseJaExistir() {
        Destinatario jaCadastrado = new Destinatario("Carlos", "Almeida", "2026002", "VAREJO", true, "SEM_OCORRENCIA");
        jaCadastrado.setId("674b9a1f002");

        when(repository.findByDocumentoBase("2026002")).thenReturn(Optional.of(jaCadastrado));
        when(repository.save(any(Destinatario.class))).thenAnswer(inv -> inv.getArgument(0));

        Destinatario reenvio = new Destinatario("Carlos", "Eduardo Almeida", "2026002", "VAREJO", true, "SEM_OCORRENCIA");
        Destinatario resultado = controller.salvar(reenvio, true);

        assertEquals("674b9a1f002", resultado.getId());
        assertEquals("Eduardo Almeida", resultado.getSobrenome());
    }
}
