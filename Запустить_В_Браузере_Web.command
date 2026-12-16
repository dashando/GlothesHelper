#!/bin/bash
set -e
DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
cd "$DIR/ClothesHelper_App"

if [ -z "$JAVA_HOME" ]; then
  if [ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]; then
    export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
  elif [ -d "$HOME/Applications/PyCharm.app/Contents/jbr/Contents/Home" ]; then
    export JAVA_HOME="$HOME/Applications/PyCharm.app/Contents/jbr/Contents/Home"
  fi
fi

DIST_DIR="$DIR/ClothesHelper_App/webApp/build/dist/wasmJs/productionExecutable"
if [ ! -f "$DIST_DIR/index.html" ]; then
  echo "Собираем веб-версию WARDROBE-AI..."
  ./gradlew :webApp:wasmJsBrowserDistribution
fi

echo "Запуск локального веб-сервера WARDROBE-AI на http://127.0.0.1:8088"
echo "Для остановки закройте это окно или нажмите Ctrl+C."
(sleep 1 && open "http://127.0.0.1:8088") &
cd "$DIST_DIR"
python3 -m http.server 8088 --bind 127.0.0.1
