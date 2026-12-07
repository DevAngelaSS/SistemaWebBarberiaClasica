#!/bin/bash
set -euo pipefail

if [ $# -ne 1 ]; then
  echo "Uso: ./restore.sh ruta/al/respaldo.sql.gz"
  exit 1
fi

gunzip -c "$1" | docker exec -i barberpro-db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"'