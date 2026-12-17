import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.time.Instant;

public class ShopService {
    private ProductRepo productRepo = new ProductRepo();
    private OrderRepo orderRepo = new OrderMapRepo();

    public Order addOrder(List<String> productIds) {
        List<Product> products = new ArrayList<>();
        for (String productId : productIds) {
            Product productToOrder = productRepo.getProductById(productId).orElseThrow();
            products.add(productToOrder);
        }

        Order newOrder = new Order(
                UUID.randomUUID().toString(),
                products,
                OrderStatus.PROCESSING,
                Instant.now()
        );

        return orderRepo.addOrder(newOrder);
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

}
