# 04 — Roadmap de Implementação

## Fase 1 — Fundação & `ScoreEngine.kt` (S25 Standalone / Demo)
- [x] Criar projeto Gradle multi-módulo (`:core:engine`, `:app`, `:wear`).
- [x] Portar `ScoreEngine.swift` → `ScoreEngine.kt` com testes unitários validando os mesmos inputs/outputs do `docs/ALGORITHMS.md` do Pulsr:
  - Baseline de 30 dias + prior shrinkage (4 noites).
  - Recovery (0–100%), Strain (Banister TRIMP + Tanaka), Sleep Need/Performance, Stress (0–3), Body Age.
- [x] Criar `DemoDataSource`, `JournalEngine` e `Insights` em Kotlin para validar UI, tendências e Body Age.

## Fase 2 — Integração Health Connect no Galaxy S25
- [x] Configurar permissões e `HealthConnectDataSource` (`HeartRate`, `RestingHeartRate`, `SleepSession`, `Steps`, `ExerciseSession`, `Vo2Max`, `HeartRateVariabilityRmssd`, `RespiratoryRate`, `OxygenSaturation`, `SkinTemperature`).
- [x] Implementar cálculo de RHR fallback a partir da FC noturna caso `RestingHeartRateRecord` não esteja presente.
- [ ] Testar no Galaxy S25 físico via Android Studio / ADB quais dados o Samsung Health já está escrevendo no Health Connect.

## Fase 3 — Companion App no Galaxy Watch 7 (40mm)
- [x] Configurar módulo `:wear` (Wear OS 5 / API 34+) com `IbiNightCollector` + Wearable Data Layer.
- [ ] Baixar o Samsung Health Sensor SDK (`.aar`) para `wear/libs/`, ativar Developer Mode no Watch 7 e conectar `HEART_RATE_CONTINUOUS` (IBI).
- [ ] Criar **Tile** do Galaxy Watch 7 com Recovery, Strain e Sleep do dia.

## Fase 4 — Experiência Completa (Orb, Journal & Coach)
- [x] Implementar Orb em **AGSL `RuntimeShader`** (`PulsrOrb.kt`) e tela `TodayScreen` no Jetpack Compose.
- [ ] Implementar telas de **Journal & Recovery Impact**, **Trends** e **Body Age**.
- [ ] Integrar **Coach on-device** (Gemini Nano / AICore no Galaxy S25 + fallback determinístico offline).
