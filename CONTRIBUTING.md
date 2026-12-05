# Contributing

Thanks for your interest in Simple Blog. The project is source-available under the [PolyForm Noncommercial License 1.0.0](LICENSE), and the owner also
offers a separate commercial license. To keep that possible, every contribution comes under the [Contributor License Agreement](CLA.md).

## How to contribute

1. Branch from `main`. One branch carries one feature.
2. If the change touches an API, update the spec first (`be/apispec.yaml`, `be/bookapispec.yaml` or `be/mcpapispec.yaml`),
   then the backend, then the frontend.
3. Follow the coding rules in [CLAUDE.md](CLAUDE.md).
4. Make sure the builds and tests pass:
   * `be/`: `./gradlew build`
   * `fe/`: `npm run lint` and `npm run build`
5. Open a pull request against `main` and fill in the template.

## Contributor License Agreement

Every pull request needs your agreement to [CLA.md](CLA.md). You keep your copyright; the agreement gives the owner
the right to use and relicense your contribution, including under commercial licenses.
You record your agreement by ticking the checkbox in the pull request template. A pull request without it will not be merged.
