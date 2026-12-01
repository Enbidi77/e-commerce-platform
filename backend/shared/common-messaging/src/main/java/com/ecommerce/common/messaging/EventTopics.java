package com.ecommerce.common.messaging;

/**
 * Canonical Kafka topic names and dead-letter topic derivation helpers.
 */
public final class EventTopics {

    public static final String CATALOG_EVENTS = "ecommerce.catalog.events";
    public static final String INVENTORY_EVENTS = "ecommerce.inventory.events";
    public static final String ORDER_EVENTS = "ecommerce.order.events";
    public static final String PAYMENT_EVENTS = "ecommerce.payment.events";
    public static final String SHIPPING_EVENTS = "ecommerce.shipping.events";
    public static final String CUSTOMER_EVENTS = "ecommerce.customer.events";
    public static final String PROMOTION_EVENTS = "ecommerce.promotion.events";
    public static final String REVIEW_EVENTS = "ecommerce.review.events";
    public static final String NOTIFICATION_EVENTS = "ecommerce.notification.events";

    private EventTopics() {
    }

    public static String dlqOf(String topic) {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        return topic + ".dlq";
    }
}
