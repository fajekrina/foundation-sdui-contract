# foundation-sdui-contract

Kontrak SDUI untuk service Spring: aturannya, autoconfig `SpecContract`, dan server conformance kit. Package `com.fajekrina.sduir.foundation.sdui.contract`.

| Folder | Isi |
|---|---|
| `config` | `SduiContractConfig`: autoconfig, bean `SpecContract` yang bisa diganti service |
| `constant` | `SduiSpec` (versi spec), `SduiHeaders`, `SduiOperation` (operasi API: nama, method, placeholder; tanpa path) |
| `exception` | `SduiException`, `SduiFault` (status + kode `SDUI-4xx`) |
| `model` | `ClientInfo` (`X-Sdui-Client`), `RouteMap` (path milik channel untuk setiap operasi) |
| `rule` | `SpecContract` (validasi, `rebase`), `SduiLocales` (bahasa), `SduiReleases` (release yang didapat app), `SduiNames` |
| `security` | `Signer`, `Ed25519Signer` (membuat envelope), `SduiEnvelopes` (memeriksanya) |
| `utils` | `SduiJson` (JSON kanonik, hash) |
| `sdui-r/spec/*.json` | spec, disalin dari `../../package/spec` lewat `./gradlew syncSpec`; `ContractTest` gagal bila beda |
| test fixtures `conformance` | server conformance kit: `DeliveryConformance`, `TemplateAuthoringConformance`, `PageAuthoringConformance`, `ActionConformance` |

Service mengambil kit dengan `testImplementation(testFixtures("com.fajekrina.sduir:foundation-sdui-contract:<versi>"))`,
lalu men-subclass suite untuk setiap bagian yang dilayaninya. Kasus uji bersama dengan package ada di
`../../package/spec/fixtures/cases/` (`SharedCasesTest`).

Dependensi: Spring Web, Spring Boot autoconfigure, dan Jackson 2 sebagai `compileOnly` (versi milik service),
`com.networknt:json-schema-validator`; kit menambah JUnit Jupiter API dan AssertJ. Spring hanya dipakai di `config/` dan
`exception/`: aturannya tetap fungsi murni (`ContractSpringTest`). Java 17. Versi mengikuti spec (`2.8.x`, sekarang `2.8.1`).

Build mandiri: `./gradlew build publishToMavenLocal` (urutan kedua library: `../publish-local.sh`).
Desain: `docs/ARSITEKTUR.md` (folder `docs/` tidak di-commit).
