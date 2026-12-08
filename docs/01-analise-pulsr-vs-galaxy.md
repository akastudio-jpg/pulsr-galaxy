# 01 — Análise: Pulsr Original vs. Ecossistema Galaxy

## O que é o Pulsr (0xCodez/pulsr)

O Pulsr transforma dados passivos do relógio em métricas diárias acionáveis, 100% no dispositivo e sem assinatura:

- **Recovery (0–100%)**: combina HRV noturna (SDNN), FC de repouso (RHR), taxa respiratória e performance de sono contra uma linha de base móvel dos últimos **30 dias** (com *shrinkage* para um prior populacional nas primeiras noites; calibração completa após 7 noites).
- **Strain (0–21)**: carga cardiovascular minuto a minuto via **Banister TRIMP (1991)** e zonas de FC baseadas em **Tanaka (2001)** (`HRmax = 208 - 0.7 * idade`).
- **Sleep**: necessidade de sono (meta + débito dos últimos 3 dias + ajuste pelo Strain do dia anterior), eficiência, consistência de horários e horário recomendado para dormir.
- **Stress (0–3)**: média em janelas de 15 minutos fora de treinos, comparando FC atual com RHR.
- **Health Monitor & Body Age**: comparação de biomarcadores (VO₂ max, RHR, HRV, sono, passos, Zona 2–3) contra normas por idade/sexo.
- **Journal & Recovery Impact**: registro de hábitos diários e impacto percentual na recuperação do dia seguinte.
- **Coach on-device**: perguntas sobre seus dados rodando localmente.
- **Orb visual**: shader Metal que pulsa no ritmo da RHR e muda de cor conforme a zona de Recovery (verde ≥ 67, amarelo 34–66, vermelho < 34).

---

## Equivalência de Hardware & Plataforma

| Camada | Pulsr Original (Apple) | Nosso Setup (Samsung) | Viabilidade |
|---|---|---|---|
| **Relógio** | Apple Watch (watchOS 26+) | **Galaxy Watch 7 40mm** (Wear OS 5 / One UI 6 Watch) | Alta — BioActive Sensor atualizado com PPG multi-LED e IBI |
| **Celular** | iPhone (iOS 26+) | **Samsung Galaxy S25** (Android 15 / One UI 7) | Alta — hardware sobra para shaders e IA local |
| **Hub de Dados** | Apple HealthKit (leitura direta) | **Health Connect** + **Wear OS Data Layer** | Média/Alta — exige contornar lacuna de HRV do Samsung Health |
| **Motor de Cálculo** | `ScoreEngine.swift` (puro, sem UI) | `ScoreEngine.kt` (Kotlin puro / KMP) | Direta — fórmulas matemáticas abertas e documentadas |
| **Orb / UI** | SwiftUI Liquid Glass + Metal Shader (`Orb.metal`) | **Jetpack Compose** + **AGSL `RuntimeShader`** | Alta — Android 13+ suporta shaders AGSL nativos no Compose |
| **Coach Local** | Apple Foundation Models | **Gemini Nano (AICore / ML Kit)** ou LLM local / API opcional | Alta — S25 possui suporte a modelos on-device |

---

## O Principal Gargalo (e como resolver)

No iPhone, o Apple Watch grava tudo no **HealthKit** (incluindo HRV SDNN noturna) e qualquer app com permissão lê direto.

No ecossistema Samsung/Android:
1. O **Samsung Health** sincroniza passos, treinos, estágios do sono e FC básica com o **Health Connect** do Android.
2. **Porém**, o Samsung Health **não exporta de forma confiável a HRV bruta/noturna (nem temperatura da pele ou IBI)** para o Health Connect — ele consome isso internamente no próprio *Energy Score*.
3. **A solução para uso pessoal (sideloading):** o Galaxy Watch 7 permite ativar o **Developer Mode no Health Sensor Service** diretamente no relógio. Com isso, um app Wear OS próprio rodando no Watch 7 usa o **Samsung Health Sensor SDK** para capturar **IBI (Inter-Beat Interval)** e calcular **SDNN** e **RMSSD** diretamente, enviando os resumos ao S25 via Wearable Data Layer.
