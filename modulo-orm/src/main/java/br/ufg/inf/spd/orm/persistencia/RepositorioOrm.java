package br.ufg.inf.spd.orm.persistencia;

import br.ufg.inf.spd.orm.eventos.EmissorEvento;
import br.ufg.inf.spd.orm.eventos.EventoDominio;
import br.ufg.inf.spd.orm.eventos.OrigemPersistencia;
import br.ufg.inf.spd.orm.eventos.PublicadorRedisOrm;
import br.ufg.inf.spd.orm.eventos.TipoOperacao;
import com.google.gson.Gson;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.table.TableUtils;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class RepositorioOrm<T, ID> {

    private final Dao<T, ID> dao;
    private final Class<T> classeEntidade;
    private final EmissorEvento emissorEvento;
    private final Gson gson = new Gson();
    private boolean publicacaoAtiva;

    public RepositorioOrm(ConexaoSqlite conexao, Class<T> classeEntidade) {
        this(conexao, classeEntidade, new PublicadorRedisOrm(), true);
    }

    public RepositorioOrm(ConexaoSqlite conexao, Class<T> classeEntidade, boolean publicacaoAtiva) {
        this(conexao, classeEntidade, publicacaoAtiva ? new PublicadorRedisOrm() : evento -> {}, publicacaoAtiva);
    }

    public RepositorioOrm(ConexaoSqlite conexao, Class<T> classeEntidade, EmissorEvento emissorEvento, boolean publicacaoAtiva) {
        this.classeEntidade = classeEntidade;
        this.emissorEvento = emissorEvento;
        this.publicacaoAtiva = publicacaoAtiva;
        try {
            this.dao = DaoManager.createDao(conexao.getConnectionSource(), classeEntidade);
            TableUtils.createTableIfNotExists(conexao.getConnectionSource(), classeEntidade);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao inicializar DAO para " + classeEntidade.getSimpleName(), e);
        }
    }

    public T salvar(T entidade) {
        try {
            int linhas = dao.create(entidade);
            if (linhas == 0) {
                throw new IllegalStateException("Nenhum registro inserido para " + classeEntidade.getSimpleName());
            }
            notificarSeAtivo(TipoOperacao.CREATE, entidade);
            return entidade;
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao inserir " + classeEntidade.getSimpleName(), e);
        }
    }

    public T atualizar(T entidade) {
        try {
            dao.update(entidade);
            notificarSeAtivo(TipoOperacao.UPDATE, entidade);
            return entidade;
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao atualizar " + classeEntidade.getSimpleName(), e);
        }
    }

    public void salvarOuAtualizar(T entidade) {
        try {
            Dao.CreateOrUpdateStatus status = dao.createOrUpdate(entidade);
            if (status.isCreated()) {
                notificarSeAtivo(TipoOperacao.CREATE, entidade);
            } else if (status.isUpdated()) {
                notificarSeAtivo(TipoOperacao.UPDATE, entidade);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Falha em createOrUpdate para " + classeEntidade.getSimpleName(), e);
        }
    }

    public void remover(T entidade) {
        try {
            dao.delete(entidade);
            notificarSeAtivo(TipoOperacao.DELETE, entidade);
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao remover " + classeEntidade.getSimpleName(), e);
        }
    }

    public void removerPorId(ID id) {
        buscarPorId(id).ifPresent(this::remover);
    }

    public Optional<T> buscarPorId(ID id) {
        try {
            return Optional.ofNullable(dao.queryForId(id));
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao consultar ID em " + classeEntidade.getSimpleName(), e);
        }
    }

    public List<T> buscarPorCampo(String campo, Object valor) {
        try {
            return dao.queryForEq(campo, valor);
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao consultar campo '" + campo + "' em " + classeEntidade.getSimpleName(), e);
        }
    }

    public List<T> listarTodos() {
        try {
            return dao.queryForAll();
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao listar registros de " + classeEntidade.getSimpleName(), e);
        }
    }

    public boolean isPublicacaoAtiva() {
        return publicacaoAtiva;
    }

    public void setPublicacaoAtiva(boolean publicacaoAtiva) {
        this.publicacaoAtiva = publicacaoAtiva;
    }

    private void notificarSeAtivo(TipoOperacao operacao, T entidade) {
        if (!publicacaoAtiva || emissorEvento == null) {
            return;
        }
        EventoDominio evento = new EventoDominio(
                classeEntidade.getSimpleName(),
                operacao,
                OrigemPersistencia.ORM,
                gson.toJson(entidade)
        );
        emissorEvento.emitir(evento);
    }
}
