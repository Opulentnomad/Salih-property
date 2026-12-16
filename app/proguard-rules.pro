# No custom rules needed. Room, Navigation and kotlinx.serialization ship their own consumer rules;
# Bouncy Castle needs none (checked after shrinking by tools/r8-smoke/run.sh). With no trusted
# dataset key, R8 removes the signature code as unreachable; it is kept once a key is added.
