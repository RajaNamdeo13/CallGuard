# Test suite

Run `./tests/run.sh` or `make test`.

The frontend suite verifies the deterministic dashboard contract. The backend JUnit suite verifies identity-before-sensitive-access and duplicate-side-effect invariants. The engine contracts also cover bounded reordering, late/duplicate events, stable shard routing, offline replay, masking, malformed inputs, and online/offline parity surfaces.
