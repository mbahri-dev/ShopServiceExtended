import java.util.ArrayList;
import java.util.List;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import java.util.EnumMap;
import java.util.Map;
import java.math.BigDecimal;
import java.util.LinkedHashMap;


@RequiredArgsConstructor
public class ShopService {
    private final ProductRepo productRepo;
    private final OrderRepo orderRepo;
    private final IdService idService;

    public Order addOrder(List<String> productIds) {
        Map<String, BigDecimal> quantities = new LinkedHashMap<>();

        for (String productId : productIds) {
            quantities.merge(productId, BigDecimal.ONE, BigDecimal::add);
        }

        return addOrder(quantities);
    }

    public Order addOrder(Map<String, BigDecimal> quantities) {
        List<Product> orderedProducts = new ArrayList<>();
        List<Product> updatedStock = new ArrayList<>();

        for (Map.Entry<String, BigDecimal> entry : quantities.entrySet()) {
            BigDecimal requestedQuantity = entry.getValue();
            if (requestedQuantity == null || requestedQuantity.signum() <= 0) {
                throw new IllegalArgumentException("Die Bestellmenge muss größer als null sein.");
            }

            Product product = productRepo.getProductById(entry.getKey()).orElseThrow();
            BigDecimal remaining = product.quantity().subtract(requestedQuantity);

            if (remaining.signum() < 0) {
                throw new IllegalStateException("Zu wenig Lagerbestand für Produkt " + product.id());
            }

            orderedProducts.add(product.withQuantity(requestedQuantity));
            updatedStock.add(product.withQuantity(remaining));
        }

        Order newOrder = new Order(
                idService.generateId().toString(),
                orderedProducts,
                OrderStatus.PROCESSING,
                Instant.now()
        );
        Order savedOrder = orderRepo.addOrder(newOrder);
        updatedStock.forEach(productRepo::updateProduct);
        return savedOrder;
    }

    public List<Order> getOrdersByStatus(OrderStatus status) {
        return orderRepo.getOrders().stream()
                .filter(order -> order.status() == status)
                .toList();
    }

    public void updateOrder(String orderId, OrderStatus newStatus) {
        Order existingOrder = orderRepo.getOrderById(orderId);
        if (existingOrder != null) {
            Order updatedOrder = existingOrder.withStatus(newStatus);
            orderRepo.addOrder(updatedOrder);
        }
    }

    public Map<OrderStatus, Order> getOldestOrderPerStatus() {
        Map<OrderStatus, Order> oldestOrders = new EnumMap<>(OrderStatus.class);

        for (Order order : orderRepo.getOrders()) {
            Order oldestOrder = oldestOrders.get(order.status());
            if (oldestOrder == null || order.orderedAt().isBefore(oldestOrder.orderedAt())) {
                oldestOrders.put(order.status(), order);
            }
        }

        return oldestOrders;
    }

    public List<Order> getOrders() {
        return orderRepo.getOrders();
    }

}
