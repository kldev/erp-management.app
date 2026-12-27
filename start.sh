#!/usr/bin/env bash
# Runs the application from the sources with one command. The work is done by infrastructure/start.sh.
# Keep the commands in line with start.ps1.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")"

usage() {
    cat <<'USAGE'
Usage: ./start.sh [OPTION] [--telemetry]

  (none)        Start the database, the API, the made-up outside services and the front end: http://localhost:3000
  --seed        Add sample data to the running application. Data that is already there does not change
  --perf        REPLACE the whole database with a large made-up one. All data in it is lost
  --telemetry   Alone or after --perf: also show traces and metrics of the API in a panel
  --ps          Show the containers
  -l, --logs    Follow the logs
  --stop        Stop everything, the data stays
  -c, --clean   Remove the containers together with ALL data
  -h, --help    Show this help

Only Docker is needed. The settings are in infrastructure/.env, made from .env.example at the first start.
The demo with sample data is separate: ./showcase/start.sh
USAGE
}

case "${1:-}" in
    -h|--help) usage; exit 0 ;;
    ""|--telemetry) set -- --dev "$@" ;;
    --seed|--perf|--ps|-l|--logs|--stop|-c|--clean) ;;
    *) echo "Unknown option: $1" >&2; usage >&2; exit 1 ;;
esac

if [ ! -f infrastructure/.env ]; then
    ./infrastructure/start.sh --init-env
fi
exec ./infrastructure/start.sh "$@"
