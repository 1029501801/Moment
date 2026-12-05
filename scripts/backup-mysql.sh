#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "$SCRIPT_DIR/.." && pwd)"
BACKUP_DIR="${BACKUP_DIR:-/var/backups/moment}"
DAILY_RETENTION_DAYS="${BACKUP_DAILY_RETENTION_DAYS:-7}"
WEEKLY_RETENTION_DAYS="${BACKUP_WEEKLY_RETENTION_DAYS:-28}"

cd "$ROOT_DIR"
umask 077

case "$BACKUP_DIR" in
    /*) ;;
    *)
        echo "BACKUP_DIR must be an absolute path" >&2
        exit 1
        ;;
esac

BACKUP_DIR="$(realpath -m -- "$BACKUP_DIR")"
if [[ "$BACKUP_DIR" == "/" ]]; then
    echo "Refusing to use the filesystem root as BACKUP_DIR" >&2
    exit 1
fi

mkdir -p "$BACKUP_DIR/daily" "$BACKUP_DIR/weekly"

daily_dir="$BACKUP_DIR/daily"
weekly_dir="$BACKUP_DIR/weekly"

timestamp="$(date +%Y%m%dT%H%M%S%z)"
daily_file="$daily_dir/moment-$timestamp.sql.gz"
temporary_file="$daily_file.tmp"

cleanup() {
    rm -f -- "$temporary_file"
}
trap cleanup EXIT

docker compose exec -T mysql sh -ec '
    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump \
        --single-transaction \
        --quick \
        --routines \
        --triggers \
        --no-tablespaces \
        --set-gtid-purged=OFF \
        -uroot "$MYSQL_DATABASE"
' | gzip -9 > "$temporary_file"

if [[ ! -s "$temporary_file" ]]; then
    echo "Backup failed: dump is empty" >&2
    exit 1
fi

mv -- "$temporary_file" "$daily_file"

if [[ "$(date +%u)" == "7" ]]; then
    cp --preserve=mode,timestamps -- "$daily_file" "$weekly_dir/"
fi

find "$daily_dir" -maxdepth 1 -type f -user "$(id -u)" \
    -name 'moment-*.sql.gz' -mtime "+$DAILY_RETENTION_DAYS" -delete
find "$weekly_dir" -maxdepth 1 -type f -user "$(id -u)" \
    -name 'moment-*.sql.gz' -mtime "+$WEEKLY_RETENTION_DAYS" -delete

echo "Backup created: $daily_file"
