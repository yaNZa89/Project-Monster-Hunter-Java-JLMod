# Reverse-engineering and audit tools

## DoJa runtime investigation

- `audit_doja_package.py` reads the exact JAM/JAR/SP package in the repository.
- It inventories ZIP entries and hashes, parses Java class constant pools, lists referenced classes and member signatures, and fingerprints the opaque SP file without modifying it.
- Run locally with:

```sh
python3 tools/audit_doja_package.py \
  --jam mhi_9_ID.jam \
  --jar mhi_9_ID.jar \
  --sp mhi_9_ID.sp \
  --out doja-game-audit
```

Or run GitHub Actions workflow **Audit Monster Hunter DoJa package** and download the `monster-hunter-doja-api-audit` artifact.

The bytecode inventory is the first compatibility map, not a complete disassembly or proof that every referenced API is needed at runtime. Follow it with method-level disassembly, control-flow analysis and tests against the reference runtime.

## Asset and renderer investigation

Planned utilities:
- extract the indexed resource container(s) from the current game package;
- inventory and hash all extracted resources;
- validate model, animation, texture, terrain, and collision structures;
- export a renderer-neutral intermediate format for host-side previews;
- provide fixture-based parser tests and malformed-input tests.

Important: the current mhi_9_ID.jar is a different-sized variant from the earlier mhi_9.jar copy. Tools must be run against the exact current repository files, and old extraction results must not be silently reused.

## Legacy scaffold warning

The files under `src/com/yanza89/monsterhunter/` and the root `build.xml` are remnants of the abandoned MIDlet-conversion experiment. They are not the implementation base for the current project. The current target is a DoJa compatibility runtime integrated into JL-Mod, with the original game bytecode and assets preserved.
