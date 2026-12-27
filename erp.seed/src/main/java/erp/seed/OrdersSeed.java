package erp.seed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Orders in every status. Their goods leave the stock the same way as in the API. */
record OrdersSeed(String name, List<Order> orders) implements SeedStep {

    /** The default one of the API. */
    private static final Address WAREHOUSE = new Address("Składowa 1", "30-002", "Kraków", "PL");

    static final List<Order> ORDERS =
            List.of(
                    order(
                            1,
                            "Biuro Plus",
                            Status.DELIVERED,
                            line("KRZ-001", 4, "5", "2276.20"),
                            line("BIU-001", 50, "10", "989.55")),
                    order(
                            2,
                            "Szkoła Językowa Lingua",
                            Status.DELIVERED,
                            line("BIU-002", 200, "0", "498.00"),
                            line("BIU-004", 3, "0", "103.50"),
                            line("KSI-001", 5, "12.5", "283.94")),
                    order(
                            3,
                            "Hotel Pod Łabędziem",
                            Status.SHIPPED,
                            line("LMP-003", 12, "15", "2238.90"),
                            line("BEZ-001", 2, "0", "378.00")),
                    // Goods that a company from Germany collects here are sold with Polish VAT.
                    order(
                                    4,
                                    "Bürobedarf Nord GmbH",
                                    Status.SHIPPED,
                                    line("KRZ-003", 40, "20", "2876.80"))
                            .pickedUp(),
                    order(5, "Łukasz Żak", Status.CANCELLED, line("LMP-002", 1, "0", "349.00")),
                    order(
                                    6,
                                    "Pracownia Architektoniczna Żuraw",
                                    Status.PENDING,
                                    line("LMP-002", 4, "7.5", "1291.30"),
                                    line("BIU-001", 20, "0", "439.80"))
                            .deliveredTo(new Address("Portowa 11", "81-350", "Gdynia", "PL")),
                    order(
                            7,
                            "Magazyn Północ",
                            Status.PENDING,
                            line("BEZ-003", 6, "0", "1914.00"),
                            line("BEZ-004", 30, "3", "261.61")),
                    order(
                            8,
                            "Biuro Plus",
                            Status.PENDING,
                            line("KRZ-001", 2, "0", "1198.00"),
                            line("BIU-004", 2, "0", "69.00")),
                    order(
                                    9,
                                    "Bürobedarf Nord GmbH",
                                    Status.SHIPPED,
                                    line("KRZ-003", 10, "0", "899.00"))
                            .pickedUp()
                            .soldInEuro(),
                    // These two leave Poland.
                    order(
                            10,
                            "Bürobedarf Nord GmbH",
                            Status.SHIPPED,
                            line("KRZ-003", 10, "0", "899.00")),
                    order(
                            11,
                            "Bureau Central SA",
                            Status.PENDING,
                            line("KRZ-003", 10, "0", "899.00")));

    enum Status {
        PENDING,
        SHIPPED,
        DELIVERED,
        CANCELLED
    }

    record Address(String street, String postalCode, String city, String country) {}

    /** The net amount in PLN is written down above, and a test counts it again. */
    record Line(
            CatalogSeed.Product product,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal discount,
            BigDecimal net) {

        /** With the net amount counted the same way as in the API. */
        static Line of(CatalogSeed.Product product, int quantity, BigDecimal discount) {
            return of(product, quantity, product.price(), discount);
        }

        private static Line of(
                CatalogSeed.Product product,
                int quantity,
                BigDecimal unitPrice,
                BigDecimal discount) {
            var paid = new BigDecimal(100).subtract(discount).movePointLeft(2);
            var net =
                    unitPrice
                            .multiply(BigDecimal.valueOf(quantity))
                            .multiply(paid)
                            .setScale(2, RoundingMode.HALF_UP);
            return new Line(product, quantity, unitPrice, discount, net);
        }

        /** The price is converted first, the same way as in the API. */
        private Line at(ExchangeRate rate) {
            return of(product, quantity, rate.toEuro(unitPrice), discount);
        }

        /** Under the names that the procedure reads. No sample text needs escaping. */
        private String toJson() {
            return """
            {"product_id":"%s","sku":"%s","product_name":"%s","vat_category":"%s",\
            "quantity":%d,"unit_price":%s,"discount":%s,"net":%s}\
            """
                    .formatted(
                            product.id(),
                            product.sku(),
                            product.name(),
                            product.vatCategory(),
                            quantity,
                            unitPrice,
                            discount,
                            net);
        }
    }

    /**
     * The author has also done everything else with it. Times are counted from the day of the run,
     * or are null when all happens now.
     */
    record Order(
            UUID id,
            CustomersSeed.Customer customer,
            boolean pickup,
            Address address,
            Status status,
            boolean inEuro,
            List<Line> lines,
            UUID author,
            Function<LocalDate, Past.Times> times) {

        /** Made now by the system. Goes to the address of the customer. */
        static Order of(UUID id, CustomersSeed.Customer customer, Status status, List<Line> lines) {
            var address =
                    new Address(
                            customer.street(),
                            customer.postalCode(),
                            customer.city(),
                            customer.country());
            return new Order(
                    id, customer, false, address, status, false, lines, Database.SYSTEM, null);
        }

        Order inThePast(UUID person, Function<LocalDate, Past.Times> when) {
            return new Order(id, customer, pickup, address, status, inEuro, lines, person, when);
        }

        Order pickedUp() {
            return new Order(id, customer, true, WAREHOUSE, status, inEuro, lines, author, times);
        }

        Order deliveredTo(Address other) {
            return new Order(id, customer, false, other, status, inEuro, lines, author, times);
        }

        /** The amounts depend on the rate, so they are known only when it is. */
        Order soldInEuro() {
            return new Order(id, customer, pickup, address, status, true, lines, author, times);
        }

        /** With all amounts in EUR. */
        Order at(ExchangeRate rate) {
            var converted = lines.stream().map(line -> line.at(rate)).toList();
            return new Order(
                    id, customer, pickup, address, status, inEuro, converted, author, times);
        }

        BigDecimal netTotal() {
            return lines.stream().map(Line::net).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    @Override
    public Summary run(Database database) throws SQLException {
        var added = new ArrayList<String>();
        var existing = new ArrayList<String>();
        var skipped = new ArrayList<String>();
        var rate = ExchangeRate.today(database);
        for (var order : orders) {
            var customer = order.customer().name();
            if (database.exists("select from app.order_list where id = ?", order.id())) {
                existing.add(customer);
                continue;
            }
            var obstacle = obstacle(database, order, rate.isPresent());
            if (obstacle.isPresent()) {
                skipped.add("Order of " + customer + ": " + obstacle.get());
                continue;
            }
            var times = order.times() == null ? null : order.times().apply(database.today());
            database.write(
                    times == null ? null : times.created(),
                    procedures -> {
                        procedures.actAs(order.author());
                        var number =
                                order.inEuro()
                                        ? create(
                                                procedures,
                                                order.at(rate.orElseThrow()),
                                                rate.get())
                                        : create(procedures, order, null);
                        if (times != null) {
                            number =
                                    Past.moveDocument(
                                            procedures, "orders", "SO", order.id(), number, times);
                        }
                        added.add(number + " " + customer);
                    });
        }
        return new Summary(added, existing, skipped);
    }

    /** Somebody may have worked on the data before. The API would refuse such an order too. */
    private static Optional<String> obstacle(Database database, Order order, boolean hasRate)
            throws SQLException {
        if (!database.exists(
                "select from app.customer_list where id = ? and active", order.customer().id())) {
            return Optional.of("no such active customer");
        }
        for (var line : order.lines()) {
            if (!database.exists(
                    "select from app.product_list where id = ? and active and stock >= ?",
                    line.product().id(),
                    line.quantity())) {
                return Optional.of("not enough " + line.product().sku());
            }
        }
        return order.inEuro() && !hasRate ? Optional.of(ExchangeRate.MISSING) : Optional.empty();
    }

    /** Returns the number of the order. The rate is null in PLN. */
    private static String create(Procedures procedures, Order order, ExchangeRate rate)
            throws SQLException {
        var address = order.address();
        var number =
                (String)
                        procedures.call(
                                "call app.order_create(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, null)",
                                order.id(),
                                // The key of the request, which is never sent again.
                                order.id(),
                                order.customer().id(),
                                order.pickup(),
                                address.street(),
                                address.postalCode(),
                                address.city(),
                                address.country(),
                                rate == null ? "PLN" : "EUR",
                                rate == null ? null : rate.rate(),
                                rate == null ? null : rate.table(),
                                rate == null ? null : rate.publishedOn(),
                                order.netTotal(),
                                order.lines().stream()
                                        .map(Line::toJson)
                                        .collect(Collectors.joining(",", "[", "]")));
        moveGoods(procedures, "call app.stock_issue('order', ?, ?, ?, ?, ?)", order, number);
        switch (order.status()) {
            case PENDING -> {}
            case SHIPPED -> ship(procedures, order);
            case DELIVERED -> {
                ship(procedures, order);
                procedures.call("call app.order_deliver(?, ?)", order.id(), 2L);
            }
            case CANCELLED -> {
                procedures.call("call app.order_cancel(?, ?)", order.id(), 1L);
                moveGoods(
                        procedures, "call app.stock_return('order', ?, ?, ?, ?, ?)", order, number);
            }
        }
        return number;
    }

    private static void ship(Procedures procedures, Order order) throws SQLException {
        procedures.call("call app.order_ship(?, ?)", order.id(), 1L);
    }

    private static void moveGoods(Procedures procedures, String call, Order order, String number)
            throws SQLException {
        var lines = order.lines();
        procedures.call(
                call,
                order.id(),
                number,
                lines.stream().map(_ -> UUID.randomUUID()).toArray(UUID[]::new),
                lines.stream().map(line -> line.product().id()).toArray(UUID[]::new),
                lines.stream().map(Line::quantity).toArray(Integer[]::new));
    }

    private static Order order(int number, String customerName, Status status, Line... lines) {
        var customer =
                CustomersSeed.CUSTOMERS.stream()
                        .filter(other -> other.name().equals(customerName))
                        .findFirst()
                        .orElseThrow();
        return Order.of(CatalogSeed.id(600 + number), customer, status, List.of(lines));
    }

    private static Line line(String sku, int quantity, String discount, String net) {
        var product =
                CatalogSeed.PRODUCTS.stream()
                        .filter(other -> other.sku().equals(sku))
                        .findFirst()
                        .orElseThrow();
        return new Line(
                product, quantity, product.price(), new BigDecimal(discount), new BigDecimal(net));
    }
}
