#!/usr/bin/env bash
set -euo pipefail

KCADM="/opt/keycloak/bin/kcadm.sh"
REALM="microservices"

: "${KEYCLOAK_SERVER_URL:?KEYCLOAK_SERVER_URL is required}"
: "${KC_BOOTSTRAP_ADMIN_USERNAME:?KC_BOOTSTRAP_ADMIN_USERNAME is required}"
: "${KC_BOOTSTRAP_ADMIN_PASSWORD:?KC_BOOTSTRAP_ADMIN_PASSWORD is required}"
: "${RESOURCE_SERVICE_CLIENT_ID:?RESOURCE_SERVICE_CLIENT_ID is required}"
: "${RESOURCE_SERVICE_CLIENT_SECRET:?RESOURCE_SERVICE_CLIENT_SECRET is required}"

attempt=1
until "$KCADM" config credentials \
    --server "$KEYCLOAK_SERVER_URL" \
    --realm master \
    --user "$KC_BOOTSTRAP_ADMIN_USERNAME" \
    --password "$KC_BOOTSTRAP_ADMIN_PASSWORD" >/dev/null 2>&1; do
    if (( attempt >= 30 )); then
        echo "ERROR: Keycloak Admin API is unavailable or credentials are invalid." >&2
        exit 1
    fi

    echo "Waiting for Keycloak Admin API (attempt $attempt/30)..."
    sleep 5
    ((attempt += 1))
done

clients_csv=$("$KCADM" get clients \
    -r "$REALM" \
    -q "clientId=$RESOURCE_SERVICE_CLIENT_ID" \
    --fields id,clientId \
    --format csv \
    --noquotes)
client_uuid=""
while IFS=, read -r candidate_uuid candidate_client_id; do
    if [[ "$candidate_client_id" == "$RESOURCE_SERVICE_CLIENT_ID" ]]; then
        client_uuid="$candidate_uuid"
        break
    fi
done <<< "$clients_csv"

if [[ -z "$client_uuid" ]]; then
    "$KCADM" create clients \
        -r "$REALM" \
        -s "clientId=$RESOURCE_SERVICE_CLIENT_ID" \
        -s enabled=true \
        -s protocol=openid-connect \
        -s publicClient=false \
        -s standardFlowEnabled=false \
        -s directAccessGrantsEnabled=false \
        -s serviceAccountsEnabled=true \
        -s clientAuthenticatorType=client-secret \
        -s "secret=$RESOURCE_SERVICE_CLIENT_SECRET"

    clients_csv=$("$KCADM" get clients \
        -r "$REALM" \
        -q "clientId=$RESOURCE_SERVICE_CLIENT_ID" \
        --fields id,clientId \
        --format csv \
        --noquotes)
    while IFS=, read -r candidate_uuid candidate_client_id; do
        if [[ "$candidate_client_id" == "$RESOURCE_SERVICE_CLIENT_ID" ]]; then
            client_uuid="$candidate_uuid"
            break
        fi
    done <<< "$clients_csv"
fi

if [[ -z "$client_uuid" ]]; then
    echo "ERROR: Could not find Keycloak client '$RESOURCE_SERVICE_CLIENT_ID'." >&2
    exit 1
fi

"$KCADM" update "clients/$client_uuid" \
    -r "$REALM" \
    -s enabled=true \
    -s publicClient=false \
    -s standardFlowEnabled=false \
    -s directAccessGrantsEnabled=false \
    -s serviceAccountsEnabled=true \
    -s clientAuthenticatorType=client-secret \
    -s "secret=$RESOURCE_SERVICE_CLIENT_SECRET"

assigned_roles=$("$KCADM" get-roles \
    -r "$REALM" \
    --uusername "service-account-$RESOURCE_SERVICE_CLIENT_ID")
if ! grep -Eq '"name"[[:space:]]*:[[:space:]]*"USER"' <<< "$assigned_roles"; then
    "$KCADM" add-roles \
        -r "$REALM" \
        --uusername "service-account-$RESOURCE_SERVICE_CLIENT_ID" \
        --rolename USER
fi

echo "Keycloak client '$RESOURCE_SERVICE_CLIENT_ID' configured for Storage Service access."
