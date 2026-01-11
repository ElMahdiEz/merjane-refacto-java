package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.exceptions.MerjaneOrderException;
import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.OrderService;
import com.nimbleways.springboilerplate.services.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class OrderServiceImpl implements OrderService {

    @Autowired
    private ProductService ps;

    @Autowired
    private ProductRepository pr;

    @Autowired
    private OrderRepository or;

    @Override
    public Long processOrder(Long orderId) throws MerjaneOrderException {
        Order order = or.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("No Order found with id : " + orderId));
        System.out.println(order);
        List<Long> ids = new ArrayList<>();
        ids.add(orderId);
        Set<Product> products = order.getItems();
        if (products.isEmpty()) {
            throw new MerjaneOrderException("Order with id " + orderId + " has no products");
        }
        processProducts(products);
        return orderId;
    }

    /**
     * Process products based on their type
     *
     * @param products Set of products to be processed
     * @throws MerjaneOrderException if product type is not supported
     */
    void processProducts(Set<Product> products) throws MerjaneOrderException {
        LocalDate now = LocalDate.now();

        for (Product p : products) {
            switch (p.getType()) {
                case NORMAL -> processNormalProduct(p);
                case SEASONAL -> processSeasonalProduct(p, now);
                case EXPIRABLE -> processExpirableProduct(p, now);
                default -> throw new MerjaneOrderException("Product type " + p.getType() + " is not supported");
            }
        }
    }

    void processNormalProduct(Product p) {
        int leadTime = p.getLeadTime();
        if (p.getAvailable() > 0) {
            p.setAvailable(p.getAvailable() - 1);
            pr.save(p);
        } else if (leadTime > 0) {
            ps.notifyDelay(leadTime, p);
        }
    }

    void processSeasonalProduct(Product p, LocalDate date) {
        // Add new season rules
        if ((date.isAfter(p.getSeasonStartDate()) && date.isBefore(p.getSeasonEndDate())
                && p.getAvailable() > 0)) {
            p.setAvailable(p.getAvailable() - 1);
            pr.save(p);
        } else {
            ps.handleSeasonalProduct(p);
        }
    }

    void processExpirableProduct(Product p, LocalDate date) {
        // Add new expirable rules
        if (p.getAvailable() > 0 && p.getExpiryDate().isAfter(date)) {
            p.setAvailable(p.getAvailable() - 1);
            pr.save(p);
        } else {
            ps.handleExpiredProduct(p);
        }
    }
}

