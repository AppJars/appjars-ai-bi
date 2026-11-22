package com.example.bi.seed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Fills the Trailhead Supply tables (see {@code schema.sql}) on first start, only when
 * {@code orders} is empty. A fixed random seed keeps the data identical from run to run, relative
 * to the current date. A failure is logged and never stops the application.
 */
@Component
@Order(10)
public class SampleDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataSeeder.class);

    private static final long SEED = 20261122L;
    private static final int TARGET_ORDERS = 2500;
    private static final int CUSTOMERS = 300;

    private record Category(int id, String name, double weight) {}

    private record Product(int id, String name, int categoryId, BigDecimal price) {}

    private record Country(String name, double weight, String[] cities) {}

    private static final Category[] CATEGORIES = {
        new Category(1, "Tents", 2.6),
        new Category(2, "Backpacks", 1.8),
        new Category(3, "Footwear", 3.2),
        new Category(4, "Apparel", 2.0),
        new Category(5, "Camp Kitchen", 1.2),
        new Category(6, "Accessories", 1.6),
    };

    private static final Object[][] PRODUCTS = {
        {"Ridgeline 2P Backpacking Tent", 1, "349.00"},
        {"Basecamp 4P Family Tent", 1, "489.00"},
        {"Featherlite 1P Ultralight Tent", 1, "429.00"},
        {"Stormshield 3-Season Tent", 1, "379.00"},
        {"Trail Tarp Shelter", 1, "129.00"},
        {"Summit 45L Backpack", 2, "189.00"},
        {"Daytripper 22L Pack", 2, "89.00"},
        {"Expedition 70L Pack", 2, "279.00"},
        {"Hydro 12L Running Vest", 2, "119.00"},
        {"Kids Explorer 18L Pack", 2, "59.00"},
        {"Granite Mid GTX Hiking Boot", 3, "219.00"},
        {"Switchback Trail Runner", 3, "149.00"},
        {"Alpine Approach Shoe", 3, "169.00"},
        {"Riverbed Sandal", 3, "79.00"},
        {"Merino Hiking Sock 3-Pack", 3, "39.00"},
        {"Cirrus Rain Jacket", 4, "199.00"},
        {"Thermal Down Vest", 4, "149.00"},
        {"Trailhead Fleece Pullover", 4, "89.00"},
        {"Quick-Dry Hiking Pant", 4, "79.00"},
        {"Sun Hoodie UPF 50", 4, "59.00"},
        {"Pocket Rocket Stove", 5, "69.00"},
        {"Titanium Cook Pot 900ml", 5, "54.00"},
        {"Camp Chef Cookset", 5, "99.00"},
        {"Insulated Camp Mug", 5, "24.00"},
        {"Collapsible Water Jug 10L", 5, "29.00"},
        {"Headlamp 400 Lumen", 6, "45.00"},
        {"Trekking Poles Carbon Pair", 6, "129.00"},
        {"Water Filter Squeeze", 6, "39.00"},
        {"First Aid Kit Trail", 6, "34.00"},
        {"Compass & Map Case", 6, "27.00"},
    };

    private static final Country[] COUNTRIES = {
        new Country("United States", 0.38, new String[] {"Denver", "Seattle", "Portland", "Austin", "Boston", "Salt Lake City"}),
        new Country("Canada", 0.14, new String[] {"Vancouver", "Calgary", "Toronto", "Montreal"}),
        new Country("United Kingdom", 0.14, new String[] {"London", "Manchester", "Edinburgh", "Bristol"}),
        new Country("Germany", 0.13, new String[] {"Munich", "Berlin", "Hamburg", "Freiburg"}),
        new Country("Australia", 0.11, new String[] {"Sydney", "Melbourne", "Brisbane", "Hobart"}),
        new Country("Argentina", 0.10, new String[] {"Buenos Aires", "Bariloche", "Mendoza", "Córdoba"}),
    };

    private static final String[] FIRST_NAMES = {
        "Olivia", "Liam", "Emma", "Noah", "Ava", "Lucas", "Mia", "Ethan", "Sofia", "Mateo", "Chloe",
        "Leon", "Hannah", "Finn", "Grace", "Oscar", "Isla", "Jack", "Valentina", "Benjamin",
        "Charlotte", "Felix", "Amelia", "Tomás", "Zoe", "Henry", "Lena", "Samuel", "Ruby", "Martín"
    };

    private static final String[] LAST_NAMES = {
        "Smith", "Johnson", "Brown", "Miller", "Wilson", "Taylor", "Anderson", "Thomas", "Martin",
        "Clarke", "Müller", "Schmidt", "Weber", "González", "Fernández", "López", "Walker", "Young",
        "King", "Wright", "Scott", "Green", "Baker", "Hall", "Campbell", "Mitchell", "Roberts",
        "Turner", "Phillips", "Evans"
    };

    private final JdbcTemplate jdbc;

    public SampleDataSeeder(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            Integer existing = jdbc.queryForObject("SELECT COUNT(*) FROM orders", Integer.class);
            if (existing != null && existing > 0) {
                log.info("Sample data already present ({} orders), skipping", existing);
                return;
            }
            seed();
        } catch (RuntimeException e) {
            log.warn("Could not create the sample data; the application continues without it", e);
        }
    }

    private void seed() {
        Random random = new Random(SEED);
        LocalDate today = LocalDate.now();

        // Categories and products
        List<Object[]> categoryRows = new ArrayList<>();
        for (Category c : CATEGORIES) {
            categoryRows.add(new Object[] {c.id(), c.name()});
        }
        jdbc.batchUpdate("INSERT INTO product_category (id, name) VALUES (?, ?)", categoryRows);

        List<Product> products = new ArrayList<>();
        List<Object[]> productRows = new ArrayList<>();
        for (int i = 0; i < PRODUCTS.length; i++) {
            Product p = new Product(i + 1, (String) PRODUCTS[i][0], (Integer) PRODUCTS[i][1],
                    new BigDecimal((String) PRODUCTS[i][2]));
            products.add(p);
            productRows.add(new Object[] {p.id(), p.name(), p.categoryId(), p.price()});
        }
        jdbc.batchUpdate("INSERT INTO product (id, name, category_id, unit_price) VALUES (?, ?, ?, ?)", productRows);

        // Customers
        List<Object[]> customerRows = new ArrayList<>();
        String[] customerCountry = new String[CUSTOMERS + 1];
        for (int id = 1; id <= CUSTOMERS; id++) {
            String first = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)];
            String last = LAST_NAMES[random.nextInt(LAST_NAMES.length)];
            Country country = pickCountry(random);
            String city = country.cities()[random.nextInt(country.cities().length)];
            String email = (ascii(first) + "." + ascii(last) + id + "@example.com").toLowerCase();
            LocalDate createdAt = today.minusDays(30 + random.nextInt(700));
            customerCountry[id] = country.name();
            customerRows.add(new Object[] {id, first + " " + last, email, country.name(), city, createdAt});
        }
        jdbc.batchUpdate("INSERT INTO customer (id, name, email, country, city, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                customerRows);

        // Order volume per day: growth over the year, Nov-Dec peak, busier weekends.
        int days = 365;
        double[] weights = new double[days];
        double sum = 0;
        for (int d = 0; d < days; d++) {
            LocalDate date = today.minusDays(days - 1 - d);
            double growth = 0.7 + 0.6 * d / (days - 1);
            double season = date.getMonth() == Month.NOVEMBER ? 1.5 : date.getMonth() == Month.DECEMBER ? 1.8 : 1.0;
            DayOfWeek dow = date.getDayOfWeek();
            double weekend = dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY ? 1.3 : 1.0;
            weights[d] = growth * season * weekend;
            sum += weights[d];
        }

        double[] categoryWeights = new double[products.size()];
        double totalCategoryWeight = 0;
        for (int i = 0; i < products.size(); i++) {
            categoryWeights[i] = CATEGORIES[products.get(i).categoryId() - 1].weight();
            totalCategoryWeight += categoryWeights[i];
        }

        List<Object[]> orderRows = new ArrayList<>();
        List<Object[]> itemRows = new ArrayList<>();
        int orderId = 0;
        int itemId = 0;
        for (int d = 0; d < days; d++) {
            LocalDate date = today.minusDays(days - 1 - d);
            double expected = weights[d] * TARGET_ORDERS / sum;
            int count = (int) expected + (random.nextDouble() < expected - (int) expected ? 1 : 0);
            for (int n = 0; n < count; n++) {
                orderId++;
                int customerId = 1 + random.nextInt(CUSTOMERS);
                int lines = 1 + (int) Math.floor(Math.pow(random.nextDouble(), 1.8) * 4);
                BigDecimal total = BigDecimal.ZERO;
                for (int l = 0; l < lines; l++) {
                    Product p = pickProduct(random, products, categoryWeights, totalCategoryWeight);
                    int quantity = p.price().compareTo(new BigDecimal("60")) < 0 ? 1 + random.nextInt(3) : 1;
                    itemId++;
                    itemRows.add(new Object[] {itemId, orderId, p.id(), quantity, p.price()});
                    total = total.add(p.price().multiply(BigDecimal.valueOf(quantity)));
                }
                long age = today.toEpochDay() - date.toEpochDay();
                String status;
                if (random.nextDouble() < 0.03) {
                    status = "REFUNDED";
                } else if (age > 4) {
                    status = random.nextDouble() < 0.92 ? "SHIPPED" : "PAID";
                } else {
                    status = random.nextDouble() < 0.25 ? "SHIPPED" : "PAID";
                }
                orderRows.add(new Object[] {orderId, customerId, date, status, total.setScale(2, RoundingMode.HALF_UP)});
            }
        }
        jdbc.batchUpdate("INSERT INTO orders (id, customer_id, order_date, status, total) VALUES (?, ?, ?, ?, ?)",
                orderRows);
        jdbc.batchUpdate("INSERT INTO order_item (id, order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?, ?)",
                itemRows);

        log.info("Sample data created: {} customers, {} products, {} orders, {} order items",
                CUSTOMERS, products.size(), orderRows.size(), itemRows.size());
    }

    private static Country pickCountry(Random random) {
        double r = random.nextDouble();
        double acc = 0;
        for (Country c : COUNTRIES) {
            acc += c.weight();
            if (r < acc) {
                return c;
            }
        }
        return COUNTRIES[0];
    }

    private static Product pickProduct(Random random, List<Product> products, double[] weights, double total) {
        double r = random.nextDouble() * total;
        double acc = 0;
        for (int i = 0; i < products.size(); i++) {
            acc += weights[i];
            if (r < acc) {
                return products.get(i);
            }
        }
        return products.get(products.size() - 1);
    }

    private static String ascii(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("[^A-Za-z]", "");
    }
}
