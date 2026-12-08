Urban Wildlife Rescue Coordination System
CM2601 Object Oriented Development - Individual Coursework
Author: Dulith Athukorala | RGU ID: 2522834
=====================================================================

REQUIREMENTS
  Java Development Kit (JDK) 17 or newer, with "javac" and "java" on the PATH.
  No other software or internet connection is needed. JUnit 5 is bundled in lib/
  and is only used to run the automated tests.

HOW TO BUILD AND RUN  (open a terminal in this folder)
  Windows:          build.bat     then   run.bat
  macOS / Linux:    ./build.sh    then   ./run.sh
  Manual:           javac -d out <all .java files under src>
                    java -cp out rescue.Main
  Always start the program from this folder so that the data/ folder is found.

HOW TO RUN THE TESTS
  Windows:          test.bat
  macOS / Linux:    ./test.sh

FOLDERS
  src/    application source code (package rescue)
  test/   JUnit 5 unit, concurrency and file-integrity tests
  lib/    junit-platform-console-standalone-1.10.2.jar (tests only)
  data/   CSV data files loaded at start-up and saved on every change
  logs/   created at run time (rescue.log)
