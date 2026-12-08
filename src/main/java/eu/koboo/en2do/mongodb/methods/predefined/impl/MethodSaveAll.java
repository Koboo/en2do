package eu.koboo.en2do.mongodb.methods.predefined.impl;

import com.mongodb.bulk.BulkWriteResult;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.WriteModel;
import eu.koboo.en2do.mongodb.RepositoryData;
import eu.koboo.en2do.mongodb.methods.predefined.GlobalPredefinedMethod;
import eu.koboo.en2do.repository.Repository;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.bson.conversions.Bson;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public final class MethodSaveAll extends GlobalPredefinedMethod {

    ReplaceOptions replaceOptions;

    public MethodSaveAll() {
        super("saveAll");
        this.replaceOptions = new ReplaceOptions().upsert(true);
    }

    @Override
    public <E, ID, R extends Repository<E, ID>> Object handle(RepositoryData<E, ID, R> repositoryData,
                                                              Method method, Object[] arguments) throws Exception {
        MongoCollection<E> entityCollection = repositoryData.getEntityCollection();
        Collection<E> entityList = repositoryData.getMapping().asEntityCollection(arguments[0]);
        // "bulkWrite" doesn't allow an empty list.
        if (entityList.isEmpty()) {
            return true;
        }
        List<WriteModel<E>> writeModels = new ArrayList<>(entityList.size());
        for (E entity : entityList) {
            ID uniqueId = repositoryData.getMapping().getIdFromEntity(entity);
            Bson idFilter = createBsonIdFilter(uniqueId);
            // Replaces the existing document or inserts a new document, if it doesn't exist.
            writeModels.add(new ReplaceOneModel<>(idFilter, entity, replaceOptions));
        }
        // The default is an ordered write, so the last entity wins if a unique identifier occurs multiple times.
        BulkWriteResult bulkWriteResult = entityCollection.bulkWrite(writeModels);
        return bulkWriteResult.wasAcknowledged();
    }
}
