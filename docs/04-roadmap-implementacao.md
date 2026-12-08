# 04 — Roadmap de Implementação

## Fase 1 — Fundação & `ScoreEngine.kt` (S25 Standalone / Demo)
- [x] Criar projeto Gradle multi-módulo (`:core:engine`, `:app`, `:wear`).
- [x] Portar `ScoreEngine.swift` → `ScoreEngine.kt` com testes unitários validando os mesmos inputs/outputs do `docs/ALGORITHMS.md` do Pulsr:
  - Baseline de 30 dias + prior shrinkage (4 noites).
  - Recovery (0–100%), Strain (Banister TRIMP + Tanaka), Sleep Need/Performance, Stress (0–3), Body Age.
- [ ] Criar `DemoDataSource` para validar UI e gráficos no Galaxy S25 imediatamente.

## Fase 2 — Integração Health Connect no Galaxy S25
- [ ] Configurar permissões do **Health Connect** (`HeartRate`, `RestingHeartRate`, `SleepSession`, `Steps`, `ExerciseSession`, `Vo2Max`, `HeartRateVariabilityRmssd`).
- [ ] Testar na prática quais dados o **Samsung Health** do S25 + Watch 7 já está escrevendo no Health Connect.
- [ ] Implementar cálculo de RHR fallback a partir da FC noturna caso `RestingHeartRateRecord` não esteja presente.

## Fase 3 — Companion App no Galaxy Watch 7 (40mm)
- [ ] Configurar projeto `:wear` (Wear OS 5 / API 34+).
- [ ] Integrar **Samsung Health Sensor SDK** (com Developer Mode ativado no Watch 7) para captura de **IBI** durante o sono.
- [ ] Calcular `SDNN` e `RMSSD` no relógio (ou enviar blocos compactos para o S25 calcular) via `Wearable Data Layer`.
- [ ] Criar **Tile** do Galaxy Watch 7 com Recovery, Strain e Sleep do dia.

## Fase 4 — Experiência Completa (Orb, Journal & Coach)
- [ ] Implementar Orb em **AGSL `RuntimeShader`** no Jetpack Compose.
- [ ] Implementar tela de **Journal & Recovery Impact** (correlação de hábitos com Recovery do dia seguinte).
- [ ] Integrar **Coach on-device** (Gemini Nano / AICore no Galaxy S25 + fallback determinístico offline).
