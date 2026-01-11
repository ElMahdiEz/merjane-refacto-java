package com.nimbleways.springboilerplate.services;

import com.nimbleways.springboilerplate.exceptions.MerjaneOrderException;

public interface OrderService {
    /**
     * Process an order by its ID.
     *
     * @param orderId the ID of the order to process
     * @return the ID of the processed order
     * @throws MerjaneOrderException if the order is empty
     */
    Long processOrder(Long orderId) throws MerjaneOrderException;
}
