import lombok.With;

import java.math.BigDecimal;

public record Product(
        String id,
        String name,
        @With BigDecimal quantity
) {
    public Product(String id, String name) {
        this(id, name, BigDecimal.ONE);
    }
}