import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.Map;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ShopServiceTest {

    @Test
    void addOrderTest() {
        //GIVEN
        OrderRepo orderRepo = new OrderMapRepo();
        UUID expectedId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        ShopService shopService = new ShopService(new ProductRepo(), orderRepo, () -> expectedId);
        List<String> productsIds = List.of("1");

        //WHEN
        Instant before = Instant.now();
        Order actual = shopService.addOrder(productsIds);
        Instant after = Instant.now();

        //THEN
        assertEquals(List.of(new Product("1", "Apfel")), actual.products());
        assertEquals(expectedId.toString(), actual.id());
        assertEquals(OrderStatus.PROCESSING, actual.status());
        assertNotNull(actual.orderedAt());
        assertFalse(actual.orderedAt().isBefore(before));
        assertFalse(actual.orderedAt().isAfter(after));
        assertEquals(actual, orderRepo.getOrderById(actual.id()));
    }

    @Test
    void addOrderTest_whenInvalidProductId_throwsNoSuchElementException() {
        ShopService shopService = new ShopService(new ProductRepo(), new OrderMapRepo(), UUID::randomUUID);
        List<String> productsIds = List.of("1", "2");

        assertThrows(NoSuchElementException.class, () -> shopService.addOrder(productsIds));
    }

    @Test
    void getOrdersByStatus_returnsAllMatchingOrders() {
        ShopService shopService = new ShopService(new ProductRepo(), new OrderMapRepo(), UUID::randomUUID);
        Order firstOrder = shopService.addOrder(List.of("1"));
        Order secondOrder = shopService.addOrder(List.of("1"));

        List<Order> result = shopService.getOrdersByStatus(OrderStatus.PROCESSING);

        assertEquals(2, result.size());
        assertTrue(result.contains(firstOrder));
        assertTrue(result.contains(secondOrder));
    }

    @Test
    void getOrdersByStatus_returnsEmptyListWhenNothingMatches() {
        ShopService shopService = new ShopService(new ProductRepo(), new OrderMapRepo(), UUID::randomUUID);
        shopService.addOrder(List.of("1"));

        List<Order> result = shopService.getOrdersByStatus(OrderStatus.COMPLETED);

        assertTrue(result.isEmpty());
    }

    @Test
    void updateOrder_changesStatusForMatchingOrderId() {
        ShopService shopService = new ShopService(new ProductRepo(), new OrderMapRepo(), UUID::randomUUID);
        Order orderToUpdate = shopService.addOrder(List.of("1"));
        Order otherOrder = shopService.addOrder(List.of("1"));

        shopService.updateOrder(orderToUpdate.id(), OrderStatus.IN_DELIVERY);

        Order expected = new Order(
                orderToUpdate.id(),
                orderToUpdate.products(),
                OrderStatus.IN_DELIVERY,
                orderToUpdate.orderedAt()
        );
        assertEquals(List.of(expected), shopService.getOrdersByStatus(OrderStatus.IN_DELIVERY));
        assertEquals(List.of(otherOrder), shopService.getOrdersByStatus(OrderStatus.PROCESSING));
    }

    @Test
    void getOldestOrderPerStatus_returnsEarliestOrderForEachStatus() {
        OrderRepo orderRepo = new OrderListRepo();
        ShopService shopService = new ShopService(new ProductRepo(), orderRepo, UUID::randomUUID);
        List<Product> products = List.of(new Product("1", "Apfel"));

        Instant earlier = Instant.parse("2026-01-01T10:00:00Z");
        Instant later = Instant.parse("2026-01-01T11:00:00Z");

        Order oldestProcessing = new Order("2", products, OrderStatus.PROCESSING, earlier);
        Order inDelivery = new Order("4", products, OrderStatus.IN_DELIVERY, later);

        orderRepo.addOrder(new Order("1", products, OrderStatus.PROCESSING, later));
        orderRepo.addOrder(oldestProcessing);
        orderRepo.addOrder(new Order("3", products, OrderStatus.PROCESSING, later));
        orderRepo.addOrder(inDelivery);

        Map<OrderStatus, Order> expected = Map.of(
                OrderStatus.PROCESSING, oldestProcessing,
                OrderStatus.IN_DELIVERY, inDelivery
        );

        assertEquals(expected, shopService.getOldestOrderPerStatus());
    }

    @Test
    void addOrder_reducesStockByDecimalQuantity() {
        ProductRepo productRepo = new ProductRepo();
        productRepo.addProduct(new Product("2", "Banane", new BigDecimal("2.5")));
        ShopService shopService = new ShopService(productRepo, new OrderMapRepo(), UUID::randomUUID);

        Order order = shopService.addOrder(Map.of("2", new BigDecimal("1.5")));

        assertEquals(List.of(new Product("2", "Banane", new BigDecimal("1.5"))), order.products());
        assertEquals(new BigDecimal("1.0"), productRepo.getProductById("2").orElseThrow().quantity());
    }

    @Test
    void addOrder_rejectsSoldOutProductWithoutReducingOtherStock() {
        ProductRepo productRepo = new ProductRepo();
        productRepo.addProduct(new Product("2", "Banane", BigDecimal.ZERO));
        ShopService shopService = new ShopService(productRepo, new OrderMapRepo(), UUID::randomUUID);

        assertThrows(IllegalStateException.class, () -> shopService.addOrder(List.of("1", "2")));

        assertEquals(BigDecimal.TEN, productRepo.getProductById("1").orElseThrow().quantity());
        assertTrue(shopService.getOrders().isEmpty());
    }
}
