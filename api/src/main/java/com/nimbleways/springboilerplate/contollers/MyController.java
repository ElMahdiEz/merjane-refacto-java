package com.nimbleways.springboilerplate.contollers;

import com.nimbleways.springboilerplate.exceptions.MerjaneOrderException;
import com.nimbleways.springboilerplate.dto.product.ProcessOrderResponse;
import com.nimbleways.springboilerplate.services.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
public class MyController {

    @Autowired
    private OrderService pso;

    @PostMapping("{orderId}/processOrder")
    @ResponseStatus(HttpStatus.OK)
    public ProcessOrderResponse processOrder(@PathVariable Long orderId) {
        try {
            pso.processOrder(orderId);
            return new ProcessOrderResponse(orderId);
        } catch (MerjaneOrderException e) {
            throw new RuntimeException(e);
        }
    }
}
