package br.ufg.inf.spd.orm.persistencia;

import com.j256.ormlite.jdbc.JdbcConnectionSource;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;

public class ConexaoSqlite implements AutoCloseable {

    private final String caminhoBanco;
    private final ConnectionSource connectionSource;

    public ConexaoSqlite(String caminhoBanco) {
        this.caminhoBanco = caminhoBanco;
        try {
            String jdbcUrl = "jdbc:sqlite:" + caminhoBanco;
            this.connectionSource = new JdbcConnectionSource(jdbcUrl);
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao abrir conexao SQLite em " + caminhoBanco, e);
        }
    }

    public ConnectionSource getConnectionSource() {
        return connectionSource;
    }

    public String getCaminhoBanco() {
        return caminhoBanco;
    }

    @Override
    public void close() {
        try {
            connectionSource.close();
        } catch (Exception ignored) {
        }
    }
}
