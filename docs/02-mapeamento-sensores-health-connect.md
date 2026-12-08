# 02 — Mapeamento de Sensores, Health Connect e Samsung SDK

Para alimentar o `ScoreEngine` com fidelidade ao Pulsr, cada métrica de entrada precisa de uma fonte clara entre o **Galaxy Watch 7 (40mm)** e o **Galaxy S25**.

## Tabela de Mapeamento de Métricas

| Métrica (Pulsr) | Fonte no Android (Health Connect) | Fonte Direta no Watch 7 (Samsung Health Sensor SDK) | Observações Práticas |
|---|---|---|---|
| **Heart Rate (por min)** | `HeartRateRecord` | `HealthTrackerType.HEART_RATE_CONTINUOUS` | Samsung Health sincroniza FC com Health Connect; Watch direto dá granularidade de 1 Hz/1 min sem gaps. |
| **HRV durante o sono (SDNN)** | `HeartRateVariabilityRmssdRecord` *(lacuna do Samsung Health)* | `HealthTrackerType.HEART_RATE_CONTINUOUS` → **IBI** | **Ponto crítico:** usar IBI do Sensor SDK no Watch 7 para calcular **SDNN** (igual ao Pulsr) e **RMSSD** durante a janela de sono. |
| **Resting Heart Rate (RHR)** | `RestingHeartRateRecord` | Derivado do menor bloco estável durante o sono | Se o Health Connect não tiver RHR diário, calcular o percentil baixo (ou menor média móvel de 30 min) da FC noturna. |
| **Respiratory Rate** | `RespiratoryRateRecord` | Derivado / Samsung Health | Caso não venha via Health Connect, pode ser opcional (o Pulsr já redistribui os pesos se `resp` estiver ausente!). |
| **Sleep Stages** | `SleepSessionRecord` | `HealthTrackerType.SLEEP` / Health Connect | Samsung Health exporta sessões e estágios (`AWAKE`, `LIGHT`, `DEEP`, `REM`) para o Health Connect. |
| **SpO₂ e Temp. de Pele** | `OxygenSaturationRecord` / `SkinTemperatureRecord` | `HealthTrackerType.SPO2` / `SKIN_TEMPERATURE` | Usados principalmente no **Health Monitor** (não bloqueiam Recovery/Strain). |
| **Workouts, Passos, VO₂ max** | `ExerciseSessionRecord`, `StepsRecord`, `Vo2MaxRecord` | Health Connect no S25 | Sincronizados automaticamente pelo Samsung Health para o Health Connect. |

---

## Detalhes Importantes do Algoritmo do Pulsr

1. **Pesos adaptativos no Recovery:**
   ```text
   composite = (0.55*z_hrv + 0.25*z_rhr + 0.05*z_resp + 0.15*z_sleep) / (soma dos pesos disponíveis)
   ```
   Se a taxa respiratória não estiver disponível via Health Connect, o algoritmo **não quebra** — ele normaliza automaticamente pela soma dos pesos presentes (`0.55 + 0.25 + 0.15 = 0.95`).

2. **SDNN vs. RMSSD:**
   - O Apple Watch grava `SDNN` no HealthKit.
   - O padrão do Android Health Connect é `RMSSD`.
   - Capturando **IBI (Intervalos R-R em ms)** diretamente no Galaxy Watch 7 via Samsung Health Sensor SDK, podemos calcular **ambos** (`SDNN` para paridade exata com o prior de `ln(45 ms)` do Pulsr, e `RMSSD` como métrica complementar).

3. **Janela da Noite:**
   - Uma noite pertence ao dia em que você acorda (amostras iniciando entre `15:00` do dia anterior e `15:00` do dia atual).
   - Noites com menos de `2h` são tratadas como cochilos (*naps*) e ignoradas para o Recovery.
