# Reverse-engineering tools

Planned utilities:
- enumerate the current JAR entries and class files;
- extract the indexed resource container(s) from the current game package;
- inventory and hash all extracted resources;
- validate model, animation, texture, terrain, and collision structures;
- export a renderer-neutral intermediate format for host-side previews;
- provide fixture-based parser tests and malformed-input tests.

Important: the current mhi_9_ID.jar is a different-sized variant from the earlier mhi_9.jar copy. Tools must be run against the exact current repository files, and old extraction results must not be silently reused.
