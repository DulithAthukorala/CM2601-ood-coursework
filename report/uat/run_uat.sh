#!/bin/sh
# CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
# Re-runs the user acceptance test sessions on fresh copies of the sample data and saves the
# console transcripts next to this script. Run from the repository root after app/build.sh.
HERE="$(cd "$(dirname "$0")" && pwd)"
APP="$(cd "$HERE/../../app" && pwd)"
WORK="$(mktemp -d)"
cp -r "$APP/data" "$WORK/data1"
cp -r "$APP/data" "$WORK/data2"
mkdir "$WORK/bad" && cp "$APP"/data/*.csv "$WORK/bad/"
cat >> "$WORK/bad/incidents.csv" <<'ROWS'
INC-0003,BIRD,Dup,INJURED,Somewhere,PARK,1,NO,,A,07700 900000,,2026-12-01T10:00,PENDING_ASSIGNMENT,47,MEDIUM,
INC-0012,FISH,Carp,INJURED,Pond,PARK,1,NO,,A,07700 900000,,2026-12-01T10:00,PENDING_ASSIGNMENT,47,MEDIUM,
INC-0013,BIRD,Gull,INJURED,Pond,PARK,1,NO,,A,07700 900000,,2026-12-01T10:00,ASSIGNED,47,MEDIUM,T99
ROWS
cd "$WORK" || exit 1
java -cp "$APP/out" rescue.Main data1 < "$HERE/session1_input.txt" > "$HERE/session1_output.txt" 2>&1
java -cp "$APP/out" rescue.Main data2 < "$HERE/session2_input.txt" > "$HERE/session2_output.txt" 2>&1
java -cp "$APP/out" rescue.Main data2 < "$HERE/session3_input.txt" > "$HERE/session3_restart_output.txt" 2>&1
java -cp "$APP/out" rescue.Main bad < "$HERE/session3_input.txt" > "$HERE/session4_corrupt_csv_output.txt" 2>&1
cd / && rm -rf "$WORK"
echo "UAT transcripts written to $HERE"
