#!/usr/bin/env bash
set -Eeuo pipefail

DOMAIN="${1:-${DOMAIN:-}}"

if [[ -z "$DOMAIN" ]]; then
    echo "Usage: $0 <domain>" >&2
    exit 1
fi

base_url="https://$DOMAIN"
tls_options=()
if [[ "${SMOKE_INSECURE_TLS:-0}" == "1" ]]; then
    tls_options+=(--insecure)
fi

health="$(curl "${tls_options[@]}" --fail --silent --show-error "$base_url/api/actuator/health")"

if [[ "$health" != *'"status":"UP"'* ]]; then
    echo "Health check failed: $health" >&2
    exit 1
fi

root_status="$(curl "${tls_options[@]}" --silent --show-error --output /dev/null --write-out '%{http_code}' "$base_url/")"
api_status="$(curl "${tls_options[@]}" --silent --show-error --output /dev/null --write-out '%{http_code}' "$base_url/api/dashboard")"
headers="$(curl "${tls_options[@]}" --silent --show-error --dump-header - --output /dev/null "$base_url/api/actuator/health")"
hsts_count="$(printf '%s' "$headers" | tr -d '\r' | grep -ci '^Strict-Transport-Security:' || true)"

if [[ "$root_status" != "200" ]]; then
    echo "Expected the PWA root to return 200, got $root_status" >&2
    exit 1
fi

if [[ "$api_status" != "401" ]]; then
    echo "Expected an unauthenticated API request to return 401, got $api_status" >&2
    exit 1
fi

if [[ "$hsts_count" != "1" ]]; then
    echo "Expected exactly one Strict-Transport-Security header, got $hsts_count" >&2
    exit 1
fi

echo "HTTPS smoke check passed for $DOMAIN"
