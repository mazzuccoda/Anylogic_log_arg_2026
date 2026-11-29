# Inventario del modelo real

[← Volver al índice](../README.md)

Este documento describe **lo que el archivo `RedLogistica_Exportacion.alp` contiene hoy**, no lo que el diseño pretende. Cuando la documentación y el modelo discrepan, manda el modelo y el desvío se anota aquí como hallazgo.

Generado a partir de `model_src/`, el espejo legible que produce `tools/exportar_modelo.py`. Cada hallazgo cita archivo y línea de ese espejo.

Los hallazgos marcados **resuelto** ya se corrigieron en el `.alp`; el resto describe el estado actual.

## 1. Composición del modelo

| Elemento | Cantidad | Detalle |
|---|---:|---|
| Tipos de agente | 7 | `Main`, `Planta`, `Deposito`, `Terminal`, `Pedido`, `ContenedorExportacion`, `Portacontenedor` (ADR-077) |
| Clases Java | 20 | dominio, datos, inventario, costos, auditoría y vista de red; ver [Agentes](../02_Modelo/Agentes.md) §1 y §8 |
| Option Lists | 15 | ver `model_src/OptionLists.java` |
| Experimentos | 2 | `Simulation` y `Escenarios` (Parameter Variation, ADR-032) |
| Librerías requeridas | 1 | Process Modeling Library |
| Unidad de tiempo del modelo | — | `Day` |
| Funciones de agente | 252 | 228 en `Main`, sin contar arranque ni acciones de eventos |
| Eventos | 2 | `Main.pasoDiario` cada 1 día y `Main.pasoAnimacion` cada `pasoAnimacionDias` |
| Objetos embebidos en `Main` | 20 | `planta`, 4 poblaciones (`redDepositos`, `redTerminales`, `pedidos`, `contenedoresExportacion`), 1 `ResourcePool` y 14 bloques de flowchart |
| Líneas de `Main` en el espejo | 7 729 | eran 9 739 antes de ADR-078 |

## 2. Límites verificados de la edición PLE

Valores oficiales de la [comparación de ediciones](https://www.anylogic.help/anylogic/ui/editions.html), contrastados contra el modelo:

| Límite PLE | Valor | Uso actual | Margen |
|---|---:|---:|---|
| Tipos de agente por modelo | 10 | 7 | 3 libres (ADR-077) |
| Agentes creados dinámicamente por corrida | 50 000 | ~600 en la corrida de prueba | amplio, pero crece con lotes y contenedores |
| Poblaciones y bloques de flowchart por agente | 200 | 20 en `Main` | amplio |
| Variables de dinámica de sistemas por agente | 200 | 0 | no aplica |
| Tiempo de modelo | 5 h, **excepto** Process Modeling Library | el modelo sólo usa PML | **no aplica**: la campaña de 183 días es válida |

Experimentos disponibles en PLE: Simulation, **Parameter Variation**, **Monte Carlo**, Compare Runs, Sensitivity Analysis, Calibration, Optimization con motor genético. No disponibles: Custom Experiment y aplicación autónoma. OptQuest limitado a 500 iteraciones y 7 variables de decisión.

Consecuencia práctica: **el barrido de escenarios con réplicas es viable en PLE.** Desde ADR-079 (`FiguraMapa`) quedan 2 tipos de agente libres.

## 3. Contenido por agente

| Agente | Parámetros | Variables | Funciones | Eventos | Rol real en el código |
|---|---:|---:|---:|---:|---|
| `Main` | 12 | 137 | 228 | 2 | datos, paso diario, evaluador de circuitos, reservas, flota, costos y flujo |
| `Planta` | 0 | 6 | 5 | 0 | ingresa la producción del plan y consulta su stock en el `Inventario` |
| `Deposito` | 8 | 7 | 10 | 0 | stock, reserva, tarifas y acumulados de consolidación y cross dock |
| `Terminal` | 6 | 2 | 1 | 0 | costo y acumulado de consolidación en puerto |
| `Pedido` | 29 | 11 | 8 | 0 | demanda, fechas de la ventana marítima, asignaciones y saldos |
| `ContenedorExportacion` | 33 | 11 | 0 | 0 | unidad física que recorre el flujo (ADR-077) |
| `Portacontenedor` | 0 | 0 | 0 | 0 | unidad del `ResourcePool flotaPortacontenedores` |

Variables de `Main` sin contar las colecciones `depositos` y `terminales`. Vista de red y auditoría ya no están en `Main`: son `VistaRed` y `RegistroAuditoria` (ADR-078).

Eventos y su cadencia:

| Agente | Evento | Cadencia |
|---|---|---|
| `Main` | `pasoDiario` | 1 día |
| `Main` | `pasoAnimacion` | `pasoAnimacionDias`; sólo mueve figuras (ADR-073) |

`pasoDiario` invoca las siete fases en orden fijo (ADR-034); cada fase es una función de `Main`. Los seis eventos diarios anteriores y `Planta.produccionDiaria` ya no existen: su cuerpo pasó a la función de la fase correspondiente.

## 4. Hallazgos

### H-01 — El límite de tipos de agente de PLE está agotado — **resuelto**

10 de 10. Confirma por qué no pudo crearse `ExistenciaLote` (ADR-007) y convierte la restricción en una regla de diseño permanente: **ninguna estructura nueva puede ser un tipo de agente** mientras no se libere un slot.

Slots liberables: `Envio` y `Camion` pertenecen al camino legado (§H-12). Retirarlos deja 2 disponibles.

**Resuelto (ADR-077).** `LoteProducto` y `PlanLogistico` pasaron a clases Java, `Camion` quedó como `Portacontenedor` y `Envio` se fusionó en `ContenedorExportacion`: 7 de 10, quedan 3 libres.

### H-02 — Todo el estado está declarado como parámetro — **resuelto**

Corregido: 39 parámetros de `Main`, `Planta`, `Deposito` y `Terminal` pasaron a variables. Quedan como parámetros sólo las entradas (capacidades, tarifas, distancias, niveles de activación, costos unitarios de flete). Los agentes de entidad (`Pedido`, `LoteProducto`, `Envio`, `ContenedorExportacion`, `PlanLogistico`, `Camion`) siguen con sus campos como parámetros: se crean en tiempo de corrida, no aparecen en la interfaz del experimento, y su migración se hace junto con el rediseño de inventario.

Diagnóstico original:

`model_src/Planta.java:7-27`, `model_src/Main.java:7-28`. `stockJugo`, `excedenteJugo`, `costoFletePlantaDeposito`, `siguienteIdLote` y `pedidosRecibidos` son `Parameter`. No hay una sola variable `Class="Variable"` fuera de `Main.depositos`.

Los parámetros son la **interfaz de entrada** del agente: son lo que un experimento de Parameter Variation enumera y asigna. Con el estado mezclado ahí, la lista de parámetros del barrido se vuelve ilegible y nada distingue "capacidad del depósito" (entrada a dimensionar) de "stock actual" (resultado). Es el obstáculo más concreto entre el modelo de hoy y el uso definido en ADR-018.

Regla: **entrada → parámetro; estado → variable; resultado → variable o dataset.**

### H-03 — Las listas por ubicación documentadas no existen — **resuelto**

Resuelto por las capas (ADR-021): la clase Java `Capa` es `(idLote, producto, idUbicacion, diaIngreso, toneladas, reservas)` y `Inventario` mantiene la colección. Un lote puede tener capas en varias ubicaciones a la vez; `LoteProducto.ubicacionActual` queda como referencia comercial, no como saldo.

Diagnóstico original:

`ubicacionesFisicas` y `toneladasPorUbicacion` aparecen en la especificación y en ADR-007, pero tienen **cero ocurrencias** en el `.alp`. La fase 3 figuraba con ítems tildados y 30% de avance; su avance real es 0%.

Un lote sigue teniendo una única `ubicacionActual` y un único `diaIngresoDeposito` (`model_src/LoteProducto.java`). El modelo no soporta un lote distribuido en varias ubicaciones.

### H-04 — El almacenaje diario se contabiliza dos veces con criterios distintos — **resuelto**

Corregido: `devengarAlmacenamientoDiario()` es la única fuente del costo de almacenaje. Recorre las capas alojadas en un depósito, imputa el costo a la capa y al lote y **en el mismo recorrido** lo agrega al depósito, de modo que el total del depósito es por construcción la suma de sus lotes. Desaparece el filtro por `EN_DEPOSITO`, así que los lotes reservados —que siguen ocupando el depósito— también devengan.

Diagnóstico original:

`model_src/Main.java:1030-1057`. El mismo evento acumulaba:

```java
// (a) agregado por depósito
deposito.costoAlmacenamientoAcumulado += stockJugo * costoJugoTnDia + ...;

// (b) por lote, sólo si estado == EN_DEPOSITO
lote.costoAlmacenamientoLote += lote.toneladasDisponibles * tarifa;
lote.costoAcumulado          += ...;
```

Dos fuentes de verdad del mismo costo. Y no son equivalentes: (b) excluye los lotes en estado `RESERVADO`, que (a) sí cuenta porque siguen en el stock del depósito. Apenas existe una reserva, los totales divergen, y cualquier KPI que sume ambos duplica el almacenaje.

### H-05 — Reservar parte un lote en dos agentes y reescribe lo producido — **resuelto**

Resuelto: `crearLoteReservadoDesdeDivision` se eliminó. Reservar es anotar `(codigoPedido, toneladas, diaReserva)` en las capas más antiguas del depósito (ADR-022, ADR-025); el lote no se parte y `toneladasIniciales` deja de reescribirse, así que vuelve a significar lo producido.

Diagnóstico original:

`model_src/Main.java:433-499`. `crearLoteReservadoDesdeDivision` crea un `LoteProducto` nuevo con las toneladas reservadas y **resta esas toneladas a `toneladasIniciales` del original**.

Dos consecuencias:

1. `toneladasIniciales` deja de significar "lo que se produjo de este lote", con lo que el invariante de reconciliación del modelo de datos (`producido = disponible + reservado + despachado + merma`) no se puede evaluar.
2. La identidad comercial se fragmenta: un pedido con tres reservas parciales genera tres lotes con `idLote` distintos, unidos sólo por el puntero `loteOrigen`.

Es exactamente el problema que resuelven las capas (ADR-021): la capa cambia de saldo, el lote no se parte.

### H-06 — Dos eventos tienen cadencia fraccionaria — **resuelto**

Corregido: no quedan cadencias fraccionarias; el único evento del modelo es diario.

Diagnóstico original:

`revisarPedidosAtrasados` cada 1,9 días y `generarPedidosPrueba` cada 1,2 días. Con un reloj diario (ADR-019) esto produce deriva de fase: los eventos van cayendo en momentos distintos dentro del día y la regla de cross docking "mismo día" se vuelve ambigua. Ambos deben pasar a 1 día.

### H-07 — El orden de los eventos diarios no está definido — **resuelto**

Corregido: `pasoDiario` fija el orden en el modelo y ya no depende del desempate del motor.

Diagnóstico original:

Cinco eventos ocurren cada 1 día. AnyLogic desempata por orden interno de programación, no por una regla del modelo. Que la producción ocurra antes o después del devengo de almacenaje cambia el costo del día. La secuencia diaria debe ser explícita (ADR-034).

### H-08 — Ubicaciones cableadas como agentes embebidos — **resuelto**

Cinco depósitos (`depFrinoa`, `depNorry`, `depBoreas`, `depRuta9`, `depDodero`) y dos terminales (`terminalZarate`, `terminalT4`) son objetos embebidos individuales, y la lista se arma a mano en el código de arranque de `Main`:

```java
depositos.add(depFrinoa);
depositos.add(depNorry);
// ...
```

Agregar o quitar un depósito exige editar el modelo. Con esto no se puede barrer "cuántos depósitos hacen falta", que es la pregunta P1 del proyecto. Deben ser una población cargada desde datos.

**Resuelto (ADR-077).** Depósitos y terminales son las poblaciones `redDepositos` y `redTerminales`, creadas desde las filas de `Ubicacion` en su orden; agregar uno es agregar una fila. El orden de las filas es el desempate entre depósitos equivalentes. Un `id_ubicacion` repetido aborta la carga.

### H-09 — La demanda es un caso de prueba cableado

`model_src/Main.java:1093-1142`. Tres pedidos fijos (P001 500 tn día 60, P002 300 tn día 60, P003 80 tn día 180) con banderas booleanas de "ya creado". Sirve para probar, no para dimensionar.

**Resuelto.** `registrarPedidosDelDia()` recorre `datos.pedidosDelDia(dia)`: la demanda es la tabla `PedidoPlan`, que hoy genera `GeneradorSintetico` con semilla y variabilidad, y mañana llenará el Excel.

### H-10 — Tarifas, distancias y capacidades viven en el código

- Costos de flete planta-depósito como parámetros de `Main`: `costoFijoViajePD = 150`, `costoKmPD = 1.2`, `costoTnPD = 2.0`.
- Tarifas de almacenaje y fletes a puerto como parámetros de cada `Deposito`.
- Capacidades de contenedor en un `switch`: `REEFER_40 → 25.0`, `DRY_HC_40 → 25.0`, `IMO_DRY_20 → 20.0` (`model_src/Main.java:987`).
- `velocidadCargaTnHora = 50` como parámetro de depósito.

Contradice el contrato de datos (ADR-029) y hace que cada cambio de tarifa sea un cambio de modelo.

**Resuelto para el alcance del paso 2.** Distancias, capacidades, tarifas de almacenaje, fletes a terminal, consolidación, tipo y capacidad de contenedor y velocidades se leen de `DatosEntrada`. Siguen como parámetros de `Main` los tres coeficientes del flete planta → depósito (`costoFijoViajePD`, `costoKmPD`, `costoTnPD`), que son una fórmula y no una tarifa por par origen-destino.

### H-11 — Una tarifa sin valor equivale hoy a cero

`double costoAceiteTnDia;` es el único parámetro de `Deposito` sin valor inicial explícito. Java lo inicializa en 0, así que almacenar aceite en un depósito mal cargado **no cuesta nada** y el modelo no avisa. Viola la regla de costos "una tarifa faltante no equivale a cero".

**Resuelto.** Las consultas de `DatosEntrada` lanzan una excepción con la clave faltante y `validar()` recorre todas las combinaciones alcanzables antes del día 1 (ADR-037).

### H-12 — Conviven dos caminos de despacho — **resuelto**

`Envio` más el flowchart de `Main` (`seleccionarCircuito → {colaCamiones → tomarCamion → viajarVacioAlOrigen → cargarCamion → viajarPuerto → descargarPuerto → liberarCamion | cargarGranel → viajarTerminalGranel → descargarTerminal → consolidarCarga}` (ADR-050)) con el `ResourcePool flotaCamiones`, frente a `ContenedorExportacion`, que existe pero no tiene lógica de ejecución (0 funciones, 0 eventos).

El camino nuevo todavía no reemplaza nada. La migración segura exige mantener ambos hasta la comparación, pero conviene fijar el momento del retiro: retirar `Envio` y `Camion` es lo que libera los dos slots de agente que el proyecto va a necesitar.

**Resuelto (ADR-077).** Hay un solo camino: `ContenedorExportacion` recorre el flujo y el pool es `flotaPortacontenedores`. Los caminos sin agenda de capacidad y con flota camión-día también se retiraron (ADR-076).

### H-13 — No hay experimento de barrido — **resuelto**

Sólo existe el experimento `Simulation`. No hay Parameter Variation ni control de semilla, y sin eso no hay réplicas ni resultados reproducibles.

**Resuelto (ADR-032, ADR-042).** Existe el experimento `Escenarios` (Parameter Variation) con semilla calculada por escenario y réplica.

### H-14 — La consolidación y el cross docking no están implementados — **resuelto**

Ni `ContenedorExportacion` ni `Terminal` tenían lógica; `Terminal` sólo calculaba un costo.

**Resuelto (ADR-039, ADR-041, ADR-050).** La consolidación y el cross dock usan posiciones contadas por día y se registran por sitio en `acumulados_sitio.csv` (ADR-075). El contenedor recorre el flujo con su propio camión.

### H-15 — Option Lists y valores declarados sin uso

En `model_src/OptionLists.java`:

- `EstadoCamion`, `TipoMovimiento` y `TipoCamion` no se usan en ningún lado.
- `EstadoLote.ENTREGADOENTREGADO` tiene el nombre duplicado por error y no se usa; `EN_TRANSITO_DEPOSITO` tampoco.
- `EstadoContenedor`: `ESPERANDO_RETIRO_VACIO`, `EN_TRANSITO_VACIO` y `EN_TRANSITO_CARGADO` no se asignan.
- `EstadoEnvio`: `EN_TRANSITO`, `CONSOLIDANDO` y `RETORNANDO` no se asignan.
- `EstadoPlanLogistico`: sólo se usan `BORRADOR` y `SELECCIONADO`.
- `Naviera`: sólo se usa `SIN_DEFINIR`; ningún dato asigna una naviera.
- `EstrategiaLogistica.CROSS_DOCK_TERMINAL` y `EstadoViajeProducto.LISTO_PARA_SALIR` no se asignan.

No cambian resultados. Retirarlos es un cambio del modelo, fuera de la etapa de documentación.

## 5. Prioridad de corrección

| Prioridad | Hallazgos | Motivo |
|---|---|---|
| Bloquea el uso definido | ~~H-02~~, ~~H-08~~, ~~H-09~~, ~~H-10~~, ~~H-13~~ | sin esto no se puede barrer ni un solo escenario |
| Corrompe resultados | ~~H-04~~, ~~H-05~~, ~~H-11~~ | producen números que parecen válidos y no lo son |
| Corrompe la semántica temporal | ~~H-06~~, ~~H-07~~ | el reloj diario no es consistente |
| Deuda estructural | ~~H-01~~, ~~H-03~~, ~~H-12~~, ~~H-14~~, H-15 | condicionan el diseño de todo lo que sigue |

Tachados: resueltos en el `.alp`.

## 6. Cómo regenerar este espejo

```bash
python3 tools/exportar_modelo.py
```

Escribe `model_src/` a partir del `.alp`. Debe ejecutarse después de cada cambio del modelo y versionarse en el mismo commit, para que un pull request muestre el cambio de código y no un diff de XML ilegible.
