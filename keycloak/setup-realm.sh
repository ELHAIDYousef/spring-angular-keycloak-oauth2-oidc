#!/usr/bin/env bash
set -euo pipefail

KC_CONTAINER="${KC_CONTAINER:-tp5-keycloak}"
KC_SERVER="${KC_SERVER:-http://localhost:8080}"
KC_ADMIN="${KC_ADMIN:-admin}"
KC_ADMIN_PASSWORD="${KC_ADMIN_PASSWORD:-admin}"
DEMO_PASSWORD="${DEMO_PASSWORD:-1234}"
REALM="${REALM:-ecom-realm}"
CLIENT_ID="${CLIENT_ID:-ecom-client}"
ANGULAR_CLIENT_ID="${ANGULAR_CLIENT_ID:-ecom-client-ang}"
ANGULAR_URL="${ANGULAR_URL:-http://localhost:4300}"

kcadm() { docker exec "$KC_CONTAINER" /opt/keycloak/bin/kcadm.sh "$@"; }

echo "Login to Keycloak as $KC_ADMIN"
kcadm config credentials --server "$KC_SERVER" --realm master --user "$KC_ADMIN" --password "$KC_ADMIN_PASSWORD" >/dev/null

if kcadm get "realms/$REALM" >/dev/null 2>&1; then
  echo "Realm $REALM already exists"
else
  echo "Create realm $REALM"
  kcadm create realms -s realm="$REALM" -s enabled=true >/dev/null
fi

for role in USER ADMIN; do
  if kcadm get "roles/$role" -r "$REALM" >/dev/null 2>&1; then
    echo "Role $role already exists"
  else
    echo "Create role $role"
    kcadm create roles -r "$REALM" -s name="$role" >/dev/null
  fi
done

if [ -n "$(kcadm get clients -r "$REALM" -q clientId="$CLIENT_ID" --fields id --format csv --noquotes)" ]; then
  echo "Client $CLIENT_ID already exists"
else
  echo "Create client $CLIENT_ID"
  kcadm create clients -r "$REALM" \
    -s clientId="$CLIENT_ID" -s protocol=openid-connect -s enabled=true \
    -s publicClient=false -s standardFlowEnabled=true \
    -s directAccessGrantsEnabled=true -s serviceAccountsEnabled=true \
    -s 'redirectUris=["https://oauth.pstmn.io/v1/callback"]' >/dev/null
fi

if [ -n "$(kcadm get clients -r "$REALM" -q clientId="$ANGULAR_CLIENT_ID" --fields id --format csv --noquotes)" ]; then
  echo "Client $ANGULAR_CLIENT_ID already exists"
else
  echo "Create client $ANGULAR_CLIENT_ID (public, Authorization Code + PKCE S256)"
  kcadm create clients -r "$REALM" \
    -s clientId="$ANGULAR_CLIENT_ID" -s protocol=openid-connect -s enabled=true \
    -s publicClient=true -s standardFlowEnabled=true \
    -s directAccessGrantsEnabled=false -s implicitFlowEnabled=false -s serviceAccountsEnabled=false \
    -s "redirectUris=[\"$ANGULAR_URL/*\"]" -s "webOrigins=[\"$ANGULAR_URL\"]" \
    -s 'attributes."post.logout.redirect.uris"=+' \
    -s 'attributes."pkce.code.challenge.method"=S256' >/dev/null
fi

create_user() {
  local username="$1" email="$2" first="$3" last="$4"; shift 4
  if [ -n "$(kcadm get users -r "$REALM" -q username="$username" --fields id --format csv --noquotes)" ]; then
    echo "User $username already exists"
  else
    echo "Create user $username"
    kcadm create users -r "$REALM" -s username="$username" -s email="$email" \
      -s firstName="$first" -s lastName="$last" -s enabled=true -s emailVerified=true >/dev/null
    kcadm set-password -r "$REALM" --username "$username" --new-password "$DEMO_PASSWORD" >/dev/null
  fi
  for role in "$@"; do
    kcadm add-roles -r "$REALM" --uusername "$username" --rolename "$role"
  done
}

create_user user1 user1@gmail.com Ahmed ALAMI USER ADMIN
create_user user2 user2@gmail.com Sara BENNANI USER

echo
echo "Done. The client secret is not printed here."
echo "Read it in the admin console: Clients > $CLIENT_ID > Credentials > Client secret."
echo "Or run: docker exec $KC_CONTAINER /opt/keycloak/bin/kcadm.sh get clients/<id>/client-secret -r $REALM"
