package erp.audit;

import static erp.catalog.CatalogRows.addCategory;
import static erp.catalog.CatalogRows.addProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import erp.catalog.CatalogRows;
import erp.sales.CustomerRows;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;

class ChangesIT extends HistorySupport {

    private static final String CHANGES = "/api/audit/changes";

    @Test
    void aChangeOfAPriceShowsBothValuesWithAllTheirDigits() throws Exception {
        var olga = addAccount("olga@example.com", "warehouse");
        var lamp = addProduct("LMP-001", "Lampa", addCategory("Lampy"));
        ADMIN.sql("update app.products set price = 129.90").update();
        adminAs(olga).sql("update app.products set price = 149.5, version = 2").update();

        var list = CHANGES + "?record=product&recordId=" + lamp + "&size=1";
        var item = read(list).at("/items/0");

        var time = item.get("changedAt").asString();
        assertThat(Instant.parse(time)).isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
        assertThat(call(key, "GET", list).body())
                .isEqualTo(
                        ("{\"items\":[{\"id\":\"%s\",\"record\":\"product\",\"recordId\":\"%s\","
                                        + "\"recordName\":\"LMP-001\",\"recordExists\":true,\"action\":\"changed\","
                                        + "\"changes\":[{\"field\":\"price\",\"before\":\"129.90\",\"after\":\"149.50\","
                                        + "\"beforeName\":null,\"afterName\":null}],\"personName\":\"olga\","
                                        + "\"changedAt\":\"%s\"}],\"hasMore\":true}")
                                .formatted(item.get("id").asString(), lamp, time));
    }

    @Test
    void aNewRecordHasOnlyNewValuesAlsoEmptyOnes() throws Exception {
        var jan = CustomerRows.addPerson("Jan Żak");

        var item = only("record=customer&recordId=" + jan);

        assertThat(item.get("action").asString()).isEqualTo("created");
        assertThat(item.get("recordName").asString()).isEqualTo("Jan Żak");
        assertThat(item.get("changes")).allMatch(field -> field.get("before").isNull());
        assertThat(fields(item)).contains("active null true", "tax_number null null");
    }

    @Test
    void anIdentifierComesWithTheCurrentName() throws Exception {
        var old = addCategory("Lampy");
        var other = addCategory("Krzesła");
        var lamp = addProduct("LMP-001", "Lampa", old);
        ADMIN.sql("update app.products set category_id = ?, version = 2").param(other).update();
        ADMIN.sql("update app.categories set name = 'Oświetlenie', version = 2 where id = ?")
                .param(old)
                .update();

        var item = changes("record=product&recordId=" + lamp).getFirst();

        assertThat(item.get("changes").toString())
                .isEqualTo(
                        "[{\"field\":\"category_id\",\"before\":\"%s\",\"after\":\"%s\",\"beforeName\":\"Oświetlenie\",\"afterName\":\"Krzesła\"}]"
                                .formatted(old, other));
    }

    @Test
    void anAccountComesWithItsRoles() throws Exception {
        ADMIN.sql("truncate audit.change_log").update();
        var ewa = addAccount("ewa@example.com", "sales", "finance");

        assertThat(changes("record=account&recordId=" + ewa))
                .allMatch(item -> item.get("recordName").asString().equals("ewa"))
                .extracting(
                        item -> item.get("record").asString() + " " + item.get("action").asString())
                .containsExactly("account_role created", "account_role created", "account created");
        assertThat(changes("record=account_role&recordId=" + ewa)).hasSize(2);
        assertThat(changes("record=account")).hasSize(1);
    }

    @Test
    void aDeletedRecordKeepsItsValuesButHasNoName() throws Exception {
        var invoice = addDraft();
        ADMIN.sql("delete from app.invoices").update();

        var item = changes("record=invoice&recordId=" + invoice).getFirst();

        assertThat(item.get("action").asString()).isEqualTo("deleted");
        assertThat(item.get("recordName").isNull()).isTrue();
        assertThat(item.get("recordExists").asBoolean()).isFalse();
        assertThat(fields(item)).contains("status draft null");
        assertThat(field(item, "customer_id").get("beforeName").asString()).isEqualTo("Jan Żak");
    }

    /** It has no name either, but it is still there. */
    @Test
    void aDraftOfAnInvoiceHasNoNumberYet() throws Exception {
        var item = only("record=invoice&recordId=" + addDraft());

        assertThat(item.get("recordName").isNull()).isTrue();
        assertThat(item.get("recordExists").asBoolean()).isTrue();
    }

    @Test
    void theSystemAccountIsShownByItsName() throws Exception {
        adminAs(CatalogRows.SYSTEM)
                .sql("insert into app.categories (id, name, created_by) values (?, 'Lampy', ?)")
                .params(UUID.randomUUID(), CatalogRows.SYSTEM)
                .update();

        assertThat(only("record=category").get("personName").asString()).isEqualTo("System");
    }

    /** The last half an hour of a day in Poland and the first one of the next day. */
    @Test
    void aDayIsTheOneInPoland() throws Exception {
        var late = addCategoryAt("Late", "2026-07-10 23:30");
        var early = addCategoryAt("Early", "2026-07-11 00:30");

        assertThat(records("record=category&from=2026-07-10&to=2026-07-10")).containsExactly(late);
        assertThat(records("record=category&from=2026-07-11&to=2026-07-11")).containsExactly(early);
        assertThat(records("record=category&from=2026-07-10&to=2026-07-11"))
                .containsExactly(early, late);
        assertThat(records("record=category&to=2026-07-10")).containsExactly(late);
        assertThat(records("record=category&from=2026-07-11")).containsExactly(early);
    }

    @Test
    void filtersWorkAloneAndTogetherAlsoForTheCount() throws Exception {
        var olga = addAccount("olga@example.com", "warehouse");
        ADMIN.sql("truncate audit.change_log").update();
        var first = addCategoryBy(olga, "First");
        var old = addCategoryBy(olga, "Old");
        move(old, "2026-07-10 12:00");
        var other = addCategoryBy(adam, "Other");

        assertFound("", first, old, other);
        assertFound("personId=" + olga, first, old);
        assertFound("personId=" + olga + "&record=category&to=2026-07-10", old);
        assertFound(
                "personId=" + olga + "&record=category&recordId=" + first + "&from=2026-07-11",
                first);
        assertFound("personId=" + adam, other);
        assertFound("personId=" + adam + "&record=category&recordId=" + first);
        assertFound("personId=" + UUID.randomUUID());
        assertFound("record=product&recordId=" + first);
    }

    @Test
    void listsInPartsFromTheNewestOne() throws Exception {
        var category = addCategory("A");
        for (var name : List.of("B", "C")) {
            ADMIN.sql("update app.categories set name = ?, version = version + 1")
                    .param(name)
                    .update();
        }
        // One operation gives all its entries the same time.
        ADMIN.sql("update audit.change_log set changed_at = now()").update();
        var list = CHANGES + "?record=category&recordId=" + category + "&size=2";

        var first = read(list);
        var second = read(list + "&page=1");

        assertThat(first.get("hasMore").asBoolean()).isTrue();
        assertThat(second.get("hasMore").asBoolean()).isFalse();
        assertThat(first.get("items"))
                .extracting(item -> field(item, "name").get("after").asString())
                .containsExactly("C", "B");
        assertThat(second.get("items"))
                .extracting(item -> field(item, "name").get("after").asString())
                .containsExactly("A");
    }

    @ParameterizedTest
    @ValueSource(strings = {CHANGES, CHANGES + "/count"})
    void refusesWrongFilters(String path) throws Exception {
        assertInvalid(
                call(key, "GET", path + "?record=accounts&to=2100-01-01"),
                "record general.invalid_format",
                "to general.out_of_range");
        assertInvalid(
                call(key, "GET", path + "?recordId=" + adam + "&from=2026-07-11&to=2026-07-10"),
                "record general.required",
                "to general.out_of_range");
        assertInvalid(call(key, "GET", path + "?recordId=x"), "recordId general.invalid_format");
        assertInvalid(call(key, "GET", path + "?from=10.07.2026"), "from general.invalid_format");
    }

    @Test
    void refusesAWrongPage() throws Exception {
        assertInvalid(
                call(key, "GET", CHANGES + "?page=-1&size=101"),
                "page general.out_of_range",
                "size general.out_of_range");
    }

    @Test
    void onlyTheAdministratorReadsTheHistory() throws Exception {
        addAccount("ewa@example.com", "sales", "warehouse", "purchasing", "finance", "hr");
        var ewa = signIn("ewa@example.com");
        for (var path : List.of("changes", "changes/count", "sign-ins", "sign-ins/count")) {
            assertRefused(call(ewa, "GET", "/api/audit/" + path), 403, "general.not_allowed");
        }
    }

    private JsonNode only(String filters) throws Exception {
        var items = changes(filters);
        assertThat(items).hasSize(1);
        return items.getFirst();
    }

    private List<JsonNode> changes(String filters) throws Exception {
        return items(CHANGES + "?" + filters);
    }

    private List<UUID> records(String filters) throws Exception {
        return changes(filters).stream()
                .map(item -> UUID.fromString(item.get("recordId").asString()))
                .toList();
    }

    private void assertFound(String filters, UUID... records) throws Exception {
        assertThat(records(filters))
                .as(filters)
                .containsExactlyInAnyOrderElementsOf(Arrays.asList(records));
        assertThat(total(CHANGES + "/count?" + filters)).as(filters).isEqualTo(records.length);
    }

    private static UUID addCategoryBy(UUID person, String name) {
        var id = UUID.randomUUID();
        adminAs(person)
                .sql("insert into app.categories (id, name, created_by) values (?, ?, ?)")
                .params(id, name, person)
                .update();
        return id;
    }

    private UUID addCategoryAt(String name, String timeInPoland) {
        var id = addCategoryBy(adam, name);
        move(id, timeInPoland);
        return id;
    }

    /** The time of a change cannot be given, so the entry is moved afterwards. */
    private static void move(UUID record, String timeInPoland) {
        ADMIN.sql(
                        "update audit.change_log set changed_at = ?::timestamp at time zone 'Europe/Warsaw'"
                                + " where row_id = ?")
                .params(timeInPoland, record)
                .update();
    }

    private UUID addDraft() {
        var id = UUID.randomUUID();
        ADMIN.sql(
                        """
                        insert into app.invoices (id, customer_id, delivery_country, currency,
                            due_date, net_total, vat_total, gross_total, created_by)
                        values (?, ?, 'PL', 'PLN', '2026-01-16', 100, 23, 123, ?)
                        """)
                .params(id, CustomerRows.addPerson("Jan Żak"), adam)
                .update();
        return id;
    }
}
