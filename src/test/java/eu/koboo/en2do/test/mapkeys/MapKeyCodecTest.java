package eu.koboo.en2do.test.mapkeys;

import com.mongodb.MongoClientSettings;
import eu.koboo.en2do.mongodb.codec.InternalPropertyCodecProvider;
import eu.koboo.en2do.mongodb.codec.MapKeyCodec;
import org.bson.BsonDocument;
import org.bson.BsonDocumentReader;
import org.bson.BsonDocumentWriter;
import org.bson.BsonString;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;
import org.bson.codecs.pojo.PropertyCodecRegistry;
import org.bson.codecs.pojo.TypeWithTypeParameters;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the conversion of map keys without a database.
 * Every map has two entries, because a single entry hides keys which overwrite each other.
 */
public class MapKeyCodecTest {

    private final InternalPropertyCodecProvider provider = new InternalPropertyCodecProvider();

    /**
     * These names are stored in existing documents and must not change.
     */
    @Test
    public void testStoredNamesStayTheSame() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        assertKeys(UUID.class, firstId, firstId.toString(), secondId, secondId.toString());
        assertKeys(String.class, "first", "first", "quote\"and\\slash", "quote\"and\\slash");
        assertKeys(Boolean.class, true, "True", false, "False");
        assertKeys(Byte.class, (byte) 1, "1", (byte) -2, "-2");
        assertKeys(Short.class, (short) 1, "1", (short) -2, "-2");
        assertKeys(Integer.class, 1, "1", -2, "-2");
        assertKeys(Long.class, 1L, "1", Long.MIN_VALUE, "-9223372036854775808");
        assertKeys(Float.class, 1.5f, "1.5", -2f, "-2.0");
        assertKeys(Double.class, 1.234, "1.234", -2d, "-2.0");
        assertKeys(MapKeyEnum.class, MapKeyEnum.ONE, "ONE", MapKeyEnum.TWO, "TWO");
    }

    @Test
    public void testAdditionalDefaultTypes() {
        ObjectId firstId = new ObjectId();
        ObjectId secondId = new ObjectId();
        assertKeys(ObjectId.class, firstId, firstId.toHexString(), secondId, secondId.toHexString());
        assertKeys(BigDecimal.class, new BigDecimal("1.10"), "1.10", BigDecimal.TEN, "10");
        assertKeys(Instant.class, Instant.EPOCH, "1970-01-01T00:00:00Z",
            Instant.ofEpochSecond(0, 1), "1970-01-01T00:00:00.000000001Z");
        assertKeys(LocalDate.class, LocalDate.of(2024, 2, 29), "2024-02-29",
            LocalDate.of(2025, 1, 1), "2025-01-01");
    }

    @Test
    public void testTypesWithStringCodec() {
        assertKeys(Character.class, 'x', "x", '"', "\"");
        assertKeys(Locale.class, Locale.GERMANY, "de-DE", Locale.FRANCE, "fr-FR");
        assertKeys(URI.class, URI.create("https://a.test/?b=1"), "https://a.test/?b=1",
            URI.create("urn:c"), "urn:c");
        assertKeys(Duration.class, Duration.ofMinutes(5), "PT5M", Duration.ofHours(1), "PT1H");
        assertKeys(Currency.class, Currency.getInstance("EUR"), "EUR", Currency.getInstance("USD"), "USD");
        assertKeys(ZoneId.class, ZoneId.of("Europe/Berlin"), "Europe/Berlin", ZoneId.of("Asia/Tokyo"), "Asia/Tokyo");
        Path firstPath = Path.of("folder", "new");
        Path secondPath = Path.of("folder", "temp");
        assertKeys(Path.class, firstPath, firstPath.toString(), secondPath, secondPath.toString());
    }

    @Test
    public void testCustomMapKeyCodec() {
        provider.registerMapKeyCodec(MapKeyCodec.of(Position.class,
            position -> position.x() + ";" + position.y(),
            name -> {
                String[] parts = name.split(";");
                return new Position(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
            }));
        assertKeys(Position.class, new Position(1, 2), "1;2", new Position(3, 4), "3;4");
    }

    @Test
    public void testCustomMapKeyCodecReplacesDefault() {
        provider.registerMapKeyCodec(MapKeyCodec.of(Integer.class, Integer::toHexString,
            name -> Integer.parseInt(name, 16)));
        assertKeys(Integer.class, 255, "ff", 16, "10");
    }

    @Test
    public void testTypeWithoutStringCodecFails() {
        Codec<Map<Date, String>> codec = mapCodec(Date.class);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
            () -> encode(codec, Map.of(new Date(), "value")));
        assertTrue(exception.getMessage().contains("Register a MapKeyCodec"), exception.getMessage());
    }

    @Test
    public void testNullKeyFails() {
        for (Class<?> keyClass : List.of(String.class, UUID.class, Integer.class, Boolean.class,
            MapKeyEnum.class, Locale.class)) {
            assertNullKeyFails(keyClass);
        }
    }

    private <K> void assertNullKeyFails(Class<K> keyClass) {
        Map<K, String> map = new HashMap<>();
        map.put(null, "value");
        assertThrows(IllegalArgumentException.class, () -> encode(mapCodec(keyClass), map), keyClass.getName());
    }

    private <K> void assertKeys(Class<K> keyClass, K firstKey, String firstName, K secondKey, String secondName) {
        Codec<Map<K, String>> codec = mapCodec(keyClass);
        Map<K, String> map = Map.of(firstKey, "first value", secondKey, "second value");

        BsonDocument document = encode(codec, map);
        assertEquals(new BsonDocument(firstName, new BsonString("first value"))
            .append(secondName, new BsonString("second value")), document);

        try (BsonDocumentReader reader = new BsonDocumentReader(document)) {
            assertEquals(map, codec.decode(reader, DecoderContext.builder().build()));
        }
    }

    private <K> BsonDocument encode(Codec<Map<K, String>> codec, Map<K, String> map) {
        BsonDocument document = new BsonDocument();
        try (BsonDocumentWriter writer = new BsonDocumentWriter(document)) {
            codec.encode(writer, map, EncoderContext.builder().build());
        }
        return document;
    }

    @SuppressWarnings("unchecked")
    private <K> Codec<Map<K, String>> mapCodec(Class<K> keyClass) {
        PropertyCodecRegistry registry = new PropertyCodecRegistry() {
            @Override
            public <T> Codec<T> get(TypeWithTypeParameters<T> type) {
                Codec<T> codec = provider.get(type, this);
                return codec != null ? codec : MongoClientSettings.getDefaultCodecRegistry().get(type.getType());
            }
        };
        Class<Map<K, String>> mapClass = (Class<Map<K, String>>) (Class<?>) Map.class;
        return registry.get(new Type<>(mapClass, List.of(new Type<>(keyClass, List.of()),
            new Type<>(String.class, List.of()))));
    }

    private record Type<T>(Class<T> type, List<Type<?>> parameters) implements TypeWithTypeParameters<T> {

        @Override
        public Class<T> getType() {
            return type;
        }

        @Override
        public List<? extends TypeWithTypeParameters<?>> getTypeParameters() {
            return parameters;
        }
    }

    private record Position(int x, int y) {
    }
}
