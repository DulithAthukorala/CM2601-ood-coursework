#!/bin/sh
# CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
# Starts the console application (builds first if needed).
cd "$(dirname "$0")" || exit 1
[ -f out/rescue/Main.class ] || ./build.sh || exit 1
java -cp out rescue.Main "$@"
