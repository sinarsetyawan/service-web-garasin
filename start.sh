#!/usr/bin/env bash
# Start API (production) di background
set -e
cd "$(dirname "$0")"

JAR=target/mitra-bengkel-0.0.1-SNAPSHOT.jar
PID_FILE=app.pid
LOG_FILE=app.log

if [ ! -f "$JAR" ]; then
  echo "!! JAR belum ada. Jalankan ./build.sh dulu."
  exit 1
fi

if [ -f "$PID_FILE" ] && kill -0 "$(cat "$PID_FILE")" 2>/dev/null; then
  echo "!! Sudah berjalan (PID $(cat "$PID_FILE")). Jalankan ./stop.sh dulu."
  exit 1
fi

# Muat variabel dari .env (production) secara AMAN.
# Jangan pakai `source`/`.` karena nilai bisa mengandung spasi, '<', '>', '*'
# (mis. RESEND_FROM=Mitra Garasin <noreply@garasin.com>) yang ditafsirkan shell.
# Setiap baris di-export apa adanya: split hanya di '=' pertama, tanpa evaluasi.
if [ -f .env ]; then
  while IFS= read -r line || [ -n "$line" ]; do
    case "$line" in
      ''|\#*) continue ;;   # lewati baris kosong & komentar
      *=*)    export "$line" ;;
    esac
  done < .env
fi

echo ">> Start API (production)..."
nohup java -jar "$JAR" > "$LOG_FILE" 2>&1 &
echo $! > "$PID_FILE"
echo ">> Berjalan dengan PID $(cat "$PID_FILE"). Log: tail -f $LOG_FILE"
