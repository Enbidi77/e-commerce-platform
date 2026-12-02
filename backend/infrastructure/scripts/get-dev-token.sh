#!/usr/bin/env bash
set -euo pipefail

# Fetches an OAuth2 access token from the local Keycloak realm for development and testing.
# Usage:
#   ./infrastructure/scripts/get-dev-token.sh [username] [password]
#   ./infrastructure/scripts/get-dev-token.sh --service-account
#   ./infrastructure/scripts/get-dev-token.sh admin1 --claims

KEYCLOAK_ISSUER_URI="${KEYCLOAK_ISSUER_URI:-http://localhost:8088/realms/ecommerce}"
CLIENT_ID="${KEYCLOAK_DEV_CLIENT_ID:-ecommerce-dev-cli}"
USERNAME="customer1"
PASSWORD="DevPass123!"
SERVICE_ACCOUNT="false"
SHOW_CLAIMS="false"

positional=()
for arg in "$@"; do
    case "${arg}" in
        --service-account)
            SERVICE_ACCOUNT="true"
            ;;
        --claims)
            SHOW_CLAIMS="true"
            ;;
        -h|--help)
            echo "Usage: $0 [username] [password] [--service-account] [--claims]"
            exit 0
            ;;
        *)
            positional+=("${arg}")
            ;;
    esac
done

if [ "${#positional[@]}" -ge 1 ]; then
    USERNAME="${positional[0]}"
fi
if [ "${#positional[@]}" -ge 2 ]; then
    PASSWORD="${positional[1]}"
fi

TOKEN_ENDPOINT="${KEYCLOAK_ISSUER_URI%/}/protocol/openid-connect/token"

if [ "${SERVICE_ACCOUNT}" = "true" ]; then
    SVC_CLIENT_ID="${KEYCLOAK_SERVICE_CLIENT_ID:-ecommerce-service-client}"
    SVC_SECRET="${KEYCLOAK_SERVICE_CLIENT_SECRET:-ecommerce-service-local-secret}"
    RESPONSE="$(curl -fsS -X POST "${TOKEN_ENDPOINT}" \
        -H "Content-Type: application/x-www-form-urlencoded" \
        -d "grant_type=client_credentials" \
        -d "client_id=${SVC_CLIENT_ID}" \
        --data-urlencode "client_secret=${SVC_SECRET}")"
else
    RESPONSE="$(curl -fsS -X POST "${TOKEN_ENDPOINT}" \
        -H "Content-Type: application/x-www-form-urlencoded" \
        -d "grant_type=password" \
        -d "client_id=${CLIENT_ID}" \
        --data-urlencode "username=${USERNAME}" \
        --data-urlencode "password=${PASSWORD}")"
fi

ACCESS_TOKEN="$(printf '%s' "${RESPONSE}" | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')"
if [ -z "${ACCESS_TOKEN}" ]; then
    echo "Failed to extract access_token from Keycloak response." >&2
    exit 1
fi

if [ "${SHOW_CLAIMS}" = "true" ]; then
    PAYLOAD="$(printf '%s' "${ACCESS_TOKEN}" | cut -d'.' -f2 | tr '_-' '/+')"
    MOD=$(( ${#PAYLOAD} % 4 ))
    if [ "${MOD}" -eq 2 ]; then PAYLOAD="${PAYLOAD}=="; fi
    if [ "${MOD}" -eq 3 ]; then PAYLOAD="${PAYLOAD}="; fi
    echo "--- JWT Claims ---" >&2
    printf '%s' "${PAYLOAD}" | base64 -d 2>/dev/null || printf '%s' "${PAYLOAD}" | base64 -D 2>/dev/null
    echo "" >&2
    echo "--- Access Token ---" >&2
fi

printf '%s\n' "${ACCESS_TOKEN}"
