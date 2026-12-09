# Sistema de Información para el Análisis del Gasto del Alumbrado Público en el Norte Bolivarense (2015–2025)

Proyecto final de la asignatura **Programación Orientada a Objetos**  
Universidad de Cartagena — Facultad de Ingeniería  
Docente: Juan Carlos García Ojeda

## Integrantes (Grupo 1)

| Nombre | Código |
| --- | --- |
| Leonardo Andrés Pájaro Cáceres | 0222510033 |
| Camilo Andrés Castilla Benavides | 0222510049 |
| Alanis Salcedo Mercado | 0222510061 |

## Descripción

Aplicación de escritorio desarrollada en Java estándar (sin librerías externas) para consultar, analizar y exportar indicadores de facturación y consumo de energía del estrato **Alumbrado Público** durante el periodo **2015–2025**, con base en registros oficiales del Sistema Único de Información (SUI) de la Superintendencia de Servicios Públicos Domiciliarios.

**Municipios cubiertos (Norte Bolivarense — códigos DIVIPOLA DANE):**
Cartagena de Indias (`13001`), Santa Rosa (`13683`), Villanueva (`13873`), Clemencia (`13222`), Santa Catalina (`13673`), Turbaco (`13836`) y Turbana (`13838`).

## Estructura del proyecto

- `src/` — Código fuente organizado por paquetes (`app`, `modelo`, `datos`, `servicio`, `reportes`, `vista`, `pruebas`).
- `data/` — Archivos CSV con los registros oficiales SUI, catálogo de municipios, usuarios e historial de cambios.
- `nbproject/`, `build.xml`, `manifest.mf` — Configuración del proyecto en Apache NetBeans (Java with Ant).

## Requisitos y ejecución

- **JDK 11 o superior**
- **Apache NetBeans** (proyecto *Java with Ant*, sin dependencias externas)

1. Descarga el proyecto (`Code` → `Download ZIP`) y descomprímelo, o clona el repositorio.
2. En NetBeans, ve a **File → Open Project...** y selecciona la carpeta del proyecto.
3. Ejecuta el proyecto con **F6** (clase principal: `app.Main`).
4. Para correr las pruebas del sistema, abre `src/pruebas/PruebasSistema.java` y presiona **Shift + F6** (*Run File*).

## Credenciales de acceso de prueba

| Usuario | Contraseña | Rol |
| --- | --- | --- |
| `admin` | `admin2026` | Administrador |
| `camilo` | `grupo1` | Analista |
| `alanis` | `grupo1` | Analista |
