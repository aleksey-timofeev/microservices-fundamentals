#!/usr/bin/env bash
set -euo pipefail

KCADM="/opt/keycloak/bin/kcadm.sh"
REALM="microservices"

# Required environment variables
: "${KEYCLOAK_SERVER_URL:?KEYCLOAK_SERVER_URL is required}"
: "${KC_BOOTSTRAP_ADMIN_USERNAME:?KC_BOOTSTRAP_ADMIN_USERNAME is required}"
: "${KC_BOOTSTRAP_ADMIN_PASSWORD:?KC_BOOTSTRAP_ADMIN_PASSWORD is required}"

: "${KEYCLOAK_ADMIN_TEST_USERNAME:?Missing admin username}"
: "${KEYCLOAK_ADMIN_TEST_PASSWORD:?Missing admin password}"
: "${KEYCLOAK_ADMIN_TEST_FIRST_NAME:?Missing admin first name}"
: "${KEYCLOAK_ADMIN_TEST_LAST_NAME:?Missing admin last name}"
: "${KEYCLOAK_ADMIN_TEST_EMAIL:?Missing admin email}"

: "${KEYCLOAK_USER_TEST_USERNAME:?Missing user username}"
: "${KEYCLOAK_USER_TEST_PASSWORD:?Missing user password}"
: "${KEYCLOAK_USER_TEST_FIRST_NAME:?Missing user first name}"
: "${KEYCLOAK_USER_TEST_LAST_NAME:?Missing user last name}"
: "${KEYCLOAK_USER_TEST_EMAIL:?Missing user email}"

# Authenticate with the Keycloak bootstrap administrator.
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

# Find a user by exact username and return its ID.
find_user_id() {
    local username="$1"
    local users_csv
    local user_id
    local found_username

    users_csv=$("$KCADM" get users \
        -r "$REALM" \
        -q "username=$username" \
        -q exact=true \
        --fields id,username \
        --format csv \
        --noquotes)

    while IFS=, read -r user_id found_username; do
        if [[ "$found_username" == "$username" ]]; then
            printf '%s\n' "$user_id"
            return 0
        fi
    done <<< "$users_csv"

    return 0
}

create_or_update_user() {
    local username="$1"
    local password="$2"
    local first_name="$3"
    local last_name="$4"
    local email="$5"
    local role="$6"

    local user_id
    local credentials
    local assigned_roles

    user_id="$(find_user_id "$username")"

    if [[ -z "$user_id" ]]; then
        "$KCADM" create users \
            -r "$REALM" \
            -s "username=$username" \
            -s enabled=true \
            -s "firstName=$first_name" \
            -s "lastName=$last_name" \
            -s "email=$email"

        user_id="$(find_user_id "$username")"

        if [[ -z "$user_id" ]]; then
            echo "ERROR: Could not find newly created user '$username'." >&2
            return 1
        fi

        echo "Created user '$username'."
    else
        "$KCADM" update "users/$user_id" \
            -r "$REALM" \
            -s enabled=true \
            -s "firstName=$first_name" \
            -s "lastName=$last_name" \
            -s "email=$email"

        echo "Updated existing user '$username'."
    fi

    # Initialize password only if the user has no password credential.
    credentials=$("$KCADM" get "users/$user_id/credentials" -r "$REALM")

    if ! grep -Eq '"type"[[:space:]]*:[[:space:]]*"password"' <<< "$credentials"; then
        "$KCADM" set-password \
            -r "$REALM" \
            --userid "$user_id" \
            --new-password "$password"

        echo "Initialized password for '$username'."
    fi

    # Assign the role only if it is not already assigned.
    assigned_roles=$("$KCADM" get-roles \
        -r "$REALM" \
        --uusername "$username")

    if ! grep -Eq '"name"[[:space:]]*:[[:space:]]*"'$role'"' <<< "$assigned_roles"; then
        "$KCADM" add-roles \
            -r "$REALM" \
            --uusername "$username" \
            --rolename "$role"
    fi

    echo "Ensured role '$role' for '$username'."
}

# Create test administrator.
create_or_update_user \
    "$KEYCLOAK_ADMIN_TEST_USERNAME" \
    "$KEYCLOAK_ADMIN_TEST_PASSWORD" \
    "$KEYCLOAK_ADMIN_TEST_FIRST_NAME" \
    "$KEYCLOAK_ADMIN_TEST_LAST_NAME" \
    "$KEYCLOAK_ADMIN_TEST_EMAIL" \
    "ADMIN"

# Create regular test user.
create_or_update_user \
    "$KEYCLOAK_USER_TEST_USERNAME" \
    "$KEYCLOAK_USER_TEST_PASSWORD" \
    "$KEYCLOAK_USER_TEST_FIRST_NAME" \
    "$KEYCLOAK_USER_TEST_LAST_NAME" \
    "$KEYCLOAK_USER_TEST_EMAIL" \
    "USER"

echo "Keycloak test users provisioned successfully."
