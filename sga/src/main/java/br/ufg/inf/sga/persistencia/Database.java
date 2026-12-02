package br.ufg.inf.sga.persistencia;

import com.j256.ormlite.jdbc.JdbcConnectionSource;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;

/** Conexão com o banco SQLite do SGA. */
public class Database implements AutoCloseable {

    private final ConnectionSource connectionSource;

    public Database(String arquivoSqlite) {
        try {
            this.connectionSource = new JdbcConnectionSource("jdbc:sqlite:" + arquivoSqlite);
        } catch (SQLException e) {
            throw new IllegalStateException("Não foi possível abrir o banco " + arquivoSqlite, e);
        }
    }

    public ConnectionSource getConnection() {
        return connectionSource;
    }

    @Override
    public void close() {
        try {
            connectionSource.close();
        } catch (Exception e) {
            // ignora erro ao fechar
        }
    }
}
