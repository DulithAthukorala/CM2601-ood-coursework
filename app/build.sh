#!/bin/sh
# CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
# Compiles all main source files into the "out" folder. Requires JDK 17 or newer.
cd "$(dirname "$0")" || exit 1
rm -rf out
find src -name '*.java' | sed 's/.*/"&"/' > sources.txt
javac -encoding UTF-8 -d out @sources.txt
RESULT=$?
rm -f sources.txt
[ $RESULT -eq 0 ] && echo "Build successful. Run the application with ./run.sh" || echo "Build FAILED."
exit $RESULT
