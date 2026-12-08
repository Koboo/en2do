package eu.koboo.en2do.mongodb.codec;

import eu.koboo.en2do.mongodb.codec.types.ClassCodec;
import eu.koboo.en2do.mongodb.codec.types.GenericMapCodec;
import eu.koboo.en2do.mongodb.codec.types.StringConversionCodec;
import eu.koboo.en2do.mongodb.codec.types.StringMapKeyCodec;
import eu.koboo.en2do.mongodb.codec.types.ZonedDateTimeCodec;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.java.Log;
import org.bson.codecs.Codec;
import org.bson.codecs.pojo.PropertyCodecProvider;
import org.bson.codecs.pojo.PropertyCodecRegistry;
import org.bson.codecs.pojo.TypeWithTypeParameters;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/**
 * This codec provider enables the usage of the en2do custom codecs and adds them to the CodecRegistry.
 */
@Log
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public final class InternalPropertyCodecProvider implements PropertyCodecProvider {

    Map<Class<?>, Codec<?>> customCodecRegistry;
    Map<Class<?>, MapKeyCodec<?>> mapKeyCodecRegistry;

    public InternalPropertyCodecProvider() {
        this.customCodecRegistry = new LinkedHashMap<>();
        registerCodec(new ClassCodec());
        registerCodec(new ZonedDateTimeCodec());
        registerCodec(new StringConversionCodec<>(URI.class, URI::toString, URI::create));
        registerCodec(new StringConversionCodec<>(Locale.class, Locale::toLanguageTag, Locale::forLanguageTag));
        registerCodec(new StringConversionCodec<>(Currency.class, Currency::getCurrencyCode, Currency::getInstance));
        registerCodec(new StringConversionCodec<>(ZoneId.class, ZoneId::getId, ZoneId::of));
        registerCodec(new StringConversionCodec<>(Path.class, Path::toString, Path::of));
        registerCodec(new StringConversionCodec<>(Duration.class, Duration::toString, Duration::parse));

        this.mapKeyCodecRegistry = new LinkedHashMap<>();
        registerMapKeyCodec(MapKeyCodec.of(String.class, key -> key, name -> name));
        registerMapKeyCodec(MapKeyCodec.of(UUID.class, UUID::toString, UUID::fromString));
        registerMapKeyCodec(MapKeyCodec.of(Byte.class, Object::toString, Byte::valueOf));
        registerMapKeyCodec(MapKeyCodec.of(Short.class, Object::toString, Short::valueOf));
        registerMapKeyCodec(MapKeyCodec.of(Integer.class, Object::toString, Integer::valueOf));
        registerMapKeyCodec(MapKeyCodec.of(Long.class, Object::toString, Long::valueOf));
        registerMapKeyCodec(MapKeyCodec.of(Float.class, Object::toString, Float::valueOf));
        registerMapKeyCodec(MapKeyCodec.of(Double.class, Object::toString, Double::valueOf));
        registerMapKeyCodec(MapKeyCodec.of(BigDecimal.class, BigDecimal::toString, BigDecimal::new));
        registerMapKeyCodec(MapKeyCodec.of(ObjectId.class, ObjectId::toHexString, ObjectId::new));
        registerMapKeyCodec(MapKeyCodec.of(Instant.class, Instant::toString, Instant::parse));
        registerMapKeyCodec(MapKeyCodec.of(LocalDate.class, LocalDate::toString, LocalDate::parse));
    }

    public <T> void registerCodec(Codec<T> typeCodec) {
        this.customCodecRegistry.put(typeCodec.getEncoderClass(), typeCodec);
    }

    public <K> void registerMapKeyCodec(MapKeyCodec<K> mapKeyCodec) {
        this.mapKeyCodecRegistry.put(mapKeyCodec.getKeyClass(), mapKeyCodec);
    }

    /**
     * @param type     the class and bound type parameters for which to get a Codec
     * @param registry the registry to use for resolving dependent Codec instances
     * @param <T>      The type of the codec
     * @return The codec from the type
     * @see PropertyCodecProvider
     */
    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public <T> Codec<T> get(TypeWithTypeParameters<T> type, PropertyCodecRegistry registry) {
        Class<T> typeClass = type.getType();
        List<? extends TypeWithTypeParameters<?>> typeParameters = type.getTypeParameters();

        if (Map.class.isAssignableFrom(typeClass) && typeParameters.size() == 2) {
            return new GenericMapCodec(typeClass, getMapKeyCodec(typeParameters.get(0), registry),
                registry.get(typeParameters.get(1)));
        }
        Codec<?> codec = customCodecRegistry.get(typeClass);
        if (codec != null) {
            return (Codec<T>) codec;
        }
        return null;
    }

    /**
     * Searches the codec for the given map key type in this order:
     * 1. The registered {@link MapKeyCodec}
     * 2. The name of the constant, if the type is an enum
     * 3. The {@link Codec} of the type, which needs to write a string
     *
     * @param keyType  the type of the map key
     * @param registry the registry to use for resolving the codec of the key type
     * @param <K>      The type of the map key
     * @return The codec for the map key
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private <K> MapKeyCodec<K> getMapKeyCodec(TypeWithTypeParameters<K> keyType, PropertyCodecRegistry registry) {
        Class<K> keyClass = keyType.getType();
        MapKeyCodec<?> mapKeyCodec = mapKeyCodecRegistry.get(keyClass);
        if (mapKeyCodec != null) {
            return (MapKeyCodec<K>) mapKeyCodec;
        }
        if (keyClass.isEnum()) {
            return MapKeyCodec.of(keyClass, key -> ((Enum<?>) key).name(),
                name -> (K) Enum.valueOf((Class) keyClass, name));
        }
        return new StringMapKeyCodec<>(keyClass, registry.get(keyType));
    }
}
