import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class Main {
    private static final DateTimeFormatter ORDER_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm:ss", Locale.GERMANY)
                    .withZone(ZoneId.of("Europe/Berlin"));

    public static void main(String[] args) throws IOException {
        ProductRepo productRepo = new ProductRepo();
        productRepo.addProduct(new Product("2", "Banane", BigDecimal.TEN));
        productRepo.addProduct(new Product("3", "Birne", BigDecimal.TEN));
        productRepo.addProduct(new Product("4", "Orange", BigDecimal.TEN));

        OrderRepo orderRepo = new OrderMapRepo();
        IdService idService = UUID::randomUUID;
        ShopService shopService = new ShopService(productRepo, orderRepo, idService);

        List<String> lines = Files.readAllLines(Path.of("transactions.txt"));
        runTransactions(lines, shopService, System.out);
    }

    static void runTransactions(List<String> lines, ShopService shopService, PrintStream output) {
        Map<String, String> orderIdsByAlias = new HashMap<>();

        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }

            String[] parts = line.strip().split("\\s+");

            switch (parts[0]) {
                case "addOrder" -> {
                    if (parts.length < 3) {
                        throw new IllegalArgumentException(
                                "addOrder erwartet einen Alias und mindestens eine Produkt-ID."
                        );
                    }

                    String alias = parts[1];
                    Map<String, BigDecimal> quantities = new LinkedHashMap<>();

                    for (int index = 2; index < parts.length; index++) {
                        String[] item = parts[index].split(":", 2);
                        BigDecimal quantity = item.length == 2 ? new BigDecimal(item[1]) : BigDecimal.ONE;

                        if (quantity.signum() <= 0) {
                            throw new IllegalArgumentException("Die Bestellmenge muss größer als null sein.");
                        }

                        quantities.merge(item[0], quantity, BigDecimal::add);
                    }

                    Order order = shopService.addOrder(quantities);
                    orderIdsByAlias.put(alias, order.id());
                }
                case "setStatus" -> {
                    if (parts.length != 3) {
                        throw new IllegalArgumentException(
                                "setStatus erwartet einen Alias und einen Bestellstatus."
                        );
                    }

                    String alias = parts[1];
                    String orderId = orderIdsByAlias.get(alias);
                    if (orderId == null) {
                        throw new IllegalArgumentException("Unbekannter Bestellalias " + alias);
                    }

                    shopService.updateOrder(orderId, OrderStatus.valueOf(parts[2]));
                }
                case "printOrders" -> shopService.getOrders().forEach(order -> printOrder(order, output));
                default -> throw new IllegalArgumentException("Unbekannter Befehl " + parts[0]);
            }
        }
    }

    private static void printOrder(Order order, PrintStream output) {
        output.printf("Order:\t%s%n", order.id());
        output.println("Products:");

        for (Product product : order.products()) {
            output.printf("\t- %s%n", product.name());
            output.printf("\t\tID:\t%s%n", product.id());
            output.printf("\t\tQuantity:\t%s%n", product.quantity().toPlainString());
        }

        output.printf("Status:\t%s%n", order.status());
        output.printf("Ordered at:\t%s%n%n", ORDER_TIMESTAMP_FORMAT.format(order.orderedAt()));
    }
}
