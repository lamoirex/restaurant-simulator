#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p out
find src tests -name '*.java' > out/sources.txt
javac -encoding UTF-8 -d out @out/sources.txt
for test in OrderTest ConfigTest StatisticsTest SimulationTest ProducerTest ConsumerTest IntegrationTest; do
    java -cp out "restaurant.$test"
done
