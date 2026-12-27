package erp.seed;

import erp.seed.InvoicesSeed.Invoice;
import erp.seed.OrdersSeed.Order;
import erp.seed.PurchasesSeed.Purchase;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Hundreds of documents for the generated goods, from the last twelve months. Days are counted in
 * workdays before the day of the run, so nothing is from today or later.
 */
final class ManyDocuments {

    private static final int ORDER_COUNT = 300;
    private static final int PURCHASE_COUNT = 120;

    /** The goods and companies appear on this workday before today, and the documents after it. */
    static final int YEAR = 260;

    /** From an order for goods to their receipt. */
    private static final int DAYS_TO_RECEIVE = 5;

    private static final BigDecimal CHEAP = new BigDecimal(50);
    private static final BigDecimal EXPENSIVE = new BigDecimal(500);

    /** Near the real one. For EUR any similar price will do, whatever the rate is today. */
    private static final BigDecimal USUAL_RATE = new BigDecimal("4.3");

    private static final List<BigDecimal> DISCOUNTS =
            IntStream.of(0, 0, 0, 5, 10).mapToObj(BigDecimal::valueOf).toList();

    /** Each one has a share of the orders, so that the people differ. */
    private static final List<Seller> SELLERS =
            List.of(
                    new Seller(AccountsSeed.named("Piotr Wrona").id(), 50),
                    new Seller(AccountsSeed.named("Kinga Maj").id(), 30),
                    new Seller(AccountsSeed.named("Marek Dudek").id(), 20));

    private static final List<Slot> ORDER_SLOTS = slots(ORDER_COUNT, 3_000_000);
    private static final List<Slot> PURCHASE_SLOTS = slots(PURCHASE_COUNT, 4_000_000);

    /** Mixed, because the first ones sell better and they should not be of one category. */
    private static final List<CatalogSeed.Product> GOODS =
            IntStream.range(0, ManyProducts.PRODUCTS.size())
                    .filter(place -> ManyProducts.PRODUCTS.get(place).active())
                    .boxed()
                    .sorted(Comparator.comparing(place -> new Picks(place).between(1, 1_000_000)))
                    .map(ManyProducts.PRODUCTS::get)
                    .toList();

    /** Before the invoices and the stock, which are counted from it. */
    static final List<Order> ORDERS =
            IntStream.range(0, ORDER_COUNT).mapToObj(ManyDocuments::order).toList();

    /**
     * Every order that has left has an invoice from that day, except for a few that somebody has
     * forgotten.
     */
    static final List<Invoice> INVOICES =
            IntStream.range(0, ORDER_COUNT)
                    .mapToObj(ManyDocuments::invoice)
                    .filter(Objects::nonNull)
                    .toList();

    /**
     * What all the orders need and something more, or nothing more for the goods that are to run
     * out.
     */
    static final List<StockSeed.Item> STOCK = stock();

    static final List<Purchase> PURCHASES =
            IntStream.range(0, PURCHASE_COUNT).mapToObj(ManyDocuments::purchase).toList();

    /** The share is in percent. */
    private record Seller(UUID person, int share) {}

    /** A workday before today, and the place among the documents of the same kind on that day. */
    private record Slot(int daysAgo, int place) {}

    private record Planned(Slot slot, SeedStep step) {}

    private ManyDocuments() {}

    /**
     * As the goods moved: an order takes them at once, and a purchase brings them after some days.
     * So the list of movements of a product, which is in the order of saving, is also in the order
     * of time.
     */
    static List<SeedStep> inOrder() {
        var planned = new ArrayList<Planned>();
        for (var place = 0; place < ORDER_COUNT; place++) {
            var step = new OrdersSeed("Order", List.of(ORDERS.get(place)));
            planned.add(new Planned(ORDER_SLOTS.get(place), step));
        }
        for (var place = 0; place < PURCHASE_COUNT; place++) {
            var slot = PURCHASE_SLOTS.get(place);
            // Received before the first order of the day.
            var received = new Slot(slot.daysAgo() - DAYS_TO_RECEIVE, slot.place() - 100);
            var step = new PurchasesSeed("Purchase", List.of(PURCHASES.get(place)));
            planned.add(new Planned(received, step));
        }
        return planned.stream()
                .sorted(
                        Comparator.comparing((Planned item) -> -item.slot().daysAgo())
                                .thenComparing(item -> item.slot().place()))
                .map(Planned::step)
                .toList();
    }

    /** From the oldest one. */
    private static List<Slot> slots(int count, long seed) {
        var picks = new Picks(seed);
        var days =
                IntStream.range(0, count)
                        .mapToObj(_ -> picks.between(1, YEAR - 5))
                        .sorted(Comparator.reverseOrder())
                        .toList();
        var slots = new ArrayList<Slot>();
        for (var daysAgo : days) {
            var sameDay = !slots.isEmpty() && slots.getLast().daysAgo() == daysAgo;
            slots.add(new Slot(daysAgo, sameDay ? slots.getLast().place() + 1 : 0));
        }
        return List.copyOf(slots);
    }

    /** A change in the order of picks changes all the data. */
    private static Order order(int place) {
        var picks = new Picks(1_000_000 + place);
        var slot = ORDER_SLOTS.get(place);
        var status = orderStatus(picks.between(1, 100), slot.daysAgo());
        var products = picks.few(GOODS, picks.between(1, 6));
        var customer = picks.few(ManyCompanies.CUSTOMERS, 1).getFirst();
        var lines =
                products.stream()
                        .map(product -> {
                            var quantity = soldQuantity(picks, product.price());
                            return OrdersSeed.Line.of(product, quantity, picks.one(DISCOUNTS));
                        })
                        .toList();
        return Order.of(CatalogSeed.id(15_001 + place), customer, status, lines)
                .inThePast(
                        seller(place),
                        today ->
                                new Past.Times(
                                        Workdays.ago(today, slot.daysAgo(), 9, 30 * slot.place()),
                                        orderMoves(today, status, slot)));
    }

    private static OrdersSeed.Status orderStatus(int pick, int daysAgo) {
        if (pick > 93) {
            return OrdersSeed.Status.CANCELLED;
        }
        if (daysAgo > 12) {
            return OrdersSeed.Status.DELIVERED;
        }
        return daysAgo > 6 ? OrdersSeed.Status.SHIPPED : OrdersSeed.Status.PENDING;
    }

    private static int soldQuantity(Picks picks, BigDecimal price) {
        if (price.compareTo(CHEAP) < 0) {
            return picks.between(5, 60);
        }
        return price.compareTo(EXPENSIVE) < 0 ? picks.between(1, 12) : picks.between(1, 4);
    }

    /** With its own picks, so that the rest of the order does not depend on it. */
    private static UUID seller(int place) {
        var left = new Picks(6_000_000 + place).between(1, 100);
        for (var seller : SELLERS) {
            left -= seller.share();
            if (left <= 0) {
                return seller.person();
            }
        }
        throw new IllegalStateException("The shares of the sellers are not 100% together");
    }

    private static List<Past.Move> orderMoves(
            LocalDate today, OrdersSeed.Status status, Slot slot) {
        var shipped =
                new Past.Move(
                        "shipped",
                        "shipped_at",
                        Workdays.ago(today, slot.daysAgo() - 2, 14, slot.place()));
        return switch (status) {
            case PENDING -> List.of();
            case SHIPPED -> List.of(shipped);
            case DELIVERED ->
                    List.of(
                            shipped,
                            new Past.Move(
                                    "delivered",
                                    "delivered_at",
                                    Workdays.ago(today, slot.daysAgo() - 5, 11, slot.place())));
            // Before the next order, because the goods come back then.
            case CANCELLED ->
                    List.of(
                            new Past.Move(
                                    "cancelled",
                                    "cancelled_at",
                                    Workdays.ago(
                                            today, slot.daysAgo(), 9, 30 * slot.place() + 20)));
        };
    }

    /** Null when the order has none. */
    private static Invoice invoice(int place) {
        var order = ORDERS.get(place);
        var picks = new Picks(5_000_000 + place);
        var left =
                order.status() == OrdersSeed.Status.SHIPPED
                        || order.status() == OrdersSeed.Status.DELIVERED;
        if (!left || picks.between(1, 100) > 96) {
            return null;
        }
        var issued = ORDER_SLOTS.get(place).daysAgo() - 2;
        // Most customers pay in two weeks, some later and some not at all.
        var paid =
                issued - (picks.between(1, 10) <= 8 ? picks.between(3, 10) : picks.between(11, 40));
        var isPaid = paid >= 1 && picks.between(1, 100) <= 95;
        var minutes = ORDER_SLOTS.get(place).place();
        return Invoice.of(
                        CatalogSeed.id(16_001 + place),
                        order,
                        isPaid ? InvoicesSeed.Status.PAID : InvoicesSeed.Status.SENT)
                .inThePast(
                        today -> Workdays.dayAgo(today, issued),
                        today -> {
                            var moves = new ArrayList<Past.Move>();
                            var sentAt = Workdays.ago(today, issued, 15, minutes + 1);
                            moves.add(new Past.Move("sent", null, sentAt));
                            if (isPaid) {
                                var paidAt = Workdays.ago(today, paid, 10, minutes);
                                moves.add(new Past.Move("paid", "paid_at", paidAt));
                            }
                            return new Past.Times(Workdays.ago(today, issued, 15, minutes), moves);
                        });
    }

    private static List<StockSeed.Item> stock() {
        var ordered = new HashMap<UUID, Integer>();
        for (var order : ORDERS) {
            for (var line : order.lines()) {
                ordered.merge(line.product().id(), line.quantity(), Integer::sum);
            }
        }
        var items = new ArrayList<StockSeed.Item>();
        for (var place = 0; place < ManyProducts.PRODUCTS.size(); place++) {
            var product = ManyProducts.PRODUCTS.get(place);
            var threshold = product.lowStockThreshold();
            var rest =
                    switch (place % 12) {
                        case 0 -> 0;
                        case 1 -> threshold / 2;
                        default -> threshold * (2 + place % 5);
                    };
            var pieces = ordered.getOrDefault(product.id(), 0) + rest;
            if (pieces > 0) {
                items.add(
                        new StockSeed.Item(
                                CatalogSeed.id(14_001 + place),
                                product.id(),
                                product.sku(),
                                pieces));
            }
        }
        return List.copyOf(items);
    }

    /** Each supplier sells goods of one category. A change in the order of picks changes all. */
    private static Purchase purchase(int place) {
        var picks = new Picks(2_000_000 + place);
        var suppliers = ManyCompanies.SUPPLIERS;
        var supplierPlace = place % suppliers.size();
        while (!suppliers.get(supplierPlace).active()) {
            supplierPlace--;
        }
        var supplier = suppliers.get(supplierPlace);
        var category = ManyProducts.CATEGORIES.get(supplierPlace % ManyProducts.CATEGORIES.size());
        var inEuro = !supplier.country().equals("PL");
        var slot = PURCHASE_SLOTS.get(place);
        var status = purchaseStatus(picks.between(1, 100), slot.daysAgo());
        var goods =
                GOODS.stream()
                        .filter(product -> product.categoryId().equals(category.id()))
                        .toList();
        var products = picks.few(goods, picks.between(2, 8));
        var rate = new BigDecimal("4.2").add(BigDecimal.valueOf(picks.between(0, 2_000), 4));
        var lines =
                products.stream()
                        .map(product -> {
                            var quantity =
                                    product.cost().compareTo(CHEAP) < 0
                                            ? 10 * picks.between(2, 20)
                                            : picks.between(2, 15);
                            var cost = cost(product, picks.between(94, 106), inEuro);
                            return PurchasesSeed.Line.of(product, quantity, cost);
                        })
                        .toList();
        var author = place % 2 == 0 ? PurchasesSeed.JAN : PurchasesSeed.ADAM;
        // Never the author, because many of these purchases are large.
        var other = place % 2 == 0 ? PurchasesSeed.ADAM : PurchasesSeed.JAN;
        var approved =
                status == PurchasesSeed.Status.APPROVED || status == PurchasesSeed.Status.RECEIVED;
        return new Purchase(
                CatalogSeed.id(17_001 + place),
                supplier,
                author,
                approved ? other : null,
                status,
                inEuro,
                lines,
                today -> rateBefore(today, slot, rate),
                today ->
                        new Past.Times(
                                Workdays.ago(today, slot.daysAgo(), 8, slot.place()),
                                purchaseMoves(today, status, slot)));
    }

    private static PurchasesSeed.Status purchaseStatus(int pick, int daysAgo) {
        if (pick > 94) {
            return PurchasesSeed.Status.CANCELLED;
        }
        if (daysAgo > DAYS_TO_RECEIVE) {
            return PurchasesSeed.Status.RECEIVED;
        }
        if (daysAgo > 2) {
            return PurchasesSeed.Status.APPROVED;
        }
        return daysAgo == 2 ? PurchasesSeed.Status.SUBMITTED : PurchasesSeed.Status.DRAFT;
    }

    /** Made up, like all the data, but from the workday before, as the real ones. */
    private static ExchangeRate rateBefore(LocalDate today, Slot slot, BigDecimal rate) {
        var published = Workdays.dayAgo(today, slot.daysAgo() + 1);
        var table = Math.max(1, published.getDayOfYear() * 5 / 7);
        return new ExchangeRate(rate, table + "/A/NBP/" + published.getYear(), published);
    }

    private static List<Past.Move> purchaseMoves(
            LocalDate today, PurchasesSeed.Status status, Slot slot) {
        var day = slot.daysAgo();
        var submitted = purchaseMove("submitted", today, day, 10, slot);
        var approved = purchaseMove("approved", today, day, 13, slot);
        return switch (status) {
            case DRAFT -> List.of();
            case SUBMITTED -> List.of(submitted);
            case APPROVED -> List.of(submitted, approved);
            case RECEIVED ->
                    List.of(
                            submitted,
                            approved,
                            purchaseMove("received", today, day - DAYS_TO_RECEIVE, 8, slot));
            case CANCELLED -> List.of(submitted, purchaseMove("cancelled", today, day, 15, slot));
        };
    }

    private static Past.Move purchaseMove(
            String status, LocalDate today, int daysAgo, int hour, Slot slot) {
        return new Past.Move(
                status, status + "_at", Workdays.ago(today, daysAgo, hour, slot.place()));
    }

    /** Near the cost from the catalog. */
    private static BigDecimal cost(CatalogSeed.Product product, int percent, boolean inEuro) {
        var cost = product.cost().multiply(BigDecimal.valueOf(percent)).movePointLeft(2);
        return inEuro
                ? cost.divide(USUAL_RATE, 2, RoundingMode.HALF_EVEN)
                : cost.setScale(2, RoundingMode.HALF_EVEN);
    }
}
