# Sistema de Inventarios y Facturación (SIF) – ACME Corporation

**Autor:** Diego Amaya  
**Asignaturas:** IS873 Laboratorio de Software · IS953 Administración de Proyectos de Software  
**Universidad Tecnológica de Pereira** · Semestre 2026-2

Aplicación web para controlar el inventario y la facturación de ACME Corporation. Cada factura descuenta las existencias automáticamente, sin dejar que dos vendedores vendan la última unidad al mismo tiempo.

---

## Documentación

### Nota 1 – Planeación y prueba de concepto

| Documento | Enlace |
|---|---|
| Planteamiento del proyecto, requerimientos, casos de uso, MoSCoW y diseño | [PDF - Sistema de Inventarios y Facturación](https://drive.google.com/file/d/1y_59eI5kgEGdb9yR6bzz1Of0dkrWwxMs/view?usp=drive_link) |
| Requerimientos, casos de uso detallados y backlog | [Excel - Sistema de Inventarios y Facturación](https://docs.google.com/spreadsheets/d/1PX9YPwMidkAtZ8XLiIKNp_MuMKh0TXYU/edit?usp=drive_link&ouid=112128559464804222856&rtpof=true&sd=true) |
| Prueba de concepto (HU-00) | [Carpeta Nota 1](Nota%201/README-Nota-1.md) |

### Nota 2 – Sprint Review 1 (Sprint 1: HU-01 a HU-06)

| Documento | Enlace |
|---|---|
| Sprint Planning - Sprint 1 | [PDF](https://drive.google.com/file/d/1sjFpYS_yYwxZqUYRwXlgXwUxLKhzz8MQ/view?usp=drive_link) |
| Script de demostración - Sprint 1 | [PDF](https://drive.google.com/file/d/1VA5F43biOyRDP8b32LuJKaqcc3RKS1cU/view?usp=drive_link) |

### Nota 3 – Sprint Review 2 (Sprint 2: HU-07 a HU-10)

| Documento | Enlace |
|---|---|
| Sprint Planning - Sprints 2 y 3 | [PDF](https://drive.google.com/file/d/1Z0TyGuWVE0XLIK95m3COtsz7aqNMpngS/view?usp=drive_link) |
| Plan y reporte de pruebas - Sprints 2 y 3 (casos manuales, pruebas automáticas, evidencia y cobertura) | [PDF](https://drive.google.com/file/d/1MPKvzjB2iLwYHbFdgqmbNHwoZQT7eEZ7/view?usp=drive_link) |
| Script de demostración y pruebas - Sprints 2 y 3 (cómo correr el producto y las pruebas) | [PDF](https://drive.google.com/file/d/1oSQ8hL7K7VLtL8h2tzT1LR7B2jETlbn_/view?usp=drive_link) |

### Nota 4 – Entrega final (Sprint 3: HU-11 y HU-13)

| Documento | Enlace |
|---|---|
| Documentación final (arquitectura, instalación, backlog final y decisiones de diseño) | [PDF](https://drive.google.com/file/d/1SzguHDkNdG4z__3eRveGo8dFyBJA7iwg/view?usp=drive_link) |
| Script de demo end-to-end | [PDF](https://drive.google.com/file/d/1aDY2LUDh2XBZy8F62bgTfWDMHgDPvkIz/view?usp=drive_link) |
| Retrospectiva | [PDF](https://drive.google.com/file/d/1pbyk2qYMEFhp7JOW80YuycMEVQIl22_-/view?usp=drive_link) |
| Manual de usuario bilingüe ES/EN (Manual_Usuario_ES_EN_IS873_DiegoAmaya) | [PDF](https://drive.google.com/file/d/1_A8vgbhcCcdEwgLsXdF91So-FIvZTCmH/view?usp=drive_link) |
| Tablero del proyecto (GitHub Projects) | [SIF - Sprints](https://github.com/users/Aeae21/projects/1) |

---

## Qué hace el producto

| Rol | Funciones |
|---|---|
| **Administrador** | Usuarios, tipos de producto, productos, movimientos de inventario (entradas y salidas), clientes (incluido cambiar el estado y eliminar), ventas, facturas y consulta de existencias |
| **Vendedor** | Consulta de productos y existencias, clientes, registro de sus ventas, emisión de facturas, consulta de facturas e historial de compras |

**Flujo principal:** crear el producto → registrar una entrada de inventario → registrar el cliente → registrar la venta con sus productos → emitir la factura (las existencias bajan solas) → consultar la factura y el historial del cliente.

---

## Cómo ejecutar (local)

### Requisitos

- Java 17 (JDK)
- PostgreSQL con pgAdmin (usuario `postgres`)
- NetBeans con Maven (o solo la consola, con el `mvnw` del proyecto)

### Pasos

1. Clonar o descargar este repositorio.
2. En pgAdmin crear dos bases de datos: `sif` (la del programa) y `sif_pruebas` (la de las pruebas automáticas). Las tablas y los datos de ejemplo se crean solos al iniciar (`schema.sql` y `data.sql`).
3. El programa usa la contraseña `admin` para PostgreSQL. Si la suya es otra, cambiar `spring.datasource.password` en `src/main/resources/application.properties` y en `src/test/resources/application.properties`, o crear la variable de entorno `DB_PASSWORD`.
4. Abrir la carpeta `Nota-2/sif` en NetBeans y hacer clic derecho en `SifApplication.java` > **Run File**. En consola: `mvnw spring-boot:run` dentro de `Nota-2/sif`.
5. Abrir `http://localhost:8080`.

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `admin123` | Administrador |
| `vendedor1` | `vendedor123` | Vendedor |

> [!NOTE]
> El código de las Notas 3 y 4 está en `Nota-2/sif` porque es el mismo proyecto de la Nota 2: cada sprint creció sobre el anterior, como pide el enunciado.

## Cómo correr las pruebas

- **Todas:** en NetBeans, clic derecho sobre el proyecto **sif** > **Test**. Debe salir *Tests passed: 100,00 %* (7 pruebas). En consola: `mvnw test` dentro de `Nota-2/sif`.
- **Una sola:** clic derecho sobre la clase de prueba > **Test File**.
- Las pruebas usan la base de datos `sif_pruebas`, así que no cambian los datos de la demo.

| Prueba | HU | Qué comprueba |
|---|---|---|
| `MovimientosTests` | HU-07 | Solo los movimientos confirmados cambian las existencias; una salida mayor a las existencias muestra MSG-09 |
| `ClientesTests` | HU-08 | El documento no se repite para el mismo tipo (MSG-06) |
| `VentasTests` | HU-09 | Una venta con tres productos calcula bien subtotales y total |
| `EmitirFacturaTests` | HU-10 | Dos vendedores facturan la última unidad al mismo tiempo: solo una factura se emite |
| `FacturasTests` | HU-11 | La búsqueda por cliente da su historial de compras |
| `SeguridadTests` | HU-13 | El Vendedor no abre las pantallas del Administrador (MSG-04) |
| `SifApplicationTests` | HU-01 | El programa arranca con la base de datos |

**Resumen:** 55 casos de prueba manuales ejecutados (55 pasaron), 7 pruebas automáticas en verde, 37 % de las líneas cubiertas por las pruebas automáticas (81 % de `FacturaBD`).

---

## Backlog final

| Historia | Sprint | Estado |
|---|---|---|
| HU-00 Prueba de concepto | Sprint 0 | Terminada (Nota 1) |
| HU-01 a HU-06 Proyecto base, inicio de sesión y roles, usuarios, tipos de producto, productos y existencias | Sprint 1 | Terminadas (Nota 2) |
| HU-07 Movimientos de inventario | Sprint 2 | Terminada (Nota 3) |
| HU-08 Clientes | Sprint 2 | Terminada (Nota 3) |
| HU-09 Registrar venta | Sprint 2 | Terminada (Nota 3) |
| HU-10 Emitir factura y descontar existencias | Sprint 2 | Terminada (Nota 3) |
| HU-11 Consultar facturas e historial de compras | Sprint 3 | Terminada (Nota 4) |
| HU-12 Nota débito (*Should*) | Sprint 3 | No se hizo: una devolución se registra como entrada de inventario |
| HU-13 Pruebas finales y corrección de errores | Sprint 3 | Terminada (Nota 4) |
| HU-14 y HU-15 (*Could*) | Posterior | Para después |

Cada historia tiene su rama y su pull request: `hu-07-movimientos`, `hu-08-clientes`, `hu-09-ventas`, `hu-10-factura`, `hu-11-facturas` y `hu-13-pruebas-finales`. Cada historia es un issue del [tablero](https://github.com/users/Aeae21/projects/1) (#14 a #20): pasó a *In Progress* al crear su rama, y su pull request lo cerró con `Closes #N`, así que quedó en *Done*. La HU-12 (#19) sigue en *Todo* porque no se hizo.

---

## Stack

Java 17 · Spring Boot 4.1.2 (Web MVC, JDBC y Spring Security) · Thymeleaf · PostgreSQL · JUnit 5 y MockMvc · NetBeans · Git y GitHub. Arquitectura Modelo Vista Controlador (MVC).

## Estructura

```
├── README.md
├── Nota 1/                 # Prueba de concepto (HU-00)
├── Nota-2/
│   ├── sif/                # Código del producto (Notas 2, 3 y 4)
│   │   ├── src/main/java/com/diegoamaya/sif/
│   │   │   ├── Controlador/<Módulo>/
│   │   │   └── Modelo/<Módulo>/
│   │   ├── src/main/resources/   # application.properties, schema.sql, data.sql y templates/Vista
│   │   └── src/test/             # Pruebas automáticas
│   └── README.md           # Enlaces de los Documentos de la Nota 2.
├── Nota-3/
|   └── README.md           # Enlaces de los Documentos de la Nota 3.
└── Nota-4/                 
    └── README.md           # Enlaces de los Documentos de la Nota 4.
```
