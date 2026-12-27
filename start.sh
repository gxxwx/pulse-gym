#!/bin/sh
set -eu
cd "$(dirname "$0")"
if ! command -v java >/dev/null 2>&1; then
    echo "Установите JDK 17 и повторите запуск."
    exit 1
fi
if [ ! -f Pulse.jar ]; then
    echo "Первая сборка требует JDK 17 и подключения к интернету."
    sh gradlew bootJar -Pvaadin.productionMode=true
    cp build/libs/pulse-1.0.jar Pulse.jar
fi
echo "Пульс. После запуска откройте http://localhost:8080 в браузере."
echo "Администратор — admin / admin. Тренер — coach / coach."
exec java -jar Pulse.jar "$@"
