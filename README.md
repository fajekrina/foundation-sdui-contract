# foundation-sdui-contract

Kontrak SDUI tanpa framework, package `com.fajekrina.sduir.sdui.contract`:

| Isi | |
|---|---|
| `sdui-r/spec/*.json` | spec (`sdui.schema.json`, `bounds.json`, `content.json`), disalin dari `../../package/spec` lewat `./gradlew syncSpec`; `ContractTest` gagal bila beda |
| `SpecContract` | validator payload terhadap spec |
| `SduiProblem` | tipe error kontrak |
| `SduiJson` | JSON kanonik (urutan kunci, hash) |
| `SduiEnvelopes` | memeriksa envelope bertanda tangan (`alg`, `keyId`, `payload`, `signature`) dengan kunci publik Ed25519, seperti yang dilakukan app |
| `SduiNames` | nama request yang dipanggil dokumen template / value set (`api`, `load`); dengan foundation-sdui: `ActionRegistry.missing(...)` |

Dependensi: Jackson 2 dan `com.networknt:json-schema-validator` saja (tanpa Spring di classpath). Java 17.
`foundation-sdui` membawanya sebagai `api`; yang hanya butuh validator atau pemeriksa envelope (batch, alat, tes) cukup memakai ini.

Build mandiri: `./gradlew build publishToMavenLocal` (urutan ketiga library: `../publish-local.sh`).
