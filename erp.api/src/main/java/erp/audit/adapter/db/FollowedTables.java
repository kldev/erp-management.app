package erp.audit.adapter.db;

import erp.audit.domain.RecordFilter;
import erp.audit.domain.RecordType;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** How the history names things: it knows tables and columns, and the API records. */
final class FollowedTables {

    /** The columns that hold an identifier, with the table it points at. */
    static final Map<String, String> REFERENCES =
            Map.of(
                    "approved_by", tableOf(RecordType.ACCOUNT),
                    "author_id", tableOf(RecordType.ACCOUNT),
                    "category_id", tableOf(RecordType.CATEGORY),
                    "customer_id", tableOf(RecordType.CUSTOMER),
                    "invoice_id", tableOf(RecordType.INVOICE),
                    "order_id", tableOf(RecordType.ORDER),
                    "received_by", tableOf(RecordType.ACCOUNT),
                    "supplier_id", tableOf(RecordType.SUPPLIER));

    private FollowedTables() {}

    static String tableOf(RecordType type) {
        return switch (type) {
            case ACCOUNT -> "accounts";
            case ACCOUNT_ROLE -> "account_roles";
            case CATEGORY -> "categories";
            case PRODUCT -> "products";
            case CUSTOMER -> "customers";
            case SUPPLIER -> "suppliers";
            case ORDER -> "orders";
            case INVOICE -> "invoices";
            case EXPORT_EVIDENCE -> "export_evidence";
            case PURCHASE -> "purchase_orders";
        };
    }

    static RecordType typeOf(String table) {
        return Arrays.stream(RecordType.values())
                .filter(type -> tableOf(type).equals(table))
                .findFirst()
                .orElseThrow();
    }

    /**
     * Empty when every table counts. The roles belong to the account, so its history has them too.
     */
    static List<String> of(RecordFilter filter) {
        if (filter.type() == null) {
            return List.of();
        }
        return filter.type() == RecordType.ACCOUNT && filter.id() != null
                ? List.of(tableOf(RecordType.ACCOUNT), tableOf(RecordType.ACCOUNT_ROLE))
                : List.of(tableOf(filter.type()));
    }

    /** A role has the identifier and the name of its account. */
    static String namedIn(String table) {
        return table.equals(tableOf(RecordType.ACCOUNT_ROLE)) ? tableOf(RecordType.ACCOUNT) : table;
    }
}
