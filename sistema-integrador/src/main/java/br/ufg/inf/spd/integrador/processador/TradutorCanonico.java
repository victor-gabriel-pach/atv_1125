package br.ufg.inf.spd.integrador.processador;

import br.ufg.inf.spd.integrador.canonico.ParceiroCanonico;
import br.ufg.inf.spd.odm.documento.Destinatario;
import br.ufg.inf.spd.orm.dominio.Cliente;
import br.ufg.inf.spd.orm.dominio.SituacaoEntrega;
import br.ufg.inf.spd.orm.dominio.StatusConta;
import com.google.gson.Gson;

import java.util.Locale;
import java.util.UUID;

public class TradutorCanonico {

    private final Gson gson = new Gson();

    public String normalizarDocumento(String bruto) {
        if (bruto == null) {
            return "";
        }
        return bruto.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    public String[] separarNomeCompleto(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.trim().isEmpty()) {
            return new String[]{"", ""};
        }
        String[] partes = nomeCompleto.trim().split("\\s+", 2);
        String primeiro = partes[0];
        String sobrenome = partes.length > 1 ? partes[1] : "";
        return new String[]{primeiro, sobrenome};
    }

    public ParceiroCanonico clienteOrmParaCanonico(String clienteJson, ParceiroCanonico baseExistente) {
        Cliente cliente = gson.fromJson(clienteJson, Cliente.class);
        String[] nomes = separarNomeCompleto(cliente.getNomeCompleto());

        ParceiroCanonico canonico = baseExistente != null ? baseExistente : new ParceiroCanonico();
        if (canonico.getIdCanonico() == null || canonico.getIdCanonico().isBlank()) {
            canonico.setIdCanonico(UUID.randomUUID().toString());
        }

        canonico.setPrimeiroNome(nomes[0]);
        canonico.setSobrenome(nomes[1]);
        canonico.setNomeCompleto(cliente.getNomeCompleto() != null ? cliente.getNomeCompleto().trim() : "");
        canonico.setDocumentoOriginal(cliente.getCodigoFiscal());
        canonico.setDocumentoNormalizado(normalizarDocumento(cliente.getCodigoFiscal()));
        canonico.setDataCadastro(cliente.getDataCadastro());
        canonico.setSegmentoComercial(cliente.getCategoriaComercial() != null ? cliente.getCategoriaComercial() : "PADRAO");

        StatusConta statusConta = cliente.getStatusConta() != null ? cliente.getStatusConta() : StatusConta.ATIVA;
        canonico.setStatusComercial(statusConta.name());
        canonico.setHabilitadoExpedicao(statusConta == StatusConta.ATIVA);

        SituacaoEntrega situacaoEntrega = cliente.getSituacaoEntrega() != null
                ? cliente.getSituacaoEntrega()
                : SituacaoEntrega.REGULAR;
        canonico.setStatusLogistico(situacaoEntrega.name());

        return canonico;
    }

    public Destinatario canonicoParaDestinatarioOdm(ParceiroCanonico canonico, String idOdmExistente) {
        Destinatario destinatario = new Destinatario();
        if (idOdmExistente != null && !idOdmExistente.isBlank()) {
            destinatario.setId(idOdmExistente);
        }
        destinatario.setPrimeiroNome(canonico.getPrimeiroNome());
        destinatario.setSobrenome(canonico.getSobrenome());
        destinatario.setDocumentoBase(canonico.getDocumentoNormalizado());
        destinatario.setModalidadeAtendimento(mapearSegmentoParaModalidade(canonico.getSegmentoComercial()));
        destinatario.setAptoDespacho(canonico.isHabilitadoExpedicao());
        destinatario.setOcorrenciaLogistica(mapearStatusLogisticoParaOcorrenciaOdm(canonico.getStatusLogistico()));
        return destinatario;
    }

    public ParceiroCanonico destinatarioOdmParaCanonico(String destinatarioJson, ParceiroCanonico baseExistente) {
        Destinatario dest = gson.fromJson(destinatarioJson, Destinatario.class);

        ParceiroCanonico canonico = baseExistente != null ? baseExistente : new ParceiroCanonico();
        if (canonico.getIdCanonico() == null || canonico.getIdCanonico().isBlank()) {
            canonico.setIdCanonico(UUID.randomUUID().toString());
        }

        String primeiro = dest.getPrimeiroNome() != null ? dest.getPrimeiroNome().trim() : "";
        String sobrenome = dest.getSobrenome() != null ? dest.getSobrenome().trim() : "";
        String nomeReconstruido = sobrenome.isEmpty() ? primeiro : (primeiro + " " + sobrenome);

        canonico.setPrimeiroNome(primeiro);
        canonico.setSobrenome(sobrenome);
        canonico.setNomeCompleto(nomeReconstruido);
        canonico.setDocumentoNormalizado(normalizarDocumento(dest.getDocumentoBase()));
        if (canonico.getDocumentoOriginal() == null || canonico.getDocumentoOriginal().isBlank()) {
            canonico.setDocumentoOriginal(dest.getDocumentoBase());
        }

        canonico.setSegmentoComercial(mapearModalidadeParaSegmento(dest.getModalidadeAtendimento(), canonico.getSegmentoComercial()));
        canonico.setHabilitadoExpedicao(dest.isAptoDespacho());

        if (canonico.getStatusComercial() == null || canonico.getStatusComercial().isBlank()) {
            canonico.setStatusComercial(dest.isAptoDespacho() ? StatusConta.ATIVA.name() : StatusConta.SUSPENSA.name());
        } else if (!dest.isAptoDespacho() && StatusConta.ATIVA.name().equals(canonico.getStatusComercial())) {
            canonico.setStatusComercial(StatusConta.SUSPENSA.name());
        }

        canonico.setStatusLogistico(mapearOcorrenciaOdmParaStatusLogistico(dest.getOcorrenciaLogistica()));
        return canonico;
    }

    public Cliente canonicoParaClienteOrm(ParceiroCanonico canonico, Integer idOrmExistente) {
        Cliente cliente = new Cliente();
        cliente.setId(idOrmExistente);
        cliente.setNomeCompleto(canonico.getNomeCompleto());
        cliente.setCodigoFiscal(
                canonico.getDocumentoOriginal() != null && !canonico.getDocumentoOriginal().isBlank()
                        ? canonico.getDocumentoOriginal()
                        : canonico.getDocumentoNormalizado()
        );
        cliente.setDataCadastro(canonico.getDataCadastro());
        cliente.setCategoriaComercial(canonico.getSegmentoComercial());

        StatusConta statusConta;
        try {
            statusConta = StatusConta.valueOf(canonico.getStatusComercial());
        } catch (Exception e) {
            statusConta = canonico.isHabilitadoExpedicao() ? StatusConta.ATIVA : StatusConta.SUSPENSA;
        }
        cliente.setStatusConta(statusConta);

        SituacaoEntrega situacao;
        try {
            situacao = SituacaoEntrega.valueOf(canonico.getStatusLogistico());
        } catch (Exception e) {
            situacao = SituacaoEntrega.REGULAR;
        }
        cliente.setSituacaoEntrega(situacao);
        return cliente;
    }

    private String mapearSegmentoParaModalidade(String segmento) {
        if (segmento == null) {
            return "ENTREGA_PADRAO";
        }
        return switch (segmento.toUpperCase(Locale.ROOT)) {
            case "CORPORATIVO", "ATACADO" -> "DEDICADA_PRIORITARIA";
            case "VAREJO" -> "ENTREGA_PADRAO";
            default -> segmento.toUpperCase(Locale.ROOT);
        };
    }

    private String mapearModalidadeParaSegmento(String modalidade, String segmentoAnterior) {
        if (segmentoAnterior != null && !segmentoAnterior.isBlank()) {
            return segmentoAnterior;
        }
        if (modalidade == null) {
            return "VAREJO";
        }
        return switch (modalidade.toUpperCase(Locale.ROOT)) {
            case "DEDICADA_PRIORITARIA" -> "CORPORATIVO";
            case "ENTREGA_PADRAO" -> "VAREJO";
            default -> modalidade;
        };
    }

    private String mapearStatusLogisticoParaOcorrenciaOdm(String statusLogistico) {
        if (statusLogistico == null) {
            return "SEM_OCORRENCIA";
        }
        return switch (statusLogistico.toUpperCase(Locale.ROOT)) {
            case "ENDERECO_PENDENTE" -> "REVISAO_ENDERECO";
            case "RETIDA" -> "BLOQUEIO_ROTA";
            default -> "SEM_OCORRENCIA";
        };
    }

    private String mapearOcorrenciaOdmParaStatusLogistico(String ocorrenciaOdm) {
        if (ocorrenciaOdm == null) {
            return SituacaoEntrega.REGULAR.name();
        }
        return switch (ocorrenciaOdm.toUpperCase(Locale.ROOT)) {
            case "REVISAO_ENDERECO" -> SituacaoEntrega.ENDERECO_PENDENTE.name();
            case "BLOQUEIO_ROTA" -> SituacaoEntrega.RETIDA.name();
            default -> SituacaoEntrega.REGULAR.name();
        };
    }
}
