#!/usr/bin/env bash
# Build production JAR (Spring Boot)
set -e
cd "$(dirname "$0")"

echo ">> Build service-mitra-bengkel (production)..."
./mvnw clean package -DskipTests

echo ">> Selesai. Artefak:"
ls -1 target/*.jar
