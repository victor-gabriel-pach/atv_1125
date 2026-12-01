package br.ufg.inf.spd.integrador.canonico;

import br.ufg.inf.spd.orm.persistencia.ConexaoSqlite;
import br.ufg.inf.spd.orm.persistencia.RepositorioOrm;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class CatalogoCanonico implements AutoCloseable {

    private final ConexaoSqlite conexao;
    private final RepositorioOrm<ParceiroCanonico, String> parceiroRepo;
    private final RepositorioOrm<VinculoIdentidade, String> vinculoRepo;

    public CatalogoCanonico(String caminhoBanco) {
        this.conexao = new ConexaoSqlite(caminhoBanco);
        // Desativa publicacao para nao emitir eventos internos do integrador no Redis
        this.parceiroRepo = new RepositorioOrm<>(conexao, ParceiroCanonico.class, false);
        this.vinculoRepo = new RepositorioOrm<>(conexao, VinculoIdentidade.class, false);
    }

    public Optional<VinculoIdentidade> buscarPorIdOrm(String idOrm) {
        if (idOrm == null || idOrm.isBlank()) {
            return Optional.empty();
        }
        return vinculoRepo.buscarPorCampo("idOrm", idOrm).stream().findFirst();
    }

    public Optional<VinculoIdentidade> buscarPorIdOdm(String idOdm) {
        if (idOdm == null || idOdm.isBlank()) {
            return Optional.empty();
        }
        return vinculoRepo.buscarPorCampo("idOdm", idOdm).stream().findFirst();
    }

    public Optional<VinculoIdentidade> buscarPorDocumento(String documentoNormalizado) {
        if (documentoNormalizado == null || documentoNormalizado.isBlank()) {
            return Optional.empty();
        }
        return vinculoRepo.buscarPorCampo("documentoNormalizado", documentoNormalizado).stream().findFirst();
    }

    public Optional<ParceiroCanonico> buscarCanonicoPorId(String idCanonico) {
        if (idCanonico == null || idCanonico.isBlank()) {
            return Optional.empty();
        }
        return parceiroRepo.buscarPorId(idCanonico);
    }

    public VinculoIdentidade registrarSincronizacao(ParceiroCanonico canonico, String idOrm, String idOdm) {
        parceiroRepo.salvarOuAtualizar(canonico);

        VinculoIdentidade vinculo = vinculoRepo.buscarPorId(canonico.getIdCanonico())
                .orElseGet(VinculoIdentidade::new);
        vinculo.setIdCanonico(canonico.getIdCanonico());
        if (idOrm != null && !idOrm.isBlank()) {
            vinculo.setIdOrm(idOrm);
        }
        if (idOdm != null && !idOdm.isBlank()) {
            vinculo.setIdOdm(idOdm);
        }
        vinculo.setDocumentoNormalizado(canonico.getDocumentoNormalizado());
        vinculo.setUltimaSincronizacao(Instant.now().toString());

        vinculoRepo.salvarOuAtualizar(vinculo);
        return vinculo;
    }

    public void removerPorIdCanonico(String idCanonico) {
        if (idCanonico == null || idCanonico.isBlank()) {
            return;
        }
        vinculoRepo.removerPorId(idCanonico);
        parceiroRepo.removerPorId(idCanonico);
    }

    public List<ParceiroCanonico> listarCanonicos() {
        return parceiroRepo.listarTodos();
    }

    public List<VinculoIdentidade> listarVinculos() {
        return vinculoRepo.listarTodos();
    }

    @Override
    public void close() {
        conexao.close();
    }
}
