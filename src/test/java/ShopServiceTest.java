import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class ShopServiceTest {

    @Test
    void addOrderTest() {
        //GIVEN
        ShopService shopService = new ShopService();
        List<String> productsIds = List.of("1");

        //WHEN
        Instant before = Instant.now();
        Order actual = shopService.addOrder(productsIds);
        Instant after = Instant.now();

        //THEN
        assertEquals(List.of(new Product("1", "Apfel")), actual.products());
        assertNotNull(actual.id());
        assertEquals(OrderStatus.PROCESSING, actual.status());
        assertNotNull(actual.orderedAt());
        assertFalse(actual.orderedAt().isBefore(before));
        assertFalse(actual.orderedAt().isAfter(after));
    }

    @Test
    void addOrderTest_whenInvalidProductId_throwsNoSuchElementException() {
        ShopService shopService = new ShopService();
        List<String> productsIds = List.of("1", "2");

        assertThrows(NoSuchElementException.class, () -> shopService.addOrder(productsIds));
    }

    @Test
    void getOrdersByStatus_returnsAllMatchingOrders() {
        ShopService shopService = new ShopService();
        Order firstOrder = shopService.addOrder(List.of("1"));
        Order secondOrder = shopService.addOrder(List.of("1"));

        List<Order> result = shopService.getOrdersByStatus(OrderStatus.PROCESSING);

        assertEquals(2, result.size());
        assertTrue(result.contains(firstOrder));
        assertTrue(result.contains(secondOrder));
    }

    @Test
    void getOrdersByStatus_returnsEmptyListWhenNothingMatches() {
        ShopService shopService = new ShopService();
        shopService.addOrder(List.of("1"));

        List<Order> result = shopService.getOrdersByStatus(OrderStatus.COMPLETED);

        assertTrue(result.isEmpty());
    }

    @Test
    void updateOrder_changesStatusForMatchingOrderId() {
        ShopService shopService = new ShopService();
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
}
