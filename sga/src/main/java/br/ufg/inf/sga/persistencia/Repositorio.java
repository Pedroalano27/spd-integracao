package br.ufg.inf.sga.persistencia;

import br.ufg.inf.publicador.CrudOperation;
import br.ufg.inf.publicador.RedisPublisher;
import com.google.gson.Gson;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.table.TableUtils;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Repositório genérico (CRUD) sobre o ORM. Após cada escrita bem-sucedida,
 * publica um evento no canal Pub/Sub do Redis (se houver publicador configurado).
 */
public class Repositorio<T, ID> {

    private final Class<T> entityClass;
    private final Dao<T, ID> dao;
    private final RedisPublisher publisher;
    private final Gson gson = new Gson();
    private boolean enableCrudPublishing = true;

    public Repositorio(Database database, Class<T> entityClass, RedisPublisher publisher) {
        this.entityClass = entityClass;
        this.publisher = publisher;
        try {
            TableUtils.createTableIfNotExists(database.getConnection(), entityClass);
            this.dao = DaoManager.createDao(database.getConnection(), entityClass);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao preparar a tabela de " + entityClass.getSimpleName(), e);
        }
    }

    public void setEnableCrudPublishing(boolean enable) {
        this.enableCrudPublishing = enable;
    }

    public T create(T entity) {
        executar(() -> dao.create(entity));
        publish(CrudOperation.OperationType.CREATE, entity);
        return entity;
    }

    public T update(T entity) {
        executar(() -> dao.update(entity));
        publish(CrudOperation.OperationType.UPDATE, entity);
        return entity;
    }

    public void delete(T entity) {
        executar(() -> dao.delete(entity));
        publish(CrudOperation.OperationType.DELETE, entity);
    }

    public T loadFromId(ID id) {
        try {
            return dao.queryForId(id);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public List<T> loadAll() {
        try {
            return dao.queryForAll();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private interface Acao { void run() throws SQLException; }

    private void executar(Acao acao) {
        try {
            acao.run();
        } catch (SQLException e) {
            throw new IllegalStateException("Erro de persistência: " + e.getMessage(), e);
        }
    }

    private void publish(CrudOperation.OperationType tipo, T entity) {
        if (!enableCrudPublishing || publisher == null) {
            return;
        }
        try {
            CrudOperation op = new CrudOperation(
                    entityClass.getSimpleName(), tipo, CrudOperation.Source.ORM,
                    gson.toJson(entity),
                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            publisher.publishOperation(op);
            System.out.println("📢 Evento publicado: " + tipo + " " + entityClass.getSimpleName());
        } catch (Exception e) {
            // a escrita local já foi concluída; a falha de publicação não a desfaz
            System.err.println("⚠️  Erro ao publicar operação no Redis: " + e.getMessage());
        }
    }
}
