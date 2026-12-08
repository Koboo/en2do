package eu.koboo.en2do.mongodb.codec.types;

import eu.koboo.en2do.mongodb.codec.MapKeyCodec;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.bson.*;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;
import org.bson.codecs.configuration.CodecConfigurationException;

/**
 * Allows the usage of any {@link Codec} as {@link MapKeyCodec}, if the codec writes its value as string.
 *
 * @param <K> The type of the map key
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public final class StringMapKeyCodec<K> implements MapKeyCodec<K> {

    private static final String FIELD_NAME = "key";

    Class<K> keyClass;
    Codec<K> codec;

    @Override
    public Class<K> getKeyClass() {
        return keyClass;
    }

    @Override
    public String encode(K key) {
        BsonDocument document = new BsonDocument();
        try (BsonDocumentWriter writer = new BsonDocumentWriter(document)) {
            writer.writeStartDocument();
            writer.writeName(FIELD_NAME);
            codec.encode(writer, key, EncoderContext.builder().build());
            writer.writeEndDocument();
        }
        BsonValue value = document.get(FIELD_NAME);
        if (!value.isString()) {
            throw new CodecConfigurationException("Can't use " + keyClass.getName() + " as map key, because its codec " +
                "writes " + value.getBsonType() + " instead of a string. Register a MapKeyCodec for this class.");
        }
        return value.asString().getValue();
    }

    @Override
    public K decode(String name) {
        BsonDocument document = new BsonDocument(FIELD_NAME, new BsonString(name));
        try (BsonDocumentReader reader = new BsonDocumentReader(document)) {
            reader.readStartDocument();
            reader.readBsonType();
            reader.readName();
            return codec.decode(reader, DecoderContext.builder().build());
        }
    }
}
