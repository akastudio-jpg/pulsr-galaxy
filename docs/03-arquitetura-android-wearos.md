# 03 — Arquitetura Alvo (Android + Wear OS)

A arquitetura proposta espelha a simplicidade do `pulsr` original (`Shared/` + `iOS/` + `Watch/`), adaptada para Kotlin moderno.

## Estrutura de Módulos

```text
pulsr-galaxy/
├── core/
│   ├── model/        # Modelos de domínio (DailyMetrics, SleepSession, Workout, JournalEntry)
│   └── engine/       # ScoreEngine.kt (porta 1:1 das fórmulas do Pulsr + cálculo de SDNN/RMSSD a partir de IBI)
├── app/              # App Android para o Samsung Galaxy S25 (Jetpack Compose + Material 3 / Glass)
│   ├── data/         # HealthConnectDataSource + Room DB (cache local, baselines, journal) + Wearable Listener
│   ├── ui/           # Today (Orb AGSL), Recovery, Strain, Sleep, Stress, Body Age, Trends, Journal, Coach
│   └── ai/           # Coach local (Gemini Nano / AICore ou fallback determinístico offline)
└── wear/             # App Wear OS para o Galaxy Watch 7 (40mm)
    ├── sensors/      # Samsung Health Sensor SDK (IBI noturno, FC contínua, SpO2/Temp)
    ├── sync/         # Wearable Data Layer API (envio de pacotes compactos ao S25)
    └── ui/           # Glance / Compose for Wear OS (Today Tile + tela rápida de Recovery/Strain/Sleep)
```

---

## Escolhas Técnicas para o Galaxy S25 & Watch 7

- **Linguagem:** Kotlin 2.x (100% nativo, zero overhead).
- **Persistência Local:** Room (SQLite) no S25 para guardar histórico de 30+ dias, baselines, entradas do Journal e pacotes de IBI/HRV vindos do Watch 7. Tudo 100% local, sem servidor externo.
- **Visual do Orb:** `AGSL RuntimeShader` no Jetpack Compose (equivalente direto ao `Orb.metal` do iOS), animado na frequência da sua FC de repouso e mudando de paleta entre Verde (`>= 67`), Amarelo (`34–66`) e Vermelho (`< 34`).
- **Modo Demo (`-demo`):** assim como no Pulsr original, incluir um `DemoDataSource` com dados sintéticos realistas para testar toda a UI e os cálculos no S25 antes mesmo de parear os sensores do Watch 7.

---

## Como funciona o modo pessoal no Galaxy Watch 7 (sem burocracia de loja)

Para publicar um app usando o *Samsung Health Sensor SDK* na Play Store é exigida aprovação comercial de parceiro da Samsung. Porém, **para uso pessoal no próprio relógio**:
1. Ativar **Opções de Desenvolvedor** no Galaxy Watch 7 e depuração via ADB/Wi-Fi.
2. Ativar o **Developer Mode** dentro das configurações do *Health Sensor Service* no relógio.
3. Instalar o APK `:wear` diretamente via `adb install`.

Isso libera acesso direto aos fluxos de IBI e PPG do BioActive Sensor sem precisar de conta paga ou aprovação comercial.
