package uk.gov.hmcts.reform.sscs.snapshots;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Payload-snapshot comparison.
 *
 * <p>Snapshot files live in {@code src/test/resources/payload-snapshots/}. A missing or different file fails the test.
 * Run with {@code SNAPSHOT_UPDATE=true} to rewrite the files from the current behaviour, then review
 * the diff in git.
 *
 * <p>Uses its own plain Jackson 2 mapper, so it is unaffected by the application's mapper configuration.
 */
public final class PayloadSnapshots {

    static final Path SNAPSHOT_DIR = Path.of("src", "test", "resources", "payload-snapshots");

    private static final ObjectMapper CANONICAL = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT)
        .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);

    private PayloadSnapshots() {
    }

    public static boolean updateRequested() {
        return "true".equalsIgnoreCase(System.getenv("SNAPSHOT_UPDATE"));
    }

    /**
     * Canonical JSON: object keys sorted recursively, 2-space indent, trailing newline.
     */
    public static String canonical(Object value) {
        try {
            // Convert to plain Maps/Lists first: ORDER_MAP_ENTRIES_BY_KEYS sorts Maps, not ObjectNodes or POJOs.
            Object sortable = CANONICAL.convertValue(value, Object.class);
            return CANONICAL.writeValueAsString(sortable).replace("\r\n", "\n") + "\n";
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialise snapshot value", e);
        }
    }

    public static JsonNode readTree(String json) {
        try {
            return CANONICAL.readTree(json);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Not valid JSON: " + json, e);
        }
    }

    public static ObjectMapper mapper() {
        return CANONICAL;
    }

    /**
     * Compares {@code actual} with {@code payload-snapshots/<relativePath>}, or writes it when SNAPSHOT_UPDATE=true.
     */
    public static void assertMatchesSnapshot(String relativePath, String actual) {
        Path file = SNAPSHOT_DIR.resolve(relativePath);
        try {
            if (updateRequested()) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, actual, StandardCharsets.UTF_8);
                return;
            }
            if (!Files.exists(file)) {
                fail("Snapshot %s is missing. Generate it on the pre-upgrade code with "
                         + "SNAPSHOT_UPDATE=true ./gradlew test --tests <TestClass> --rerun, review and commit it.",
                     file);
            }
            String expected = Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n");
            assertThat(actual)
                .as("Behaviour differs from snapshot %s. If the change is intended, regenerate with "
                        + "SNAPSHOT_UPDATE=true and explain the diff in the PR.", file)
                .isEqualTo(expected);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
