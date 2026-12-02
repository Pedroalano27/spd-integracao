package br.ufg.inf.integrador.persistencia;

import br.ufg.inf.integrador.model.EstudanteCanonico;
import br.ufg.inf.integrador.model.MapeamentoID;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.jdbc.JdbcConnectionSource;
import com.j256.ormlite.support.ConnectionSource;
import com.j256.ormlite.table.TableUtils;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Persistência (SQLite) do modelo canônico e do mapeamento de ids do integrador. */
public class CanonicoStore implements AutoCloseable {

    private final ConnectionSource connectionSource;
    private final Dao<EstudanteCanonico, String> canonicos;
    private final Dao<MapeamentoID, String> mapeamentos;

    public CanonicoStore(String arquivoSqlite) {
        try {
            connectionSource = new JdbcConnectionSource("jdbc:sqlite:" + arquivoSqlite);
            TableUtils.createTableIfNotExists(connectionSource, EstudanteCanonico.class);
            TableUtils.createTableIfNotExists(connectionSource, MapeamentoID.class);
            canonicos = DaoManager.createDao(connectionSource, EstudanteCanonico.class);
            mapeamentos = DaoManager.createDao(connectionSource, MapeamentoID.class);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao abrir o banco do integrador", e);
        }
    }

    public Optional<MapeamentoID> mapeamentoPorIdSGA(String idSGA) {
        try {
            List<MapeamentoID> lista = mapeamentos.queryForEq("idSGA", idSGA);
            return lista.stream().findFirst();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public Optional<EstudanteCanonico> canonico(String idCanonico) {
        try {
            return Optional.ofNullable(canonicos.queryForId(idCanonico));
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public void salvar(EstudanteCanonico canonico) {
        try {
            canonicos.createOrUpdate(canonico);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public void salvar(MapeamentoID mapeamento) {
        try {
            mapeamentos.createOrUpdate(mapeamento);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public void remover(String idCanonico) {
        try {
            canonicos.deleteById(idCanonico);
            mapeamentos.deleteById(idCanonico);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public long totalCanonicos() {
        try {
            return canonicos.countOf();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void close() {
        try {
            connectionSource.close();
        } catch (Exception e) {
            // ignora
        }
    }
}
