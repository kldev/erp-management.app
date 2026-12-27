package erp.seed;

import erp.seed.CatalogSeed.Category;
import erp.seed.CatalogSeed.Product;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Goods made of kinds and variants. Together with the ones written by hand there are 500 of them.
 */
final class ManyProducts {

    private static final List<Variant> COLORS =
            List.of(
                    variant("kolor biały", "1"),
                    variant("kolor czarny", "1"),
                    variant("kolor szary", "1"),
                    variant("kolor dąb", "1"));

    private static final List<Variant> SIZES =
            List.of(
                    variant("rozmiar S", "1"),
                    variant("rozmiar M", "1"),
                    variant("rozmiar L", "1"),
                    variant("rozmiar XL", "1"));

    private static final List<Variant> PACKS =
            List.of(
                    variant("1 szt.", "1"),
                    variant("5 szt.", "4.5"),
                    variant("10 szt.", "8.5"),
                    variant("25 szt.", "20"));

    private static final List<Variant> SERIES =
            List.of(
                    variant("seria Eko", "1"),
                    variant("seria Standard", "1.2"),
                    variant("seria Plus", "1.4"),
                    variant("seria Premium", "1.6"));

    /** Seven kinds in each family and four variants of each kind. */
    private static final List<Family> FAMILIES =
            List.of(
                    new Family(
                            "Biurka i stoły",
                            "STO",
                            COLORS,
                            "standard",
                            List.of(
                                    kind("Biurko proste 120 cm", "449"),
                                    kind("Biurko narożne", "799"),
                                    kind("Biurko regulowane", "1499"),
                                    kind("Stół konferencyjny", "1899"),
                                    kind("Stolik kawowy", "259"),
                                    kind("Stół składany", "319"),
                                    kind("Dostawka do biurka", "189"))),
                    new Family(
                            "Szafy i regały",
                            "SZA",
                            COLORS,
                            "standard",
                            List.of(
                                    kind("Szafa aktowa", "899"),
                                    kind("Regał otwarty", "379"),
                                    kind("Kontener pod biurko", "349"),
                                    kind("Szafka na klucze", "129"),
                                    kind("Regał narożny", "429"),
                                    kind("Szafa ubraniowa", "749"),
                                    kind("Półka wisząca", "89"))),
                    new Family(
                            "Oświetlenie LED",
                            "LED",
                            SERIES,
                            "standard",
                            List.of(
                                    kind("Żarówka E27", "12"),
                                    kind("Żarówka E14", "11"),
                                    kind("Panel sufitowy 60 × 60", "149"),
                                    kind("Taśma 5 m", "69"),
                                    kind("Naświetlacz 50 W", "99"),
                                    kind("Oprawa awaryjna", "119"),
                                    kind("Lampka nocna", "79"))),
                    new Family(
                            "Papier i koperty",
                            "PAP",
                            PACKS,
                            "standard",
                            List.of(
                                    kind("Koperta C4", "1.2"),
                                    kind("Koperta bąbelkowa", "1.9"),
                                    kind("Blok techniczny A4", "6.5"),
                                    kind("Zeszyt w kratkę A5", "3.2"),
                                    kind("Karteczki samoprzylepne", "4.4"),
                                    kind("Papier fotograficzny A4", "24"),
                                    kind("Teczka z gumką", "3.8"))),
                    new Family(
                            "Artykuły piśmienne",
                            "PIS",
                            PACKS,
                            "standard",
                            List.of(
                                    kind("Ołówek HB", "1.5"),
                                    kind("Marker permanentny", "4.9"),
                                    kind("Zakreślacz żółty", "3.6"),
                                    kind("Pióro kulkowe", "7.9"),
                                    kind("Cienkopis czarny", "4.2"),
                                    kind("Gumka do ścierania", "1.8"),
                                    kind("Temperówka metalowa", "3.4"))),
                    new Family(
                            "Elektronika",
                            "ELE",
                            SERIES,
                            "standard",
                            List.of(
                                    kind("Mysz bezprzewodowa", "89"),
                                    kind("Klawiatura", "129"),
                                    kind("Kamera internetowa", "199"),
                                    kind("Słuchawki z mikrofonem", "239"),
                                    kind("Stacja dokująca", "499"),
                                    kind("Zasilacz awaryjny", "389"),
                                    kind("Pendrive 64 GB", "39"))),
                    new Family(
                            "Kable i zasilanie",
                            "KAB",
                            List.of(
                                    variant("1 m", "1"),
                                    variant("2 m", "1.2"),
                                    variant("3 m", "1.4"),
                                    variant("5 m", "1.6")),
                            "standard",
                            List.of(
                                    kind("Kabel HDMI", "24"),
                                    kind("Kabel USB-C", "29"),
                                    kind("Kabel sieciowy kat. 6", "14"),
                                    kind("Przedłużacz 5 gniazd", "49"),
                                    kind("Listwa przeciwprzepięciowa", "79"),
                                    kind("Kabel DisplayPort", "34"),
                                    kind("Kabel zasilający", "19"))),
                    new Family(
                            "Narzędzia ręczne",
                            "NAR",
                            SERIES,
                            "standard",
                            List.of(
                                    kind("Młotek ślusarski", "45"),
                                    kind("Zestaw wkrętaków", "69"),
                                    kind("Klucz nastawny", "59"),
                                    kind("Szczypce uniwersalne", "49"),
                                    kind("Miara zwijana 5 m", "25"),
                                    kind("Poziomica 60 cm", "65"),
                                    kind("Nóż z łamanym ostrzem", "18"))),
                    new Family(
                            "Elektronarzędzia",
                            "WIE",
                            SERIES,
                            "standard",
                            List.of(
                                    kind("Wiertarka udarowa", "329"),
                                    kind("Wkrętarka akumulatorowa", "449"),
                                    kind("Szlifierka kątowa", "299"),
                                    kind("Wyrzynarka", "279"),
                                    kind("Pilarka tarczowa", "519"),
                                    kind("Opalarka", "169"),
                                    kind("Odkurzacz warsztatowy", "599"))),
                    new Family(
                            "Odzież robocza",
                            "ODZ",
                            SIZES,
                            "standard",
                            List.of(
                                    kind("Bluza robocza", "119"),
                                    kind("Spodnie ogrodniczki", "149"),
                                    kind("Kurtka ocieplana", "259"),
                                    kind("Kamizelka odblaskowa", "19"),
                                    kind("Koszulka polo", "45"),
                                    kind("Rękawice robocze", "9.9"),
                                    kind("Fartuch ochronny", "55"))),
                    new Family(
                            "Środki czystości",
                            "CZY",
                            List.of(
                                    variant("0,5 l", "1"),
                                    variant("1 l", "1.7"),
                                    variant("5 l", "6"),
                                    variant("10 l", "11")),
                            "standard",
                            List.of(
                                    kind("Płyn do podłóg", "12"),
                                    kind("Płyn do szyb", "9.5"),
                                    kind("Mydło w płynie", "11"),
                                    kind("Odkamieniacz", "16"),
                                    kind("Środek do dezynfekcji", "22"),
                                    kind("Płyn do naczyń", "8.9"),
                                    kind("Preparat do mebli", "18"))),
                    new Family(
                            "Opakowania",
                            "OPA",
                            List.of(
                                    variant("mały format", "1"),
                                    variant("średni format", "1.2"),
                                    variant("duży format", "1.4"),
                                    variant("największy format", "1.6")),
                            "standard",
                            List.of(
                                    kind("Karton klapowy", "2.9"),
                                    kind("Folia bąbelkowa", "39"),
                                    kind("Folia stretch", "32"),
                                    kind("Taśma pakowa", "5.5"),
                                    kind("Worek foliowy", "0.9"),
                                    kind("Wypełniacz papierowy", "45"),
                                    kind("Skrzynka plastikowa", "28"))),
                    new Family(
                            "Magazyn i transport",
                            "MAG",
                            SERIES,
                            "standard",
                            List.of(
                                    kind("Wózek paletowy", "1690"),
                                    kind("Wózek dwukołowy", "289"),
                                    kind("Drabina aluminiowa", "349"),
                                    kind("Regał metalowy", "459"),
                                    kind("Pas transportowy", "39"),
                                    kind("Podest roboczy", "419"),
                                    kind("Waga platformowa", "890"))),
                    new Family(
                            "Kuchnia biurowa",
                            "KUC",
                            SERIES,
                            "standard",
                            List.of(
                                    kind("Czajnik elektryczny", "119"),
                                    kind("Ekspres do kawy", "1290"),
                                    kind("Kuchenka mikrofalowa", "389"),
                                    kind("Zestaw kubków", "59"),
                                    kind("Dzbanek filtrujący", "89"),
                                    kind("Komplet sztućców", "99"),
                                    kind("Termos", "75"))),
                    new Family(
                            "Artykuły medyczne",
                            "MED",
                            PACKS,
                            "reduced",
                            List.of(
                                    kind("Plaster opatrunkowy", "2.4"),
                                    kind("Kompres jałowy", "1.7"),
                                    kind("Rękawiczki nitrylowe", "3.1"),
                                    kind("Maseczka ochronna", "1.1"),
                                    kind("Opaska uciskowa", "14"),
                                    kind("Koc ratunkowy", "6.9"),
                                    kind("Żel chłodzący", "12"))),
                    new Family(
                            "Poradniki",
                            "POR",
                            List.of(
                                    variant("wydanie 1", "1"),
                                    variant("wydanie 2", "1"),
                                    variant("wydanie 3", "1"),
                                    variant("wydanie 4", "1")),
                            "super_reduced",
                            List.of(
                                    kind("Prawo pracy w praktyce", "69"),
                                    kind("Excel dla każdego", "59"),
                                    kind("Negocjacje handlowe", "49"),
                                    kind("Zarządzanie zespołem", "55"),
                                    kind("Bezpieczna praca", "39"),
                                    kind("Podatki krok po kroku", "75"),
                                    kind("Marketing małej firmy", "45"))),
                    new Family(
                            "Rośliny i dekoracje",
                            "DEK",
                            List.of(
                                    variant("wysokość 20 cm", "1"),
                                    variant("wysokość 40 cm", "1.2"),
                                    variant("wysokość 60 cm", "1.4"),
                                    variant("wysokość 90 cm", "1.6")),
                            "standard",
                            List.of(
                                    kind("Doniczka ceramiczna", "35"),
                                    kind("Sztuczna paproć", "49"),
                                    kind("Wazon szklany", "55"),
                                    kind("Zegar stojący", "129"),
                                    kind("Ramka na dyplom", "29"),
                                    kind("Lustro z ramą", "159"),
                                    kind("Stojak na parasole", "89"))));

    static final List<Category> CATEGORIES =
            IntStream.range(0, FAMILIES.size())
                    .mapToObj(place ->
                            new Category(categoryId(place), FAMILIES.get(place).name(), true))
                    .toList();

    static final List<Product> PRODUCTS =
            IntStream.range(0, FAMILIES.size())
                    .boxed()
                    .flatMap(place -> productsOf(FAMILIES.get(place), place).stream())
                    .toList();

    private record Kind(String name, BigDecimal price) {}

    /** The factor multiplies the price of the kind. */
    private record Variant(String name, BigDecimal factor) {}

    private record Family(
            String name,
            String prefix,
            List<Variant> variants,
            String vatCategory,
            List<Kind> kinds) {}

    private ManyProducts() {}

    private static UUID categoryId(int place) {
        return CatalogSeed.id(10_001 + place);
    }

    private static List<Product> productsOf(Family family, int familyPlace) {
        var picks = new Picks(familyPlace);
        var perFamily = family.kinds().size() * family.variants().size();
        return IntStream.range(0, perFamily)
                .mapToObj(place -> product(family, familyPlace, place, perFamily, picks))
                .toList();
    }

    private static Product product(
            Family family, int familyPlace, int place, int perFamily, Picks picks) {
        var kind = family.kinds().get(place / family.variants().size());
        var variant = family.variants().get(place % family.variants().size());
        var price = kind.price().multiply(variant.factor()).setScale(2, RoundingMode.HALF_EVEN);
        var cost =
                price.multiply(BigDecimal.valueOf(picks.between(55, 72)))
                        .movePointLeft(2)
                        .setScale(2, RoundingMode.HALF_EVEN);
        // Cheap goods leave in larger numbers.
        var lowStockThreshold = price.compareTo(new BigDecimal(50)) < 0 ? 40 : 5;
        return new Product(
                CatalogSeed.id(11_001 + familyPlace * perFamily + place),
                categoryId(familyPlace),
                "%s-%03d".formatted(family.prefix(), place + 1),
                kind.name() + ", " + variant.name(),
                price,
                cost,
                family.vatCategory(),
                lowStockThreshold,
                picks.between(1, 40) != 1);
    }

    private static Kind kind(String name, String price) {
        return new Kind(name, new BigDecimal(price));
    }

    private static Variant variant(String name, String factor) {
        return new Variant(name, new BigDecimal(factor));
    }
}
