#!/bin/sh
set -eu

BOOTSTRAP_SERVER="${KAFKA_BOOTSTRAP_SERVERS:-kafka:29092}"
PARTITIONS="${KAFKA_DEFAULT_PARTITIONS:-3}"
REPLICATION_FACTOR="${KAFKA_REPLICATION_FACTOR:-1}"
KAFKA_TOPICS_BIN="${KAFKA_TOPICS_BIN:-/opt/kafka/bin/kafka-topics.sh}"

# Matches com.ecommerce.common.messaging.EventTopics
BASE_TOPICS="
ecommerce.catalog.events
ecommerce.inventory.events
ecommerce.order.events
ecommerce.payment.events
ecommerce.shipping.events
ecommerce.customer.events
ecommerce.promotion.events
ecommerce.review.events
ecommerce.notification.events
"

echo "Waiting for Kafka broker at ${BOOTSTRAP_SERVER}..."
until "${KAFKA_TOPICS_BIN}" --bootstrap-server "${BOOTSTRAP_SERVER}" --list >/dev/null 2>&1; do
    sleep 2
done

create_topic() {
    topic_name="$1"
    topic_partitions="$2"
    echo "Ensuring topic: ${topic_name} (partitions=${topic_partitions}, rf=${REPLICATION_FACTOR})"
    "${KAFKA_TOPICS_BIN}" --bootstrap-server "${BOOTSTRAP_SERVER}" \
        --create \
        --if-not-exists \
        --topic "${topic_name}" \
        --partitions "${topic_partitions}" \
        --replication-factor "${REPLICATION_FACTOR}"
}

for topic in ${BASE_TOPICS}; do
    create_topic "${topic}" "${PARTITIONS}"
    create_topic "${topic}.retry" "${PARTITIONS}"
    create_topic "${topic}.dlq" "1"
done

echo "Kafka topic initialization complete. Current topics:"
"${KAFKA_TOPICS_BIN}" --bootstrap-server "${BOOTSTRAP_SERVER}" --list | sort
