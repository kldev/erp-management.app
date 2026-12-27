package erp.audit;

import static org.assertj.core.api.Assertions.assertThat;

import erp.testing.ApiSupport;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import tools.jackson.databind.JsonNode;

/** An administrator who reads the history. */
abstract class HistorySupport extends ApiSupport {

    UUID adam;
    String key;

    @BeforeEach
    void administrator() throws Exception {
        adam = addAccount("adam@example.com", "administrator");
        key = signIn("adam@example.com");
    }

    JsonNode read(String path) throws Exception {
        var response = call(key, "GET", path);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return json(response);
    }

    List<JsonNode> items(String path) throws Exception {
        return read(path).get("items").valueStream().toList();
    }

    long total(String path) throws Exception {
        return read(path).get("total").asLong();
    }

    /** For example "price 129.99 149.50". */
    static List<String> fields(JsonNode change) {
        return change.get("changes")
                .valueStream()
                .map(field ->
                        field.get("field").asString()
                                + " "
                                + textOf(field.get("before"))
                                + " "
                                + textOf(field.get("after")))
                .toList();
    }

    static JsonNode field(JsonNode change, String name) {
        return change.get("changes")
                .valueStream()
                .filter(field -> field.get("field").asString().equals(name))
                .findFirst()
                .orElseThrow();
    }

    static String textOf(JsonNode value) {
        return value.isNull() ? "null" : value.asString();
    }
}
