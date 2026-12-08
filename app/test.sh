#!/bin/sh
# CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
# Compiles the application and the JUnit 5 tests, then runs every test.
cd "$(dirname "$0")" || exit 1
JUNIT=lib/junit-platform-console-standalone-1.10.2.jar
rm -rf out-test
find src test -name '*.java' | sed 's/.*/"&"/' > sources.txt
javac -encoding UTF-8 -cp "$JUNIT" -d out-test @sources.txt
RESULT=$?
rm -f sources.txt
[ $RESULT -ne 0 ] && echo "Test compilation FAILED." && exit $RESULT
java -jar "$JUNIT" execute --class-path out-test --scan-class-path --disable-banner --details=tree
