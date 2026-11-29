# MOD — Revisión del modelo: agentes, lógica y código sin uso

[← Volver al índice](../README.md)

Estado: **propuesta con las 5 decisiones tomadas, sin cambios en el modelo.** Base: `main` @ `32638c5` (ADR-074), `.alp` SHA-256 `99e1f3e9…be28` (coincide con `model_src/MANIFIESTO.md`).

Método: lectura del `.alp` completo con un script que cuenta, para cada función, parámetro y variable, cuántas veces aparece en **todo** el resto del archivo (código, flujo, tablero, experimentos y clases Java). Un elemento "sin uso" no aparece en ningún lado; uno "sólo se escribe" se actualiza pero nadie lo lee, ni siquiera el tablero.

## 1. Resumen

| Pregunta | Respuesta corta |
|---|---|
| ¿Los agentes son los correctos? | **A medias.** Planta, Depósito, Terminal y Pedido están bien. `Envio` y `ContenedorExportacion` son la misma cosa partida en dos; `LoteProducto` y `PlanLogistico` no tienen comportamiento y podrían ser clases Java; `Camion` es sólo la unidad del pool con 6 de 9 datos sin leer. Reordenando se liberan **3 de los 10 lugares** de PLE. |
| ¿La lógica es la correcta? | **Sí en lo físico** (inventario por capas, paso diario en orden fijo, capacidad finita, controles C-01..C-12). Los problemas son de forma: `Main` concentra 285 funciones y 10.000 líneas, conviven caminos "de regresión" que ningún escenario usa, y **todas las comparaciones entre escenarios están viejas** (el barrido no se corre desde el arreglo de ADR-063). |
| ¿Hay código sin uso? | **Sí:** 20 funciones nunca llamadas, 13 parámetros nunca leídos, 53 variables que se calculan y nadie lee, 6 estados/opciones declarados y nunca usados, y 2 caminos de regresión que ningún escenario activa. |

## 2. Agentes

### 2.1 Evaluación de los 10 tipos actuales

| Agente | Qué hace hoy | ¿Correcto? | Propuesta |
|---|---|---|---|
| `Main` | coordina todo: 285 funciones, ~10.000 líneas (≈2.700 de auditoría/exportación/validación, ≈700 de vista de red) | No: es el "todo" del modelo | dejarlo como orquestador del paso diario y mover auditoría, exportación y vista de red a las clases Java que ya existen (`AuditoriaRed`, `RegistroCostos`) o a clases nuevas |
| `Planta` | produce y deriva su stock de las capas | Sí | sacar las 3 variables de consolidación que nadie lee |
| `Deposito` | capacidad por tramo, tarifas, stock derivado | Sí | siguen siendo 7 objetos fijos en `Main` (H-08); ver decisión D3 |
| `Terminal` | sólo cotiza consolidación | Sí (nodo) | sacar 4 contadores que nadie lee |
| `Pedido` | demanda, saldos, asignaciones | Sí | sacar 8 campos que sólo se escriben y 5 estados sin uso |
| `LoteProducto` | identidad comercial; los saldos viven en `Capa` | Agente sin conducta | pasar a clase Java (como `Capa`): libera 1 lugar |
| `Camion` | unidad del `ResourcePool` de portacontenedores | Mínimo | dejarlo sólo como unidad del pool, sin los 6 parámetros sin leer (o usar `Agent` genérico: libera 1 lugar) |
| `Envio` | entidad que recorre el flujo (bloques) | Duplica al contenedor | **fusionar con `ContenedorExportacion`**: el contenedor es lo que viaja; libera 1 lugar |
| `ContenedorExportacion` | guarda estado y reservas del contenedor, no se mueve | Duplica al envío | queda como la única entidad que recorre el flujo |
| `PlanLogistico` | registro de la decisión del evaluador | Registro, no agente; además se solapa con `RegistroDecisionAlternativa` | pasar a clase Java o unificar con `RegistroDecisionAlternativa`: libera 1 lugar |

### 2.2 Conjunto propuesto

```text
Main · Planta · Deposito · Terminal · Pedido · ContenedorExportacion · Portacontenedor (ex Camion)
= 7 de 10  →  3 lugares libres
Clases Java nuevas: LoteProducto, PlanLogistico (o unificado con RegistroDecisionAlternativa)
```

Los lugares libres sirven para lo que hoy está bloqueado por PLE (H-01), por ejemplo un agente para el buque/cut-off o para la flota de producto si se quiere animar.

## 3. Lógica

| # | Hallazgo | Impacto | Propuesta |
|---|---|---|---|
| L-01 | El último barrido válido es anterior a ADR-063 (techo artificial de 511 contenedores). `fase-28` nunca se corrió. | **Las conclusiones de dimensionamiento (cuántos camiones, depósitos, cross dock) no están vigentes.** | correr `fase-28` antes de cualquier refactor; sirve además de línea base |
| L-02 | Caminos de regresión: `habilitaFlotaProductoMultidiaria = false` (flota camión-día de ADR-044) y `permiteReservaCapacidadFutura = false` (sin agenda). El maestro no trae esas columnas y el default es `true`: **ningún escenario ejecuta la rama vieja**. | código duplicado en ~15 puntos de `Main` que nadie prueba | decidir si se retiran (D1) |
| L-03 | Dos flotas modeladas distinto: producto con clase Java `UnidadFlotaProducto` + agenda; portacontenedores con `ResourcePool` + flujo. | se entiende, pero cada una se audita y anima por separado | aceptable; documentarlo como regla y no agregar una tercera forma |
| L-04 | Auditoría y validaciones (C-01..C-12, 7 tablas CSV) corren dentro de `Main` todos los días, también en el barrido | más tiempo por corrida y más riesgo de tocar decisiones al cambiar un reporte | colgar todo de `nivelAuditoriaRed` y sacarlo a clases Java |
| L-05 | 5 de 11 estados de pedido nunca se asignan (`PENDIENTE_PLANIFICACION`, `PLANIFICADO`, `EN_EJECUCION`, `COMPLETADO`, `EN_TRANSITO`); la política `MANUAL` está declarada y sin uso | la máquina de estados documentada no es la real | dejar sólo los estados usados y actualizar `Agentes.md` |
| L-06 | Los 7 depósitos y 2 terminales siguen fijos en `Main` (H-08). Desde ADR-074 un depósito se "apaga" con capacidad 0 por tramo. | agregar un depósito nuevo exige editar el modelo | ver D3: alcanza con capacidad 0, o pasar a población |
| L-07 | La documentación de inventario quedó vieja: `Inventario_del_Modelo.md` dice 35 funciones en `Main`, 1 experimento y H-12/H-13/H-14 abiertos; hoy son 285 funciones, 2 experimentos, flujo con `SelectOutput` y consolidación/cross dock implementados. `Agentes.md` lista una población `camiones` que no existe. | quien lea los docs decide sobre un modelo que no es | regenerar ambos documentos al final |

## 4. Código sin uso

### 4.1 Funciones nunca llamadas (20)

| Agente | Funciones |
|---|---|
| `Main` (12) | `camionesDisponiblesEn`, `cantidadLotesEnPlanta`, `consolidaEnDeposito`, `costoEndToEndPedido`, `costoHistoricoPedido`, `costoIncrementalPedido`, `duracionTotalViajeProductoDias`, `resumenCapacidad`, `toneladasLotesEnDepositos`, `toneladasLotesEnPlanta`, `toneladasProductoEnTransitoDe`, `toneladasReservadasEnLotes` |
| `Deposito` (2) | `getDistanciaTerminal`, `puedeRecibir` |
| `Pedido` (3) | `asignacionesActivas`, `buscarAsignacion`, `calcularCantidadContenedores` |
| `PlanLogistico` (2) | `imprimirResumen`, `validarPlan` |
| `Planta` (1) | `getOcupacionPct` |

Algunas, como `resumenCapacidad` o `imprimirResumen`, pueden ser de depuración manual: ver D2.

### 4.2 Parámetros nunca leídos (13)

- `Camion`: `velocidadKmHora`, `costoKm`, `costoFijoViaje`, `kilometrosRecorridos`, `toneladasTransportadas`, `cantidadViajes`
- `ContenedorExportacion`: `camionPortacontenedor`, `horaRetiroVacio`, `horaLlegadaLugarCarga`
- `Deposito.nombreDeposito`, `Terminal.nombreTerminal`, `Pedido.planificacionNuevaActiva`, `PlanLogistico.parameter5`

### 4.3 Variables que se calculan y nadie lee (53)

| Agente | Variables |
|---|---|
| `Main` (10) | `pedidosReservados`, `pedidosPendientes`, `enviosGenerados`, `capacidadCrossDockOfrecida`, `crossDockDegradados`, `tonDiaSobreCriticoPlanta`, `ultimaAsignacionCreada`, `toneladasRebalanceadasEntreDepositos`, `rebalanceosSinDestino`, `toneladasReasignadasPorCapacidad` |
| `Planta` (3) | `toneladasConsolidadas`, `contenedoresConsolidados`, `costoConsolidacionAcumulado` |
| `Deposito` (7) | `toneladasRecibidasAcumuladas`, `cantidadRecepciones`, `toneladasConsolidadas`, `contenedoresConsolidados`, `costoConsolidacionAcumulado`, `contenedoresCrossDock`, `costoCrossDockAcumulado` |
| `Terminal` (4) | `toneladasRecibidas`, `toneladasConsolidadas`, `cantidadEnviosRecibidos`, `costoConsolidacionAcumulado` |
| `Pedido` (9) | `reprogramado`, `cantidadReprogramaciones`, `idPedido`, `depositoAsignado`, `costoTotalEstimado`, `cantidadEnvios`, `costoLogisticoReal`, `enviosGenerados`, `estrategiaSeleccionada` |
| `LoteProducto` (6) | `codigoLoteExterno`, `costoAcumulado`, `pedidoAsignado`, `depositoActual`, `diaIngresoDeposito`, `costoAlmacenamientoLote` |
| `Camion` (1) | `costoAcumulado` |
| `Envio` (3) | `diaInicioCarga`, `diaSalidaDeposito`, `tiempoRetornoHoras` |
| `ContenedorExportacion` (5) | `diaPlanificadoOperacion`, `horaInicioCarga`, `horaFinCarga`, `horaIngresoTerminal`, `diaProgramadoCrossDock` |
| `PlanLogistico` (5) | `idSitioEstiba`, `motivoSeleccion`, `alternativasEvaluadas`, `alternativasDescartadas`, `tiempoEstimado` |

Ojo: algunos son KPIs que alguien quiso tener y nunca se llevaron al tablero ni al CSV (por ejemplo los acumulados de consolidación y cross dock por depósito, o `toneladasRebalanceadasEntreDepositos`). Para esos la decisión es **mostrarlos o borrarlos**, no borrarlos sin mirar (D2).

### 4.4 Opciones declaradas sin uso

- `EstadoPedido`: `PENDIENTE_PLANIFICACION`, `PLANIFICADO`, `EN_EJECUCION`, `COMPLETADO`, `EN_TRANSITO`
- `PoliticaSeleccion.MANUAL`

## 5. Plan propuesto (por etapas, cada una en su PR)

| Etapa | Qué | Cómo se verifica |
|---|---|---|
| 0 | Correr la campaña del maestro (sin barrido) y guardar las 7 tablas de auditoría | queda como línea base de resultados |
| 1 | Borrar lo de §4 (o llevar al tablero lo que valga la pena) | las 7 tablas de auditoría salen **idénticas byte a byte** a la etapa 0 |
| 2 | Retirar los caminos de regresión de L-02 (si se aprueba D1) | idénticos byte a byte (ningún escenario los usa) |
| 3 | Reordenar agentes (§2.2): depósitos y terminales como población desde `Ubicacion` (D3), fusionar `Envio` en `ContenedorExportacion`, `LoteProducto` y `PlanLogistico` a clases Java, `Camion` mínimo | mismas 7 tablas; el manifiesto pasa a 7 de 10 |
| 4 | Sacar auditoría, exportación y vista de red de `Main` | mismas tablas; `Main` baja de ~10.000 a ~6.500 líneas (estimado) |
| 5 | Regenerar `Inventario_del_Modelo.md` y `Agentes.md` | los docs coinciden con el `.alp` |

La regla de todas las etapas: **ningún resultado cambia**. Si un número se mueve, es un error de la limpieza, no una mejora.

## 6. Decisiones pendientes

| # | Decisión | Recomendación |
|---|---|---|
| D1 | ¿Se retiran los caminos de regresión (flota camión-día y sin agenda de capacidad)? | **Decidido: sí, se retiran los dos** (etapa 2) |
| D2 | ¿Las variables que nadie lee se borran o se muestran? | **Decidido:** se borran todas salvo los acumulados de consolidación y cross dock de planta, depósito y terminal y `toneladasRebalanceadasEntreDepositos`/`rebalanceosSinDestino`, que pasan al tablero y al CSV de auditoría (etapa 1) |
| D3 | Depósitos: ¿alcanza con apagarlos por capacidad 0 o se pasan a población cargada desde datos? | **Decidido: población.** Depósitos y terminales se crean desde la hoja `Ubicacion` del Excel; se borran los 9 objetos fijos y la lista armada a mano en `onStartup()` (etapa 3) |
| D4 | ¿Se fusiona `Envio` en `ContenedorExportacion`? | **Decidido: sí**, como último paso de la etapa 3 |
| D5 | ¿Se corre el barrido `fase-28` antes de empezar? | **Decidido: no.** La línea base es la campaña del maestro; L-01 queda pendiente aparte |

## 7. Resultado de las etapas 0 y 1

**Línea base (etapa 0).** Campaña del maestro (`datos/Maestro_Simulacion.xlsx`, E-00, réplica 0, auditoría completa) en PLE 8.9.9: 50 472 alternativas, 1 399 asignaciones, 10 754 arcos, 115 282 cargos, 3 593 snapshots; 29 439 tn exportadas, servicio 72 %, 8 453 166 USD.

**Limpieza (etapa 1, ADR-075).** Se borró lo de §4 salvo los acumulados de D2. Al borrar aparecieron seis campos más que quedaron sin lectura (`Pedido.costoFleteEstimado`, `costoConsolidadoEstimado`, `loteSolicitado`; `lugarConsolidacion` de contenedor y plan; `PlanLogistico.origenProducto`) y también se borraron. Los acumulados conservados van al panel **Consolidación por sitio (acumulado)** y a `resultados/acumulados_sitio.csv`.

**Verificación.** Compila en PLE, la campaña termina sin excepción y las seis tablas de auditoría más `asignaciones_capacidad.csv` salen idénticas byte a byte a la línea base. El manifiesto y el esquema sólo suman la tabla nueva.

**Observaciones que salieron de los acumulados** (no se corrigieron; son para revisar aparte):

- La consolidación de RUTA9 acumula 274 625 USD en el depósito, pero `costos_eventos` le carga 269 037 USD (5 588 USD menos); el resto de los sitios coincide. El acumulado suma `costoConsolidacionReal` del envío y la tabla suma los cargos devengados.
- Planta y terminales consolidan con costo 0 en el maestro (748 tn y 15 602 tn).
- No hubo rebalanceo entre depósitos (0 tn) y se registraron 980 intentos sin destino.

`Inventario_del_Modelo.md` y `Agentes.md` todavía nombran algunos campos borrados; se regeneran en la etapa 5.

## 8. Resultado de la etapa 2

**Caminos viejos retirados (ADR-076).** Se borraron los dos interruptores, sus ramas y `flotaProductoAlcanza()`, que quedó sin llamadas. Las dos columnas del Excel siguen siendo opcionales: vacías o `true` se ignoran y `false` aborta la carga con un mensaje claro. El rebalanceo entre depósitos sigue con camión-día, como antes.

**Verificación.** Compila en PLE, la campaña del maestro termina sin excepción y las seis tablas de auditoría, `asignaciones_capacidad.csv`, `acumulados_sitio.csv` y el esquema salen idénticos byte a byte a la etapa 1, que ya era igual a la línea base. Tablero: 29 439 tn, 72 %, 8 453 166 USD.

Quedan declarados sin uso los códigos de motivo `SIN_FLOTA_PLANTA_DEPOSITO` y `SIN_FLOTA_GRANEL_TERMINAL` de `AlternativaCircuito`; se conservan porque el catálogo de motivos está documentado en `Auditoria_de_Red.md`.

## 9. Resultado de la etapa 3

**Agentes (ADR-077).** Quedan 7 tipos de agente: `Main`, `Planta`, `Deposito`, `Terminal`, `Pedido`, `ContenedorExportacion` y `Portacontenedor`. `LoteProducto` y `PlanLogistico` son clases Java; depósitos y terminales salen de la hoja `Ubicacion`; `Envio` se fusionó en `ContenedorExportacion`, que ahora recorre el flujo.

**Dato del maestro.** La hoja `Ubicacion` listaba `CONTROL_UNION` antes que `GRUPO_PAZ`, al revés que los objetos fijos. Con ese orden las decisiones eran las mismas pero cambiaba la numeración de alternativas (A18 ↔ A21) y el orden de filas. Se intercambiaron las dos filas en el maestro.

**Verificación.** Compila en PLE, la campaña del maestro termina sin excepción y las seis tablas de auditoría, `asignaciones_capacidad.csv`, `acumulados_sitio.csv` y el esquema salen idénticos byte a byte a la línea base. Tablero: 29 439 tn, 72 %, 8 453 166 USD; 1 926 contenedores, 1 915 exportados.

## 10. Resultado de la etapa 4

**`Main` más chico (ADR-078).** La vista de red pasó a la clase `VistaRed` y el registro y la exportación de la auditoría a `RegistroAuditoria`. Las funciones conservan nombre y cuerpo; sólo cambia que leen el modelo por la referencia a `Main`. `Main` bajó de 9 739 a 7 728 líneas, menos que lo estimado (~6 500): el resto es lógica de la campaña.

**Verificación.** Compila en PLE, la vista de red se dibuja y la campaña del maestro termina sin excepción. Las seis tablas de auditoría, `asignaciones_capacidad.csv`, `acumulados_sitio.csv` y el esquema salen idénticos byte a byte a la línea base.

## 11. Resultado de la etapa 5

**Documentos regenerados.** `docs/02_Modelo/Agentes.md` y `docs/03_Logica/Inventario_del_Modelo.md` describen el modelo actual: 7 tipos de agente, las clases Java que los acompañan, las poblaciones desde `Ubicacion`, el contenedor que recorre el flujo y las clases `VistaRed` y `RegistroAuditoria`. No se tocó el `.alp`.

**Hallazgo nuevo (H-15).** Quedan declaradas sin uso tres Option Lists completas (`EstadoCamion`, `TipoMovimiento`, `TipoCamion`) y varios valores de otras, entre ellos `EstadoLote.ENTREGADOENTREGADO`, con el nombre duplicado. Retirarlas es un cambio del modelo y queda para una etapa aparte.
