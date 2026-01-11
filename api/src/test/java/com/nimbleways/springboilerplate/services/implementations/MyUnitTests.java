package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.exceptions.MerjaneOrderException;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import javax.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(SpringExtension.class)
@UnitTest
public class MyUnitTests {

    @Mock
    private NotificationService notificationService;
    @Mock
    private ProductRepository productRepository;
    @InjectMocks 
    private ProductServiceImpl productService;
    @Mock private OrderRepository orderRepository;
    @InjectMocks private OrderServiceImpl orderService;

    @Test
    public void notifyDelay_shouldSaveProductAndSendDelayNotification() {
        // GIVEN
        Product product = new Product(null, 15, 0, ProductType.NORMAL, "RJ45 Cable", null, null, null);

        Mockito.when(productRepository.save(product)).thenReturn(product);

        // WHEN
        productService.notifyDelay(product.getLeadTime(), product);

        // THEN
        assertEquals(0, product.getAvailable());
        assertEquals(15, product.getLeadTime());
        Mockito.verify(productRepository, Mockito.times(1)).save(product);
        Mockito.verify(notificationService, Mockito.times(1)).sendDelayNotification(product.getLeadTime(), product.getName());
    }

    @Test
    public void handleSeasonalProduct_shouldNotifyOutOfStockAndSetAvailableToZero_whenLeadTimeExceedsSeasonEnd() {
        // GIVEN
        LocalDate now = LocalDate.now();

        Product seasonal = new Product(
                null,
                10,                 // leadTime
                0,                  // available
                ProductType.SEASONAL,
                "Strawberries",
                null,               // expiryDate
                now.minusDays(5),   // seasonStartDate (in season)
                now.plusDays(1)     // seasonEndDate (soon)
        );

        Mockito.when(productRepository.save(seasonal)).thenReturn(seasonal);

        // WHEN
        productService.handleSeasonalProduct(seasonal);

        // THEN
        assertEquals(0, seasonal.getAvailable());
        Mockito.verify(notificationService, Mockito.times(1))
                .sendOutOfStockNotification(seasonal.getName());
        Mockito.verify(productRepository, Mockito.times(1)).save(seasonal);

        // Et surtout : pas de delay notif dans ce chemin
        Mockito.verify(notificationService, Mockito.never())
                .sendDelayNotification(Mockito.anyInt(), Mockito.anyString());
    }

    @Test
    public void handleSeasonalProduct_shouldNotifyOutOfStock_whenSeasonNotStartedYet() {
        // GIVEN
        LocalDate now = LocalDate.now();

        Product seasonal = new Product(
                null,
                5,                  // leadTime
                0,
                ProductType.SEASONAL,
                "Mango",
                null,
                now.plusDays(3),     // seasonStartDate in the future
                now.plusDays(20)
        );

        Mockito.when(productRepository.save(seasonal)).thenReturn(seasonal);

        // WHEN
        productService.handleSeasonalProduct(seasonal);

        // THEN
        Mockito.verify(notificationService, Mockito.times(1))
                .sendOutOfStockNotification(seasonal.getName());
        Mockito.verify(productRepository, Mockito.times(1)).save(seasonal);

        // pas de delay notif dans ce chemin
        Mockito.verify(notificationService, Mockito.never())
                .sendDelayNotification(Mockito.anyInt(), Mockito.anyString());
    }

    @Test
    public void handleSeasonalProduct_shouldCallNotifyDelay_whenInSeasonAndLeadTimeDoesNotExceedSeasonEnd() {
        // GIVEN
        LocalDate now = LocalDate.now();

        Product seasonal = new Product(
                null,
                2,                  // leadTime
                0,
                ProductType.SEASONAL,
                "Avocado",
                null,
                now.minusDays(1),    // season started
                now.plusDays(10)     // season end far enough
        );

        Mockito.when(productRepository.save(seasonal)).thenReturn(seasonal);

        // WHEN
        productService.handleSeasonalProduct(seasonal);

        // THEN
        Mockito.verify(productRepository, Mockito.times(1)).save(seasonal);
        Mockito.verify(notificationService, Mockito.times(1))
                .sendDelayNotification(seasonal.getLeadTime(), seasonal.getName());

        Mockito.verify(notificationService, Mockito.never())
                .sendOutOfStockNotification(Mockito.anyString());
    }

    @Test
    public void handleExpiredProduct_shouldDecrementAndSave_whenAvailableAndNotExpired() {
        // GIVEN
        LocalDate now = LocalDate.now();

        Product expirable = new Product(
                null,
                0,                  // leadTime not used here
                3,                  // available > 0
                ProductType.EXPIRABLE,
                "Milk",
                now.plusDays(2),     // expiryDate in the future
                null,
                null
        );

        Mockito.when(productRepository.save(expirable)).thenReturn(expirable);

        // WHEN
        productService.handleExpiredProduct(expirable);

        // THEN
        assertEquals(2, expirable.getAvailable());
        Mockito.verify(productRepository, Mockito.times(1)).save(expirable);

        Mockito.verify(notificationService, Mockito.never())
                .sendExpirationNotification(Mockito.anyString(), Mockito.any());
    }

    @Test
    public void handleExpiredProduct_shouldNotifyExpirationAndSetAvailableToZero_whenExpiredOrUnavailable() {
        // GIVEN
        LocalDate now = LocalDate.now();

        Product expirable = new Product(
                null,
                0,
                5,
                ProductType.EXPIRABLE,
                "Yogurt",
                now.minusDays(1),    // expired
                null,
                null
        );

        Mockito.when(productRepository.save(expirable)).thenReturn(expirable);

        // WHEN
        productService.handleExpiredProduct(expirable);

        // THEN
        assertEquals(0, expirable.getAvailable());
        Mockito.verify(notificationService, Mockito.times(1))
                .sendExpirationNotification(expirable.getName(), expirable.getExpiryDate());
        Mockito.verify(productRepository, Mockito.times(1)).save(expirable);
    }

    @Test
    void processOrder_shouldThrowEntityNotFound_whenOrderDoesNotExist() {
        // GIVEN
        Long orderId = 1L;
        Mockito.when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        // WHEN + THEN
        assertThrows(EntityNotFoundException.class, () -> orderService.processOrder(orderId));
    }

    @Test
    void processOrder_shouldThrowMerjaneOrderException_whenOrderHasNoProducts() {
        // GIVEN
        Long orderId = 1L;
        Order order = Mockito.mock(Order.class);

        Mockito.when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        Mockito.when(order.getItems()).thenReturn(Set.of());

        // WHEN + THEN
        assertThrows(MerjaneOrderException.class, () -> orderService.processOrder(orderId));
    }

}