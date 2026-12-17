import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {

    @Test
    void runTransactions_addsUpdatesAndPrintsOrders() {
        ProductRepo productRepo = new ProductRepo();
        Product banana = new Product("2", "Banane");
        productRepo.addProduct(banana);
        ShopService shopService = new ShopService(productRepo, new OrderMapRepo(), UUID::randomUUID);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            Main.runTransactions(
                    List.of(
                            "addOrder A 1:1.5 2",
                            "addOrder B 1",
                            "setStatus A COMPLETED",
                            "printOrders"
                    ),
                    shopService,
                    output
            );
        }

        List<Order> completed = shopService.getOrdersByStatus(OrderStatus.COMPLETED);
        List<Order> processing = shopService.getOrdersByStatus(OrderStatus.PROCESSING);

        assertEquals(1, completed.size());
        assertEquals(1, processing.size());
        assertEquals(
                List.of(new Product("1", "Apfel", new BigDecimal("1.5")), banana),
                completed.getFirst().products()
        );
        assertEquals(List.of(new Product("1", "Apfel")), processing.getFirst().products());

        List<String> printedLines = bytes.toString(StandardCharsets.UTF_8).lines().toList();
        assertEquals(2L, printedLines.stream().filter(line -> line.startsWith("Order:\t")).count());
        assertTrue(printedLines.contains("Order:\t" + completed.getFirst().id()));
        assertTrue(printedLines.contains("Order:\t" + processing.getFirst().id()));
    }

    @Test
    void printOrders_formatsOrderWithGermanLocalTime() {
        OrderRepo orderRepo = new OrderMapRepo();
        orderRepo.addOrder(new Order(
                "A",
                List.of(new Product("1", "Apfel", new BigDecimal("1.5"))),
                OrderStatus.COMPLETED,
                Instant.parse("2026-07-14T23:30:45Z")
        ));
        ShopService shopService = new ShopService(new ProductRepo(), orderRepo, UUID::randomUUID);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            Main.runTransactions(List.of("printOrders"), shopService, output);
        }

        assertEquals(
                List.of(
                        "Order:\tA",
                        "Products:",
                        "\t- Apfel",
                        "\t\tID:\t1",
                        "\t\tQuantity:\t1.5",
                        "Status:\tCOMPLETED",
                        "Ordered at:\t15.07.2026 01:30:45",
                        ""
                ),
                bytes.toString(StandardCharsets.UTF_8).lines().toList()
        );
    }
}
