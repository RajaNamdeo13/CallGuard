# Build provenance

The Dockerfile base references are pinned by immutable OCI index digest. Docker's digest documentation explains that tags can move while a digest identifies exact content, and that multi-platform tags resolve through an index ([Docker documentation](https://docs.docker.com/dhi/explore/security-concepts/digests/)).

The recorded values were retrieved from the official Docker Hub registry tag API on 2026-12-06:

- `node:20.18.0-bookworm-slim` — `sha256:28fbbb764069c698ead61d6a739a7615e8f0e07a4b8fe1473ceca70c1c3d6aaa` ([tag API](https://registry.hub.docker.com/v2/repositories/library/node/tags/20.18.0-bookworm-slim)).
- `eclipse-temurin:21-jdk` — `sha256:c861c938f5ca89b5f2c22ac53d1dc270a1b029bace4fbccb6aa7966d569656d0` ([tag API](https://registry.hub.docker.com/v2/repositories/library/eclipse-temurin/tags/21-jdk)).
- `eclipse-temurin:21-jre` — `sha256:6685f53f44eb3e4878625c6995e05384066e9d400df2eb18fcc7888740492ec7` ([tag API](https://registry.hub.docker.com/v2/repositories/library/eclipse-temurin/tags/21-jre)).

These records returned `application/vnd.oci.image.index.v1+json`. They establish the manifest digest values only; the image itself has not been built or run because Docker is unavailable in this sandbox.

## References

[1]: https://docs.docker.com/dhi/explore/security-concepts/digests/ "Docker image digests"
[2]: https://registry.hub.docker.com/v2/repositories/library/node/tags/20.18.0-bookworm-slim "Node image registry tag metadata"
[3]: https://registry.hub.docker.com/v2/repositories/library/eclipse-temurin/tags/21-jdk "Temurin JDK registry tag metadata"
[4]: https://registry.hub.docker.com/v2/repositories/library/eclipse-temurin/tags/21-jre "Temurin JRE registry tag metadata"
