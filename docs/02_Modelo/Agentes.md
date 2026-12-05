# Catálogo de agentes

[← Volver al índice](../README.md)

Describe lo que el `.alp` contiene hoy (espejo en `model_src/`). El modelo usa **8 de los 10 tipos de agente** que permite PLE (ADR-077, ADR-079); todo lo que no tiene conducta propia en el flujo es una clase Java (ADR-030).

| # | Agente | Instancias | Rol |
|---:|---|---|---|
| 1 | `Main` | 1 | raíz: datos, paso diario, decisión, costos y flujo |
| 2 | `Planta` | 1 (`planta`) | producción y stock de origen |
| 3 | `Deposito` | población `redDepositos`, una por fila `DEPOSITO` de `Ubicacion` | almacenaje, consolidación y cross dock |
| 4 | `Terminal` | población `redTerminales`, una por fila `TERMINAL` de `Ubicacion` | descarga y consolidación en puerto |
| 5 | `Pedido` | población `pedidos` | demanda de exportación |
| 6 | `ContenedorExportacion` | población `contenedoresExportacion` | unidad física que recorre el flujo |
| 7 | `Portacontenedor` | unidades del `ResourcePool flotaPortacontenedores` | camión del ciclo de contenedor |
| 8 | `FiguraMapa` | población `figurasMapa`, pool de `VistaRed` | figura de un movimiento en curso sobre el mapa; sin conducta, no decide nada (ADR-079) |

## 1. Main

### Rol

Agente raíz. Carga los datos, corre el paso diario en orden fijo (ADR-034), decide el circuito de cada pedido (ADR-054), registra costos y contiene el flujo de Process Modeling.

### Parámetros

| Parámetro | Uso |
|---|---|
| `origenDatos`, `rutaExcel` | de dónde salen los datos (`SINTETICO` o `EXCEL`) |
| `idEscenario`, `replica`, `semillaBase` | identidad de la corrida y semilla (ADR-042) |
| `fechaInicioCampania` | fecha del día 1 (ADR-071) |
| `diasEstimadosAlmacenamiento` | estimación de almacenaje del evaluador |
| `nivelAuditoriaRed` | `DESACTIVADA`, `RESUMIDA` o `COMPLETA` (ADR-064) |
| `animacionRed`, `pasoAnimacionDias`, `maximoFigurasRedVisual` | vista de red en vivo (ADR-072, ADR-073) |
| `debugPlanificacion` | trazas del planificador |

### Colecciones

| Colección | Tipo | Contenido |
|---|---|---|
| `depositos`, `terminales` | `ArrayList` | los agentes de `redDepositos` y `redTerminales`, en el orden de las filas de `Ubicacion` (ese orden es el desempate) |
| `lotes` | `ArrayList<LoteProducto>` | lotes comerciales |
| `planes` | `ArrayList<PlanLogistico>` | una constancia por decisión |
| `envios` | `ArrayList<ContenedorExportacion>` | contenedores que ya entraron al flujo |
| `reservasCapacidad` | `ArrayList<ReservaCapacidad>` | posiciones comprometidas por sitio y día (ADR-060) |
| `unidadesFlotaProducto`, `viajesProducto` | `ArrayList` | camiones de producto y sus viajes (ADR-061) |

### Componentes que no son agentes

| Campo | Clase | Qué hace |
|---|---|---|
| `datos` | `DatosEntrada` | tablas de entrada (ADR-036) |
| `inventario` | `Inventario` | capas físicas; única fuente del stock (ADR-023) |
| `registro` | `RegistroCostos` | cargos de la campaña (ADR-052) |
| `auditoria` | `AuditoriaRed` | escritura de los CSV de auditoría en streaming (ADR-064) |
| `registroAuditoria` | `RegistroAuditoria` | arma las filas de auditoría, manifiesto, esquema y acumulados (ADR-078) |
| `redVisual` | `VistaRed` | vista de red en vivo sobre el mapa GIS `mapaRed`; no decide nada (ADR-078, ADR-079) |

### Flujo de Process Modeling

```text
entradaEnvios → seleccionarCircuito
  ├─ colaCamiones → tomarCamion → viajarVacioAlOrigen → cargarCamion → viajarPuerto → descargarPuerto → liberarCamion
  └─ cargarGranel → viajarTerminalGranel → descargarTerminal → consolidarCarga
→ salidaEnvios
```

El agente que recorre el flujo es `ContenedorExportacion` (ADR-077). `tomarCamion` toma un `Portacontenedor` de `flotaPortacontenedores`.

### Eventos

| Evento | Cadencia | Qué hace |
|---|---|---|
| `pasoDiario` | 1 día | las fases del día en orden fijo (ADR-034) |
| `pasoAnimacion` | `pasoAnimacionDias` | mueve las figuras de la vista de red; no decide nada (ADR-073) |

## 2. Planta

Origen productivo. No tiene parámetros: capacidades y producción salen de `DatosEntrada`.

| Elemento | Detalle |
|---|---|
| Funciones | `producir()`, `ingresarProduccion(producto, material, tn)`, `getStock`, `getCapacidad`, `getEspacioDisponible` |
| Variables | `produccionAcumulada{Jugo,Cascara,Aceite}`, `toneladasConsolidadas`, `contenedoresConsolidados`, `costoConsolidacionAcumulado` |

La capacidad es un umbral, no un tope: la producción entra completa aunque supere la capacidad (ADR-048). El stock se deriva de las capas del `Inventario` (ADR-023).

## 3. Deposito

Almacenaje externo, consolidación y cross dock. Cada agente se crea desde una fila `DEPOSITO` de `Ubicacion` (ADR-077).

| Elemento | Detalle |
|---|---|
| Parámetros | `idUbicacion`, `idDeposito`, `habilitado`, `costo{Jugo,Cascara,Aceite}TnDia`, `velocidadCargaTnHora`, `velocidadConsolidacionTnHora` |
| Funciones | `getStock`, `getCapacidad`, `getEspacioDisponible`, `getReservado`, `getDisponible`, `puedeReservar`, `getTarifaAlmacenamiento`, `getImporteFletePuerto`, `getImporteConsolidacion`, `getImporteCrossDock` |
| Variables | `costoAlmacenamientoAcumulado`, `toneladasConsolidadas`, `contenedoresConsolidados`, `costoConsolidacionAcumulado`, `toneladasCrossDock`, `contenedoresCrossDock`, `costoCrossDockAcumulado` |

Un depósito admite un producto si su capacidad para ese producto es mayor que cero (ADR-009).

## 4. Terminal

Nodo portuario. Cada agente se crea desde una fila `TERMINAL` de `Ubicacion`.

| Elemento | Detalle |
|---|---|
| Parámetros | `idUbicacion`, `idTerminal`, `capacidadDiariaTn`, `habilitada`, `velocidadDescargaTnHora`, `velocidadConsolidacionTnHora` |
| Funciones | `getImporteConsolidacion` |
| Variables | `toneladasConsolidadas`, `costoConsolidacionAcumulado` |

## 5. Pedido

Demanda de exportación. Se crea el día de llegada desde la tabla `PedidoPlan`.

| Grupo | Campos |
|---|---|
| Identidad | `codigoPedido`, `producto`, `material`, `naviera`, `incoterm`, `tipoContenedor`, `capacidadContenedorTon` |
| Fechas | `diaLlegada`, `diaLimite`, `diaConocimiento`, `diaAperturaRetiroVacio`, `diaETD`, `fechaLimiteTerminal`, `diaReserva`, `diaEntrega` |
| Destino | `puertoSalida`, `terminalDestino`, `buque`, `viajeBuque` |
| Avance | `toneladasSolicitadas`, `toneladasReservadas`, `toneladasDespachadas`, `toneladasEntregadas`, `enviosEntregados`, `cantidadContenedores`, `estado`, `diasAtraso` |
| Relaciones | `asignaciones` (`AsignacionPedido`, ADR-055), `contenedores` |
| Costos | `costoEstimado`, `costoReal`, `costoFleteReal`, `costoConsolidacionReal` |

Funciones de saldo: `toneladasAsignadasAcumuladas`, `toneladasReservadasActivas`, `toneladasContenerizadas`, `toneladasEnProceso`, `toneladasPendientesAsignar`, `toneladasPendientesEntregar`, `estaCompleto`, `cantidadOrigenes`.

Estados (`EstadoPedido`): `PENDIENTE`, `RESERVADO`, `EN_PREPARACION`, `ENTREGADO`, `ATRASADO`, `CANCELADO`.

## 6. ContenedorExportacion

Unidad física: se crea al asignar un pedido y recorre el flujo de `Main` (ADR-077, que fusionó el antiguo `Envio`).

| Grupo | Campos |
|---|---|
| Identidad | `idContenedor`, `idEnvio`, `codigoEnvio`, `pedido`, `lote`, `producto`, `material`, `tipoContenedor`, `capacidadTon`, `cantidadAsignadaTon`, `toneladas` |
| Circuito | `circuito`, `esCrossDock`, `depositoOrigen`, `idSitioOrigen`, `terminalDestino`, `idAsignacionPedido`, `claveReserva`, `claveReservaCapacidad` |
| Estado | `estado` (`EstadoContenedor`), `estadoEnvio` (`EstadoEnvio`), `bloqueActual`, `diaEntradaBloque`, `horasEsperadasBloque`, `diasEsperaPosicion` |
| Tiempos | `diaCreacion`, `diaLlegadaTerminal`, `diaListoEnTerminal`, `diaEntrega`, `tiempo{Carga,ViajeVacio,ViajeIda,Descarga,Consolidacion}Horas` |
| Costos | `costoEstimado`, `costoReal`, `costoFleteReal`, `costoConsolidacionReal`, `costoCargosReal`, `costoTotalReal` |
| Dibujo (ADR-083) | `colorVisual`, `bordeVisual`, `tamanoVisual`, `dxVisual`, `dyVisual`: sólo los escribe `VistaRed`; ninguna decisión los lee |

```mermaid
stateDiagram-v2
    [*] --> CREADO
    CREADO --> ESPERANDO_PROGRAMACION
    ESPERANDO_PROGRAMACION --> ESPERANDO_CARGA
    ESPERANDO_CARGA --> INGRESADO_TERMINAL
    INGRESADO_TERMINAL --> CONSOLIDANDO: consolidación en terminal
    INGRESADO_TERMINAL --> EXPORTADO
    CONSOLIDANDO --> EXPORTADO
```

Los estados los asignan `despacharContenedoresPendientes` (`ESPERANDO_CARGA`), `registrarIngresoTerminal`, `registrarConsolidacionEnTerminal` y `finalizarEnvio` (`EXPORTADO`).

`EstadoContenedor` declara además `ESPERANDO_RETIRO_VACIO`, `EN_TRANSITO_VACIO` y `EN_TRANSITO_CARGADO`, que el código no asigna (ver [Inventario](../03_Logica/Inventario_del_Modelo.md), H-15).

## 7. Portacontenedor

Unidad del `ResourcePool flotaPortacontenedores`. No tiene parámetros ni funciones: el flujo lo toma en `tomarCamion` y lo libera en `liberarCamion`, de modo que el mismo camión hace todo el ciclo del contenedor (ADR-002, ADR-062).

## 8. Clases Java del dominio

No son agentes; no consumen el cupo de PLE.

| Clase | Qué representa |
|---|---|
| `LoteProducto` | identidad comercial del lote; su saldo físico vive en las capas (ADR-023, ADR-047) |
| `Capa` | un lote en una ubicación con su día de ingreso (ADR-021) |
| `PlanLogistico` | constancia de una decisión del evaluador (ADR-054) |
| `AlternativaCircuito` | una alternativa evaluada: origen, sitio de armado, factibilidad, tiempos y costos |
| `AsignacionPedido` | parte de un pedido servida desde un origen por un circuito (ADR-055) |
| `ReservaCapacidad` | posición comprometida en un sitio y día (ADR-060) |
| `UnidadFlotaProducto`, `ViajeProducto` | camión de producto y cada viaje suyo (ADR-061) |
| `ResultadoDisponibilidadFlota` | lo que la agenda de camiones puede prometer, sin mutarla |
| `RegistroDecisionAlternativa`, `RegistroEjecucionArco`, `SnapshotInventario` | filas de la auditoría de red (ADR-064) |

## 9. Matriz de responsabilidades

| Proceso | Main | Planta | Depósito | Terminal | Pedido | Contenedor | Portacontenedor |
|---|---|---|---|---|---|---|---|
| Producción | ejecuta la fase | ingresa producción |  |  |  |  |  |
| Transferencia y rebalanceo | decide y agenda viajes | entrega | recibe y, al rebalancear, entrega |  |  |  |  |
| Decisión del circuito | evalúa alternativas | informa stock | informa stock, capacidad y tarifas | informa tarifas | aporta demanda y fechas |  |  |
| Reserva | registra en `Inventario` y `ReservaCapacidad` |  | `puedeReservar` |  | acumula asignaciones | guarda claves |  |
| Consolidación y cross dock | recurso por día | acumula | acumula | acumula |  | recorre el flujo |  |
| Transporte a terminal | flujo y pool |  |  |  |  | recorre el flujo | ciclo completo |
| Costos | `RegistroCostos` | tarifas desde datos | tarifas | tarifas | acumula | acumula |  |
