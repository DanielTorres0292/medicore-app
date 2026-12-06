# MediCore
## Sistema Integral de Gestión Clínica y Farmacia

MediCore es un sistema de gestión diseñado para centralizar las operaciones médicas, administrativas y farmacéuticas de una clínica. Permite administrar pacientes, citas, consultas, expedientes clínicos, recetas, inventario, facturación y pagos desde una sola plataforma.

## Características principales

- Registro y administración de pacientes.
- Programación, cancelación y reprogramación de citas.
- Registro de consultas, signos vitales y diagnósticos.
- Gestión de expedientes clínicos e historial médico.
- Generación y seguimiento de recetas electrónicas.
- Control de inventario, lotes y caducidades.
- Dispensación de medicamentos.
- Generación de facturas y registro de pagos.
- Reportes de citas e ingresos.
- Administración de usuarios, roles y permisos.

## Módulos del sistema

| Módulo | Descripción |
|---|---|
| Acceso | Inicio de sesión, autenticación y control de acceso. |
| Pacientes | Registro, búsqueda y consulta de pacientes. |
| Citas | Programación y administración de citas médicas. |
| Consultas | Registro de notas médicas, signos vitales y diagnósticos. |
| Expedientes | Consulta del historial clínico. |
| Recetas | Emisión y seguimiento de recetas electrónicas. |
| Farmacia | Control de inventario y dispensación de medicamentos. |
| Facturación | Generación de facturas y registro de pagos. |
| Reportes | Consulta de citas e ingresos. |
| Usuarios | Administración de cuentas, roles y permisos. |

## Roles de usuario

El sistema contempla cinco roles principales:

- **Administrador:** gestiona usuarios, permisos y reportes.
- **Recepción:** registra pacientes y administra citas.
- **Médico:** atiende consultas, registra diagnósticos y emite recetas.
- **Farmacia:** administra medicamentos y surte recetas.
- **Facturación:** genera facturas y registra pagos.

## Validaciones y seguridad

MediCore incorpora validaciones para prevenir errores y mantener la integridad de la información:

- Validación de credenciales y bloqueo temporal por intentos fallidos.
- Control de acceso según roles y permisos.
- Prevención de pacientes duplicados.
- Restricción de citas en fechas pasadas.
- Validación de existencias y caducidad de medicamentos.
- Prevención de dispensaciones y facturas duplicadas.
- Registro de actividades relacionadas con la información clínica.

## Arquitectura

El proyecto se organiza en los siguientes componentes:

- **Frontend:** interfaz de usuario.
- **Backend:** lógica de negocio y procesamiento de operaciones.
- **Base de datos:** almacenamiento de la información.
- **Aplicación principal:** integración de los componentes del sistema.

**MediCore**  
*Una mejor organización para la atención médica y la gestión farmacéutica.*
