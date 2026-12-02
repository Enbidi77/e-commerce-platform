#!/usr/bin/env bash
set -euo pipefail

# Verifies PostgreSQL readiness, ensures all isolated databases exist, and optionally runs Flyway migrations.
# Usage:
#   ./infrastructure/scripts/migrate-all.sh
#   ./infrastructure/scripts/migrate-all.sh --apply

CONTAINER_NAME="${POSTGRES_CONTAINER:-ecommerce-postgres}"
POSTGRES_USER="${POSTGRES_USER:-ecommerce_local}"
POSTGRES_PASSWORD="${POSTGRES_PASSWORD:-replace-with-local-dev-password}"
POSTGRES_PORT="${POSTGRES_PORT:-5432}"
TIMEOUT_SECONDS="${DB_WAIT_TIMEOUT:-60}"
APPLY_FLYWAY="false"

for arg in "$@"; do
    case "${arg}" in
        --apply)
            APPLY_FLYWAY="true"
            ;;
        -h|--help)
            echo "Usage: $0 [--apply]"
            exit 0
            ;;
    esac
done

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
INIT_SQL="${BACKEND_DIR}/infrastructure/database/init/01-create-databases.sql"

echo "Waiting for PostgreSQL container '${CONTAINER_NAME}' to become ready..."
elapsed=0
until docker exec "${CONTAINER_NAME}" pg_isready -U "${POSTGRES_USER}" -d postgres >/dev/null 2>&1; do
    if [ "${elapsed}" -ge "${TIMEOUT_SECONDS}" ]; then
        echo "PostgreSQL container '${CONTAINER_NAME}' did not become ready within ${TIMEOUT_SECONDS}s." >&2
        exit 1
    fi
    sleep 2
    elapsed=$((elapsed + 2))
done

echo "PostgreSQL is ready. Ensuring all isolated databases exist..."
docker exec -i "${CONTAINER_NAME}" psql -v ON_ERROR_STOP=1 -U "${POSTGRES_USER}" -d postgres < "${INIT_SQL}" >/dev/null

SERVICE_DBS="
customer-service:customer_db
catalog-service:catalog_db
inventory-service:inventory_db
pricing-service:pricing_db
promotion-service:promotion_db
order-service:order_db
payment-service:payment_db
shipping-service:shipping_db
notification-service:notification_db
review-service:review_db
admin-service:admin_db
"

EXISTING_DBS="$(docker exec "${CONTAINER_NAME}" psql -U "${POSTGRES_USER}" -d postgres -tAc "SELECT datname FROM pg_database WHERE datistemplate = false;")"

for db in customer_db catalog_db inventory_db pricing_db promotion_db order_db payment_db shipping_db notification_db review_db admin_db keycloak_db; do
    if printf '%s\n' "${EXISTING_DBS}" | grep -qx "${db}"; then
        echo "  [OK] Database '${db}' exists"
    else
        echo "  [MISSING] Database '${db}'" >&2
        exit 1
    fi
done

echo ""
echo "Checking Flyway migration scripts across PostgreSQL services:"
for pair in ${SERVICE_DBS}; do
    svc="${pair%%:*}"
    db="${pair##*:}"
    mig_dir="${BACKEND_DIR}/services/${svc}/src/main/resources/db/migration"
    if [ -d "${mig_dir}" ]; then
        files="$(find "${mig_dir}" -maxdepth 1 -name 'V*.sql' -printf '%f ' | sed 's/ $//')"
        count="$(find "${mig_dir}" -maxdepth 1 -name 'V*.sql' | wc -l | tr -d ' ')"
    else
        files=""
        count="0"
    fi
    echo "  ${svc} -> ${db} (${count} migration(s): ${files})"

    if [ "${APPLY_FLYWAY}" = "true" ] && [ "${count}" -gt 0 ]; then
        docker run --rm --add-host=host.docker.internal:host-gateway \
            -v "${mig_dir}:/flyway/sql:ro" \
            flyway/flyway:11 \
            "-url=jdbc:postgresql://host.docker.internal:${POSTGRES_PORT}/${db}" \
            "-user=${POSTGRES_USER}" \
            "-password=${POSTGRES_PASSWORD}" \
            migrate
    fi
done

if [ "${APPLY_FLYWAY}" != "true" ]; then
    echo ""
    echo "Note: Spring Boot runs Flyway automatically on service startup. Pass --apply to execute migrations standalone via Docker."
fi
