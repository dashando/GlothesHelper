#!/bin/bash
DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
cd "$DIR/ClothesHelper_App"

if [ -z "$JAVA_HOME" ]; then
  if [ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]; then
    export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
  elif [ -d "$HOME/Applications/PyCharm.app/Contents/jbr/Contents/Home" ]; then
    export JAVA_HOME="$HOME/Applications/PyCharm.app/Contents/jbr/Contents/Home"
  fi
fi

./gradlew :desktopApp:run
