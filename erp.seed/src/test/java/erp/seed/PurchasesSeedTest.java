package erp.seed;

import static org.assertj.core.api.Assertions.assertThat;

import erp.seed.PurchasesSeed.Status;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The procedures save what they get, so wrong sample data would stay in the database. */
class PurchasesSeedTest {

    private static final BigDecimal LARGE = new BigDecimal("10000.00");

    private static final BigDecimal RATE = new BigDecimal("4.3");

    private static final List<PurchasesSeed.Purchase> ALL =
            Stream.concat(PurchasesSeed.PURCHASES.stream(), ManyDocuments.PURCHASES.stream())
                    .toList();

    @Test
    void amountsAreCountedAsInTheApi() {
        for (var purchase : ALL) {
            for (var line : purchase.lines()) {
                assertThat(line.net())
                        .as("%s from %s", line.product().sku(), purchase.supplier().name())
                        .isEqualTo(line.unitCost().multiply(BigDecimal.valueOf(line.quantity())));
            }
        }
    }

    @Test
    void purchasesFollowTheRulesOfTheApi() {
        assertThat(ALL)
                .allSatisfy(purchase -> {
                    assertThat(purchase.supplier().active()).isTrue();
                    assertThat(purchase.lines())
                            .extracting(line -> line.product().id())
                            .doesNotHaveDuplicates();
                    assertThat(purchase.lines()).allMatch(line -> line.product().active());
                    var approved =
                            purchase.status() == Status.APPROVED
                                    || purchase.status() == Status.RECEIVED;
                    assertThat(purchase.approver() != null).isEqualTo(approved);
                    if (approved && inPln(purchase).compareTo(LARGE) >= 0) {
                        assertThat(purchase.approver()).isNotEqualTo(purchase.author());
                    }
                });
    }

    private static BigDecimal inPln(PurchasesSeed.Purchase purchase) {
        return purchase.inEuro() ? purchase.netTotal().multiply(RATE) : purchase.netTotal();
    }

    @Test
    void thereIsAPurchaseInEveryStatus() {
        assertThat(PurchasesSeed.PURCHASES)
                .extracting(PurchasesSeed.Purchase::status)
                .contains(Status.values());
    }
}
