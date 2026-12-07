#!/bin/bash
set -euo pipefail

directorioBackups="$(cd "$(dirname "$0")/.." && pwd)/backups"
contenedor="barberpro-db"
fecha=$(date +%Y%m%d_%H%M%S)
archivo="$directorioBackups/barberpro_$fecha.sql.gz"

mkdir -p "$directorioBackups"

docker exec "$contenedor" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -uroot --single-transaction --routines --databases barberpro' | gzip > "$archivo"

if [ ! -s "$archivo" ]; then
  echo "$(date '+%F %T') ERROR respaldo vacio" >> "$directorioBackups/backup.log"
  exit 1
fi

find "$directorioBackups" -name "barberpro_*.sql.gz" -mtime +7 -delete
echo "$(date '+%F %T') OK $archivo" >> "$directorioBackups/backup.log"