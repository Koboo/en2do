package eu.koboo.en2do.mongodb.codec;

import java.util.function.Function;

/**
 * Converts the keys of a {@link java.util.Map} to strings and back,
 * because mongodb only supports strings as field names.
 * Implementations need to be thread-safe, because one instance is used for all operations.
 *
 * @param <K> The type of the map key
 */
public interface MapKeyCodec<K> {

    /**
     * @return The class of the map key
     */
    Class<K> getKeyClass();

    /**
     * @param key The map key
     * @return The field name, which is stored in the document. Different keys need different names.
     */
    String encode(K key);

    /**
     * @param name The field name, which is stored in the document
     * @return The map key
     */
    K decode(String name);

    /**
     * Creates a new codec using the given functions.
     *
     * @param keyClass The class of the map key
     * @param encoder  Converts the key to the field name
     * @param decoder  Converts the field name to the key
     * @param <K>      The type of the map key
     * @return The new created codec
     */
    static <K> MapKeyCodec<K> of(Class<K> keyClass, Function<K, String> encoder, Function<String, K> decoder) {
        return new MapKeyCodec<>() {
            @Override
            public Class<K> getKeyClass() {
                return keyClass;
            }

            @Override
            public String encode(K key) {
                return encoder.apply(key);
            }

            @Override
            public K decode(String name) {
                return decoder.apply(name);
            }
        };
    }
}
