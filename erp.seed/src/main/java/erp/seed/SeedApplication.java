package erp.seed;

import java.io.PrintStream;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Adds sample data to a database that the API has already prepared. Safe to run again. */
public final class SeedApplication {

    private static final Path LOCAL_SETTINGS = Path.of("../infrastructure/.env");

    /** Nobody reads a longer list. */
    private static final int MOST_LISTED = 30;

    private SeedApplication() {}

    public static void main(String[] args) {
        System.exit(
                run(() -> Settings.load(LOCAL_SETTINGS, System.getenv()), System.out, System.err));
    }

    /** Returns the exit code. */
    static int run(Supplier<Settings> source, PrintStream out, PrintStream err) {
        try {
            var settings = source.get();
            try (var database = Database.open(settings)) {
                for (var step : steps(settings)) {
                    print(step.name(), step.run(database), out);
                }
            }
            return 0;
        } catch (SeedException e) {
            err.println(e.getMessage());
        } catch (SQLException e) {
            err.println("The database refused: " + e.getMessage());
        }
        return 1;
    }

    /** In the order of dependencies: each step may use the data of the earlier ones. */
    private static List<SeedStep> steps(Settings settings) {
        var steps = new ArrayList<SeedStep>();
        steps.add(new AccountsSeed(settings.password(), settings.passwordStrength()));
        steps.add(new CatalogSeed("Catalog", CatalogSeed.CATEGORIES, CatalogSeed.PRODUCTS, null));
        steps.add(new StockSeed("Stock", StockSeed.ITEMS, null));
        steps.add(new CustomersSeed("Customers", CustomersSeed.CUSTOMERS, null));
        var invoices = new ArrayList<>(InvoicesSeed.INVOICES);
        if (settings.withMany()) {
            // Before the documents from today, so that numbers grow together with dates.
            steps.addAll(pastSteps(Workdays.ago(settings.today(), ManyDocuments.YEAR, 7, 0)));
            // Together for the same reason: some of the ones written by hand are from the past too.
            invoices.addAll(ManyDocuments.INVOICES);
        }
        steps.add(new OrdersSeed("Orders", OrdersSeed.ORDERS));
        steps.add(new InvoicesSeed("Invoices", invoices));
        steps.add(new SuppliersSeed("Suppliers", SuppliersSeed.SUPPLIERS, null));
        steps.add(new PurchasesSeed("Purchases", PurchasesSeed.PURCHASES));
        return steps;
    }

    private static List<SeedStep> pastSteps(OffsetDateTime since) {
        return List.of(
                new CatalogSeed(
                        "More catalog", ManyProducts.CATEGORIES, ManyProducts.PRODUCTS, since),
                new StockSeed("More stock", ManyDocuments.STOCK, since),
                new CustomersSeed("More customers", ManyCompanies.CUSTOMERS, since),
                new SuppliersSeed("More suppliers", ManyCompanies.SUPPLIERS, since),
                new ManySteps("Orders and purchases of a year", ManyDocuments.inOrder()));
    }

    private static void print(String name, SeedStep.Summary summary, PrintStream out) {
        out.printf(
                "%s: %d added, %d already there%n",
                name, summary.added().size(), summary.existing().size());
        if (summary.added().size() <= MOST_LISTED) {
            summary.added().forEach(item -> out.println("  + " + item));
        }
        summary.skipped().forEach(item -> out.println("  - skipped: " + item));
    }
}
