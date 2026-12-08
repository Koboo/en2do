package eu.koboo.en2do.mongodb.codec.types;

import eu.koboo.en2do.mongodb.codec.MapKeyCodec;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import lombok.extern.java.Log;
import org.bson.BsonReader;
import org.bson.BsonType;
import org.bson.BsonWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;
import org.bson.codecs.configuration.CodecConfigurationException;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * This codec is used to allow different types as map keys, because
 * mongodb pojo-codec only supports strings as map keys.
 * The keys are converted by a {@link MapKeyCodec}.
 *
 * @param <K> The type of the key of the generic map
 * @param <T> The type of the value of the generic map
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Log
public final class GenericMapCodec<K, T> implements Codec<Map<K, T>> {

    @Getter
    Class<Map<K, T>> encoderClass;
    MapKeyCodec<K> keyCodec;
    Codec<T> valueCodec;

    public GenericMapCodec(Class<Map<K, T>> encoderClass, MapKeyCodec<K> keyCodec, Codec<T> valueCodec) {
        this.encoderClass = encoderClass;
        this.keyCodec = keyCodec;
        this.valueCodec = valueCodec;
    }

    /**
     * @param writer         the BSON writer to encode into
     * @param map            the value to encode
     * @param encoderContext the encoder context
     * @see org.bson.codecs.Encoder
     */
    @Override
    public void encode(BsonWriter writer, Map<K, T> map, EncoderContext encoderContext) {
        try {
            writer.writeStartDocument();
            for (Map.Entry<K, T> entry : map.entrySet()) {
                writer.writeName(keyCodec.encode(entry.getKey()));
                T value = entry.getValue();
                if (value == null) {
                    writer.writeNull();
                } else {
                    valueCodec.encode(writer, value, encoderContext);
                }
            }
        } catch (Exception e) {
            log.log(Level.SEVERE, "Failed to encode map: " + map, e);
            throw new IllegalArgumentException(e);
        }
        writer.writeEndDocument();
    }

    /**
     * @param reader  the BSON reader
     * @param context the decoder context
     * @return The decoded map instance
     * @see org.bson.codecs.Decoder
     */
    @Override
    public Map<K, T> decode(BsonReader reader, DecoderContext context) {
        reader.readStartDocument();
        Map<K, T> map = getInstance();
        while (!BsonType.END_OF_DOCUMENT.equals(reader.readBsonType())) {
            K key = keyCodec.decode(reader.readName());
            T value = null;
            if (BsonType.NULL.equals(reader.getCurrentBsonType())) {
                reader.readNull();
            } else {
                value = valueCodec.decode(reader, context);
            }
            map.put(key, value);
        }
        reader.readEndDocument();
        return map;
    }

    /**
     * Used to get a new instance of the saved map.
     *
     * @return The new created map instance.
     */
    private Map<K, T> getInstance() {
        if (encoderClass.isInterface()) {
            return new HashMap<>();
        }
        try {
            return encoderClass.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new CodecConfigurationException(e.getMessage(), e);
        }
    }
}
