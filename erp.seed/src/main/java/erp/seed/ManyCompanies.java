package erp.seed;

import erp.seed.CustomersSeed.Customer;
import erp.seed.SuppliersSeed.Supplier;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Made-up companies. Together with the ones written by hand there are 50 suppliers. */
final class ManyCompanies {

    private static final List<String> SUPPLIER_NAMES =
            List.of(
                    "Stolarnia Pod Lasem",
                    "Meblarz Wielkopolski",
                    "Regały Mazur",
                    "Dębowe Biuro",
                    "Jasny Dom",
                    "Ledowo",
                    "Koperta i Spółka",
                    "Papiernia Dolna",
                    "Kreda i Ołówek",
                    "Piśmienny Świat",
                    "Elektro Bałtyk",
                    "Bitownia",
                    "Kablowisko",
                    "Prąd i Przewód",
                    "Narzędziownia Śląska",
                    "Złoty Klucz",
                    "Wiertło Hurt",
                    "Mocny Silnik",
                    "Szwalnia Robocza",
                    "Odzież Zawodowa Kos",
                    "Czysta Firma",
                    "Pianka i Blask",
                    "Karton Serwis",
                    "Pakownia Zachód",
                    "Paleta Plus",
                    "Wózki Kujawskie",
                    "Kuchnie Biurowe Żak",
                    "Aromat Hurt",
                    "Opatrunek",
                    "Medyk Hurt",
                    "Oficyna Poradnik",
                    "Wydawnictwo Praktyk",
                    "Zielony Kąt",
                    "Ceramika Bolesna",
                    "Dekoracje Wisła",
                    "Hurtownia Ósemka",
                    "Towar Północ",
                    "Dostawy Karpackie",
                    "Magazyn Centralny",
                    "Handlowiec Lubelski");

    private static final List<String> GERMAN_SUPPLIER_NAMES =
            List.of(
                    "Büromöbel Elbe GmbH",
                    "Werkzeug Süd GmbH",
                    "Kabel Rhein GmbH",
                    "Lager Technik Ost GmbH",
                    "Papier Haus Köln GmbH");

    private static final List<String> CUSTOMER_NAMES =
            List.of(
                    "Apteka Pod Dębem",
                    "Przedszkole Tęcza",
                    "Piekarnia Kłos",
                    "Studio Fotografii Kadr",
                    "Warsztat Bielik",
                    "Księgarnia Zakładka",
                    "Restauracja Stary Młyn",
                    "Drukarnia Punkt",
                    "Klinika Zdrowy Kręgosłup",
                    "Salon Fryzur Lok",
                    "Biuro Rachunkowe Bilans",
                    "Agencja Reklamowa Echo",
                    "Hostel Przystań",
                    "Szkoła Tańca Rytm",
                    "Kawiarnia Ziarno",
                    "Transport Jaskółka",
                    "Ogrody Malwa",
                    "Sklep Rowerowy Szprycha",
                    "Kancelaria Notarialna Pióro",
                    "Gabinet Weterynaryjny Łapa",
                    "Fundacja Nowy Start",
                    "Klub Sportowy Iskra",
                    "Pensjonat Górski",
                    "Cukiernia Wanilia",
                    "Serwis Komputerowy Bajt",
                    "Firma Budowlana Cegła",
                    "Tartak Borowina",
                    "Pralnia Bąbel",
                    "Biblioteka Miejska Karta",
                    "Kino Studyjne Ekran",
                    "Zakład Stolarski Wiór",
                    "Muzeum Zabawek",
                    "Dom Kultury Scena",
                    "Stadnina Podkowa",
                    "Winiarnia Korek",
                    "Siłownia Atlas",
                    "Spedycja Kompas",
                    "Optyk Soczewka",
                    "Centrum Szkoleń Kurs",
                    "Wypożyczalnia Narzędzi Trzpień");

    private static final List<Place> CITIES =
            List.of(
                    new Place("00-950", "Warszawa"),
                    new Place("30-001", "Kraków"),
                    new Place("90-001", "Łódź"),
                    new Place("50-001", "Wrocław"),
                    new Place("60-001", "Poznań"),
                    new Place("80-001", "Gdańsk"),
                    new Place("70-001", "Szczecin"),
                    new Place("85-001", "Bydgoszcz"),
                    new Place("20-001", "Lublin"),
                    new Place("15-001", "Białystok"),
                    new Place("40-001", "Katowice"),
                    new Place("35-001", "Rzeszów"),
                    new Place("10-001", "Olsztyn"),
                    new Place("25-001", "Kielce"),
                    new Place("45-001", "Opole"),
                    new Place("65-001", "Zielona Góra"));

    private static final List<Place> GERMAN_CITIES =
            List.of(
                    new Place("01067", "Dresden"),
                    new Place("80331", "München"),
                    new Place("50667", "Köln"),
                    new Place("04109", "Leipzig"),
                    new Place("50668", "Köln"));

    private static final List<String> STREETS =
            List.of(
                    "Przemysłowa",
                    "Handlowa",
                    "Magazynowa",
                    "Kolejowa",
                    "Słoneczna",
                    "Szkolna",
                    "Młyńska",
                    "Zielona",
                    "Targowa");

    static final List<Supplier> SUPPLIERS =
            Stream.concat(
                            IntStream.range(0, SUPPLIER_NAMES.size())
                                    .mapToObj(ManyCompanies::polishSupplier),
                            IntStream.range(0, GERMAN_SUPPLIER_NAMES.size())
                                    .mapToObj(ManyCompanies::germanSupplier))
                    .toList();

    static final List<Customer> CUSTOMERS =
            IntStream.range(0, CUSTOMER_NAMES.size()).mapToObj(ManyCompanies::customer).toList();

    private record Place(String postalCode, String city) {}

    private ManyCompanies() {}

    private static Supplier polishSupplier(int place) {
        var name = SUPPLIER_NAMES.get(place);
        var number = 12_001 + place;
        var city = cityOf(place);
        return new Supplier(
                CatalogSeed.id(number),
                name,
                "PL",
                polishNumber(2_000 + place),
                emailOf(name),
                phoneOf(number % 1_000),
                streetOf(place),
                city.postalCode(),
                city.city(),
                // Two of them we have stopped buying from.
                place % 20 != 19);
    }

    private static Supplier germanSupplier(int place) {
        var name = GERMAN_SUPPLIER_NAMES.get(place);
        var number = 12_101 + place;
        var city = GERMAN_CITIES.get(place);
        return new Supplier(
                CatalogSeed.id(number),
                name,
                "DE",
                "0000%05d".formatted(1_001 + 10 * place),
                emailOf(name),
                phoneOf(number % 1_000),
                "Industriestraße " + (3 + 4 * place),
                city.postalCode(),
                city.city(),
                true);
    }

    private static Customer customer(int place) {
        var name = CUSTOMER_NAMES.get(place);
        var city = cityOf(place + 5);
        return new Customer(
                CatalogSeed.id(13_001 + place),
                "company",
                name,
                "PL",
                polishNumber(3_000 + place),
                emailOf(name),
                phoneOf(place),
                streetOf(place + 5),
                city.postalCode(),
                city.city(),
                "PL",
                true);
    }

    private static Place cityOf(int place) {
        return CITIES.get(place % CITIES.size());
    }

    private static String streetOf(int place) {
        return STREETS.get(place % STREETS.size()) + " " + (1 + place * 3);
    }

    private static String phoneOf(int place) {
        return "+48 22 000 %02d %02d".formatted(place / 100, place % 100);
    }

    /**
     * With a correct last digit. It starts with zeros, so that it does not look like a real one.
     */
    private static String polishNumber(int number) {
        int[] weights = {6, 5, 7, 2, 3, 4, 5, 6, 7};
        // One of ten following numbers always has a digit, because only the remainder 10 has none.
        for (var candidate = number * 10; ; candidate++) {
            var digits = "%09d".formatted(candidate);
            var sum = 0;
            for (var i = 0; i < weights.length; i++) {
                sum += weights[i] * (digits.charAt(i) - '0');
            }
            if (sum % 11 < 10) {
                return digits + sum % 11;
            }
        }
    }

    /** In a domain that belongs to nobody. */
    private static String emailOf(String name) {
        var plain = name.toLowerCase(Locale.ROOT).replace('ł', 'l').replace("ß", "ss");
        var letters = Normalizer.normalize(plain, Normalizer.Form.NFD).replaceAll("[^a-z0-9]", "");
        return "biuro@" + letters + ".example.com";
    }
}
