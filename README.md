# Pulsr Galaxy — Port & Adaptação para Galaxy Watch 7 + Samsung S25

> Projeto de pesquisa, arquitetura e implementação para trazer a experiência do [0xCodez/pulsr](https://github.com/0xCodez/pulsr) (Recovery, Strain, Sleep, Stress, Body Age, Journal e Coach on-device) para o ecossistema **Samsung Galaxy Watch 7 (40mm)** + **Samsung Galaxy S25**.

## Por que este projeto existe?

O **Pulsr** original é um projeto open-source (licença MIT) escrito em **Swift / SwiftUI** exclusivo para **Apple Watch + iPhone**, usando **HealthKit**, **Metal shaders** e **Apple Intelligence**.

O objetivo deste repositório é documentar e estruturar como trazer exatamente os mesmos algoritmos transparentes, foco em privacidade (on-device, sem assinatura) e visual fluido para o hardware que temos em mãos:
- **Relógio:** Samsung Galaxy Watch 7 (40mm, Wear OS 5 / One UI 6 Watch, BioActive Sensor)
- **Celular:** Samsung Galaxy S25 (Android 15 / One UI 7, Health Connect nativo, Snapdragon 8 Elite / suporte a IA on-device)

## Estrutura das Notas

1. [**01 — Análise: Pulsr Original vs. Ecossistema Galaxy**](docs/01-analise-pulsr-vs-galaxy.md)
   Comparação direta das stacks, o que funciona de imediato e onde estão os gargalos (especialmente o acesso à **HRV/IBI** no Samsung Health).
2. [**02 — Mapeamento de Sensores, Health Connect e Samsung SDK**](docs/02-mapeamento-sensores-health-connect.md)
   De onde vêm cada métrica (`HR`, `HRV SDNN/RMSSD`, `RHR`, `Resp Rate`, `Sleep Stages`, `Temp`, `SpO2`, `VO2 max`) no Galaxy Watch 7 e S25.
3. [**03 — Arquitetura Alvo (Android + Wear OS)**](docs/03-arquitetura-android-wearos.md)
   Desenho modular em Kotlin (`:core:engine`, `:app` S25 com Jetpack Compose + AGSL Shader, `:wear` Galaxy Watch 7 com Samsung Health Sensor SDK).
4. [**04 — Roadmap de Implementação**](docs/04-roadmap-implementacao.md)
   Plano prático em fases, do MVP de leitura + `ScoreEngine` em Kotlin até o app no Watch 7 e Coach on-device.

## Referência Original

- Repositório base: https://github.com/0xCodez/pulsr (MIT License)
- Algoritmos base: `docs/ALGORITHMS.md` do repositório original (Banister TRIMP 1991, Tanaka 2001 HRmax, Z-score sobre baseline de 30 dias com *prior shrinkage* de 4 noites).
