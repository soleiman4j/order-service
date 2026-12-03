#!/usr/bin/env bash

OUTPUT="changes-$(date +%Y%m%d-%H%M%S).txt"
git diff HEAD > "$OUTPUT"

split -l 200 -d -a 3 --additional-suffix=.txt "$OUTPUT" "${OUTPUT%.txt}-part-"