#!/bin/bash
# offline checks of the engine: ./lab.sh sheet|village|land|<dir with block lists>
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; mkdir -p build/core build/lab
javac --release 17 -d build/core $(find core/src -name '*.java') && java -Xmx3g -cp build/core villagewand.core.Lab build/lab "$@"
