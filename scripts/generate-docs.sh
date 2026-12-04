#!/usr/bin/env bash

# https://dart.dev/tools/dart-doc
#
# Usage:
#
# source ./scripts/dev-env-setup.sh

# Declare script and project paths.
SCRIPT_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" &> /dev/null && pwd)
PROJECT_DIR="$SCRIPT_DIR/.."

# Change current working directory.
cd "$PROJECT_DIR" 

# Generate the documentation to the `doc` directory.
# Remove the previous docs first, `dart doc` doesn't remove pages of removed elements.
rm -rf doc/api
dart doc . || exit 1

# Remove the topic pages dartdoc adds under each display name (e.g. `Start Screen-topic.html`). They only redirect to
# the topic page under its key (`StartScreen-topic.html`), and nothing links to them.
for page in doc/api/topics/*-topic.html; do
  if grep -q 'http-equiv="refresh"' "$page"; then rm -f "$page"; fi
done

# Fix the links of the guides in `docs`, which are included as topics, see `dartdoc_options.yaml`.
dart run scripts/fix_doc_links.dart
