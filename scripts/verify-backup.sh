#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "$SCRIPT_DIR/.." && pwd)"
BACKUP_DIR="${BACKUP_DIR:-/var/backups/moment}"
BACKUP_FILE="${1:-}"

cd "$ROOT_DIR"

if [[ -z "$BACKUP_FILE" ]]; then
    BACKUP_FILE="$(find "$BACKUP_DIR/daily" -type f -name 'moment-*.sql.gz' -print | sort | tail -n 1)"
fi

if [[ -z "$BACKUP_FILE" || ! -r "$BACKUP_FILE" ]]; then
    echo "Backup file not found or not readable: ${BACKUP_FILE:-<latest>}" >&2
    exit 1
fi

verify_db="moment_restore_check_$(date +%Y%m%d%H%M%S)_$$"

cleanup() {
    docker compose exec -T -e VERIFY_DB="$verify_db" mysql sh -ec '
        MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot \
            -e "DROP DATABASE IF EXISTS \`$VERIFY_DB\`"
    ' >/dev/null 2>&1 || true
}
trap cleanup EXIT

docker compose exec -T -e VERIFY_DB="$verify_db" mysql sh -ec '
    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot \
        -e "CREATE DATABASE \`$VERIFY_DB\` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci"
'

gzip -dc -- "$BACKUP_FILE" | docker compose exec -T -e VERIFY_DB="$verify_db" mysql sh -ec '
    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot "$VERIFY_DB"
'

task_count="$(
    docker compose exec -T -e VERIFY_DB="$verify_db" mysql sh -ec '
        MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --batch --skip-column-names \
            -e "SELECT COUNT(*) FROM \`$VERIFY_DB\`.moment_task"
    '
)"

migration_count="$(
    docker compose exec -T -e VERIFY_DB="$verify_db" mysql sh -ec '
        MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --batch --skip-column-names \
            -e "SELECT COUNT(*) FROM \`$VERIFY_DB\`.flyway_schema_history WHERE success = 1"
    '
)"

if [[ ! "$task_count" =~ ^[0-9]+$ || ! "$migration_count" =~ ^[0-9]+$ || "$migration_count" -lt 1 ]]; then
    echo "Restore verification failed: unexpected query result" >&2
    exit 1
fi

echo "Restore verified: $BACKUP_FILE"
echo "Tasks: $task_count; successful migrations: $migration_count"
