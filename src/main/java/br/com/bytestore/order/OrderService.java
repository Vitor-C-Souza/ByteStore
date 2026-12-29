package br.com.bytestore.order;

import br.com.bytestore.catalog.product.Product;
import br.com.bytestore.catalog.product.ProductRepository;
import br.com.bytestore.order.dto.CreateOrderRequest;
import br.com.bytestore.order.dto.OrderItemRequest;
import br.com.bytestore.order.dto.OrderResponse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }

    public OrderResponse create(CreateOrderRequest request) {
        Set<UUID> productIds = new HashSet<>();
        for (OrderItemRequest item : request.items()) {
            if (!productIds.add(item.productId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Um produto não pode aparecer mais de uma vez no mesmo pedido."
                );
            }
        }

        Map<UUID, Product> products = new HashMap<>();
        List<UUID> orderedIds = productIds.stream().sorted(Comparator.naturalOrder()).toList();
        for (UUID productId : orderedIds) {
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Produto não encontrado: " + productId
                    ));
            products.put(productId, product);
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequest requestedItem : request.items()) {
            Product product = products.get(requestedItem.productId());
            if (product.getStockQuantity() < requestedItem.quantity()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Estoque insuficiente para o produto " + product.getSku() + "."
                );
            }

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(requestedItem.quantity()));
            total = total.add(subtotal);

            orderItems.add(new OrderItem(
                    product.getId(),
                    product.getSku(),
                    product.getName(),
                    requestedItem.quantity(),
                    product.getPrice(),
                    subtotal
            ));
        }

        if (total.precision() > 12) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O valor total do pedido excede o limite monetário permitido."
            );
        }

        CustomerOrder order = new CustomerOrder(total);
        orderItems.forEach(order::addItem);

        for (OrderItemRequest requestedItem : request.items()) {
            Product product = products.get(requestedItem.productId());
            product.updateStock(product.getStockQuantity() - requestedItem.quantity());
        }

        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll() {
        return orderRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(UUID id) {
        CustomerOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pedido não encontrado."
                ));
        return OrderResponse.from(order);
    }
}
