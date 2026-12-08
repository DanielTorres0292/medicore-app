package com.medicore;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.medicore.dao.*;
import com.medicore.models.*;
import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;
import io.javalin.plugin.bundled.CorsPluginConfig;

import java.util.List;

public class App {

    public static void main(String[] args) {

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        Javalin app = Javalin.create(config -> {
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(CorsPluginConfig.CorsRule::anyHost);
            });
            config.jsonMapper(new JavalinJackson(mapper, false));
        }).start(7070);

        UsuarioDAO usuarioDAO = new UsuarioDAO();
        PacienteDAO pacienteDAO = new PacienteDAO();
        ConsultaDAO consultaDAO = new ConsultaDAO();
        RecetaDAO recetaDAO = new RecetaDAO();
        MedicamentoDAO medicamentoDAO = new MedicamentoDAO();
        FacturaDAO facturaDAO = new FacturaDAO();
        CitaDAO citaDAO = new CitaDAO();

        System.out.println("==================================================");
        System.out.println(" SERVIDOR MEDICORE EN EJECUCIÓN: http://localhost:7070");
        System.out.println("==================================================");

        // ENDPOINT: Ruta raíz de verificación del estado del servidor
        app.get("/", ctx -> ctx.result("Servidor API de MediCore en línea"));

        // ENDPOINT: Autenticar usuario (Login por rol y credenciales)
        app.post("/api/login", ctx -> {
            Usuario loginReq = ctx.bodyAsClass(Usuario.class);
            Usuario user = usuarioDAO.autenticar(loginReq.getCorreo(), loginReq.getPassword());

            if (user != null) {
                ctx.status(200).json(user);
            } else {
                ctx.status(401).result("Credenciales incorrectas");
            }
        });

        // -----------------------------------------------------------------
        // MÓDULO DE PACIENTES (RECEPCIÓN)
        // -----------------------------------------------------------------

        // ENDPOINT: Buscar pacientes por nombre, apellido o expediente (CP-02, CP-06, CP-07, CP-08)
        app.get("/api/pacientes", ctx -> {
            String q = ctx.queryParamAsClass("q", String.class).getOrDefault("");
            List<Paciente> lista = pacienteDAO.buscar(q);
            ctx.json(lista);
        });

        // ENDPOINT: Sugerencia de siguiente expediente disponible (CP-15)
        app.get("/api/pacientes/siguiente-expediente", ctx -> {
            String siguiente = pacienteDAO.obtenerSiguienteExpediente();
            ctx.status(200).result(siguiente);
        });

        // ENDPOINT: Registrar un nuevo paciente en el sistema (HU-02, CP-04, CP-12, CP-13, CP-14)
        app.post("/api/pacientes", ctx -> {
            try {
                Paciente nuevoPaciente = ctx.bodyAsClass(Paciente.class);
                boolean guardado = pacienteDAO.registrar(nuevoPaciente);

                if (guardado) {
                    ctx.status(201).result("Paciente registrado con éxito");
                } else {
                    ctx.status(400).result("Error al registrar paciente");
                }
            } catch (IllegalArgumentException e) {
                ctx.status(400).result(e.getMessage());
            } catch (Exception e) {
                ctx.status(500).result("Error en el servidor: " + e.getMessage());
            }
        });

        // ENDPOINT: Actualizar datos de un paciente existente
        app.put("/api/pacientes/{expediente}", ctx -> {
            try {
                String expediente = ctx.pathParam("expediente");
                Paciente paciente = ctx.bodyAsClass(Paciente.class);
                paciente.setExpediente(expediente);
                boolean actualizado = pacienteDAO.actualizar(paciente);

                if (actualizado) {
                    ctx.status(200).result("Paciente actualizado con éxito");
                } else {
                    ctx.status(400).result("Error al actualizar paciente");
                }
            } catch (IllegalArgumentException e) {
                ctx.status(400).result(e.getMessage());
            } catch (Exception e) {
                ctx.status(500).result("Error en el servidor: " + e.getMessage());
            }
        });

        // ENDPOINT: Eliminar un paciente registrado
        app.delete("/api/pacientes/{expediente}", ctx -> {
            try {
                String expediente = ctx.pathParam("expediente");
                boolean eliminado = pacienteDAO.eliminar(expediente);
                if (eliminado) {
                    ctx.status(200).result("Paciente eliminado con éxito");
                } else {
                    ctx.status(404).result("No se encontró el paciente con expediente " + expediente);
                }
            } catch (IllegalArgumentException e) {
                ctx.status(400).result(e.getMessage());
            } catch (Exception e) {
                ctx.status(500).result("Error en el servidor: " + e.getMessage());
            }
        });

        // -----------------------------------------------------------------
        // MÓDULO DE CITAS MÉDICAS (DEF-01, DEF-02, CT-01 a CT-06)
        // -----------------------------------------------------------------

        // ENDPOINT: Listar citas médicas programadas
        app.get("/api/citas", ctx -> {
            try {
                List<Cita> citas = citaDAO.obtenerTodas();
                ctx.status(200).json(citas);
            } catch (Exception e) {
                ctx.status(500).result("Error al obtener citas: " + e.getMessage());
            }
        });

        // ENDPOINT: Consultar horas ocupadas para una fecha dada (CT-02)
        app.get("/api/citas/ocupadas", ctx -> {
            try {
                String fecha = ctx.queryParamAsClass("fecha", String.class).getOrDefault("");
                int idMedico = ctx.queryParamAsClass("idMedico", Integer.class).getOrDefault(2);
                List<String> ocupadas = citaDAO.obtenerHorasOcupadas(fecha, idMedico);
                ctx.status(200).json(ocupadas);
            } catch (Exception e) {
                ctx.status(500).result("Error al obtener horas ocupadas: " + e.getMessage());
            }
        });

        // ENDPOINT: Agendar una cita médica (CT-03, CT-04, CT-05, CT-06)
        app.post("/api/citas", ctx -> {
            try {
                Cita nuevaCita = ctx.bodyAsClass(Cita.class);
                boolean guardado = citaDAO.registrar(nuevaCita);
                if (guardado) {
                    ctx.status(201).result("Cita agendada correctamente");
                } else {
                    ctx.status(400).result("No se pudo agendar la cita");
                }
            } catch (IllegalArgumentException e) {
                ctx.status(400).result(e.getMessage());
            } catch (Exception e) {
                ctx.status(500).result("Error en el servidor: " + e.getMessage());
            }
        });

        // ENDPOINT: Modificar o reprogramar fecha y horario de una cita programada (HU3)
        app.put("/api/citas/{id}", ctx -> {
            try {
                int id = Integer.parseInt(ctx.pathParam("id"));
                Cita citaModificada = ctx.bodyAsClass(Cita.class);
                citaModificada.setId(id);
                boolean modificado = citaDAO.modificar(citaModificada);
                if (modificado) {
                    ctx.status(200).result("Cita reprogramada y modificada con éxito");
                } else {
                    ctx.status(400).result("No se pudo modificar la cita");
                }
            } catch (IllegalArgumentException e) {
                ctx.status(400).result(e.getMessage());
            } catch (Exception e) {
                ctx.status(500).result("Error en el servidor: " + e.getMessage());
            }
        });

        // ENDPOINT: Cancelar una cita médica programada con motivo (HU3)
        app.put("/api/citas/{id}/cancelar", ctx -> {
            try {
                int id = Integer.parseInt(ctx.pathParam("id"));
                String motivoCancelacion = null;
                try {
                    Cita cuerpo = ctx.bodyAsClass(Cita.class);
                    motivoCancelacion = cuerpo.getMotivoCancelacion();
                } catch (Exception ignored) {}
                if (motivoCancelacion == null || motivoCancelacion.isEmpty()) {
                    motivoCancelacion = ctx.queryParam("motivo");
                }
                boolean cancelada = citaDAO.cancelar(id, motivoCancelacion);
                if (cancelada) {
                    ctx.status(200).result("Cita cancelada con éxito");
                } else {
                    ctx.status(400).result("No se pudo cancelar la cita");
                }
            } catch (IllegalArgumentException e) {
                ctx.status(400).result(e.getMessage());
            } catch (Exception e) {
                ctx.status(500).result("Error en el servidor: " + e.getMessage());
            }
        });

        // -----------------------------------------------------------------
        // MÓDULO MÉDICO (CONSULTAS Y RECETAS - HU6, HU7, HU12)
        // -----------------------------------------------------------------

        // ENDPOINT: Registrar Consulta Médica con signos vitales y diagnóstico (HU6)
        app.post("/api/consultas", ctx -> {
            try {
                Consulta nuevaConsulta = ctx.bodyAsClass(Consulta.class);
                int idGenerado = consultaDAO.registrar(nuevaConsulta);

                if (idGenerado > 0) {
                    ctx.status(201).json(java.util.Map.of(
                        "id", idGenerado,
                        "mensaje", "Consulta guardada exitosamente"
                    ));
                } else {
                    ctx.status(400).result("Error al guardar la consulta");
                }
            } catch (IllegalArgumentException e) {
                ctx.status(400).result(e.getMessage());
            } catch (Exception e) {
                ctx.status(500).result("Error en el servidor: " + e.getMessage());
            }
        });

        // ENDPOINT: Consultar historial clínico de un paciente (HU12)
        app.get("/api/consultas/historial/{expediente}", ctx -> {
            try {
                String expediente = ctx.pathParam("expediente");
                List<Consulta> historial = consultaDAO.obtenerHistorialPorPaciente(expediente);
                ctx.status(200).json(historial);
            } catch (Exception e) {
                ctx.status(500).result("Error al obtener historial clínico: " + e.getMessage());
            }
        });

        // ENDPOINT: Emitir Receta Electrónica enlazada a una consulta y farmacia (HU7)
        app.post("/api/recetas", ctx -> {
            Receta nuevaReceta = ctx.bodyAsClass(Receta.class);
            boolean guardado = recetaDAO.registrar(nuevaReceta);

            if (guardado) {
                ctx.status(201).result("Receta emitida y enviada a farmacia");
            } else {
                ctx.status(400).result("Error al emitir la receta");
            }
        });

        // ENDPOINT: Obtener catálogo de recetas médicas y detalles de medicamentos prescritos
        app.get("/api/recetas", ctx -> {
            try {
                List<Receta> lista = recetaDAO.obtenerTodas();
                ctx.status(200).json(lista);
            } catch (Exception e) {
                ctx.status(500).result("Error al obtener recetas: " + e.getMessage());
            }
        });

        // ENDPOINT: Surtir receta electrónica, descontando existencias de farmacia
        app.put("/api/recetas/{id}/surtir", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            try {
                boolean surtida = recetaDAO.surtirReceta(id);
                if (surtida) {
                    ctx.status(200).result("Receta surtida con éxito e inventario actualizado");
                } else {
                    ctx.status(400).result("No se pudo surtir la receta");
                }
            } catch (Exception e) {
                ctx.status(400).result(e.getMessage());
            }
        });

        // -----------------------------------------------------------------
        // MÓDULO DE FARMACIA E INVENTARIO
        // -----------------------------------------------------------------

        // ENDPOINT: Obtener el inventario completo de medicamentos y existencias (HU9)
        app.get("/api/inventario", ctx -> {
            List<Medicamento> inventario = medicamentoDAO.obtenerInventario();
            ctx.json(inventario);
        });

        // ENDPOINT: Registrar entrada de nuevos lotes y medicamentos a la farmacia (HU15)
        app.post("/api/inventario", ctx -> {
            Medicamento nuevoMed = ctx.bodyAsClass(Medicamento.class);
            boolean guardado = medicamentoDAO.registrarEntrada(nuevoMed);

            if (guardado) {
                ctx.status(201).result("Medicamento registrado exitosamente");
            } else {
                ctx.status(400).result("Error al registrar medicamento");
            }
        });

        // -----------------------------------------------------------------
        // MÓDULO DE FACTURACIÓN Y COBROS
        // -----------------------------------------------------------------

        // ENDPOINT: Obtener el catálogo de facturas con detalle del paciente y médico
        app.get("/api/facturas", ctx -> {
            try {
                List<Factura> facturas = facturaDAO.obtenerTodas();
                ctx.status(200).json(facturas);
            } catch (Exception e) {
                ctx.status(500).result("Error al obtener facturas: " + e.getMessage());
            }
        });

        // ENDPOINT: Obtener historial de pagos o abonos de una factura específica
        app.get("/api/facturas/{id}/pagos", ctx -> {
            try {
                int id = Integer.parseInt(ctx.pathParam("id"));
                List<Pago> pagos = facturaDAO.obtenerPagosPorFactura(id);
                ctx.status(200).json(pagos);
            } catch (Exception e) {
                ctx.status(500).result("Error al obtener los pagos: " + e.getMessage());
            }
        });

        // ENDPOINT: Registrar pagos (efectivo/tarjeta) y actualizar saldos de facturación (HU11)
        app.post("/api/pagos", ctx -> {
            Pago nuevoPago = ctx.bodyAsClass(Pago.class);
            boolean procesado = facturaDAO.registrarPago(nuevoPago);

            if (procesado) {
                ctx.status(201).result("Pago registrado y saldo actualizado exitosamente");
            } else {
                ctx.status(400).result("Error al procesar el pago");
            }
        });

        // -----------------------------------------------------------------
        // MÓDULO DE ADMINISTRACIÓN (USUARIOS)
        // -----------------------------------------------------------------

        // ENDPOINT: Obtener la lista general de usuarios para poblar la tabla del panel de administración
        app.get("/api/usuarios", ctx -> {
            try {
                List<Usuario> listaUsuarios = usuarioDAO.obtenerTodos();
                ctx.status(200).json(listaUsuarios);
            } catch (Exception e) {
                ctx.status(500).result("Error al obtener los usuarios: " + e.getMessage());
            }
        });

        // ENDPOINT: Actualizar un usuario existente
        app.put("/api/usuarios/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Usuario usuarioActualizado = ctx.bodyAsClass(Usuario.class);
            usuarioActualizado.setId(id);
            boolean actualizado = usuarioDAO.actualizar(usuarioActualizado);

            if (actualizado) {
                ctx.status(200).result("Usuario actualizado con éxito");
            } else {
                ctx.status(400).result("Error al actualizar el usuario");
            }
        });

        // ENDPOINT: Eliminar un usuario (Protegido por el Trigger de la BD)
        app.delete("/api/usuarios/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            try {
                boolean eliminado = usuarioDAO.eliminar(id);
                if (eliminado) {
                    ctx.status(200).result("Usuario eliminado con éxito");
                } else {
                    ctx.status(400).result("No se pudo eliminar el usuario");
                }
            } catch (Exception e) {
                ctx.status(400).result(e.getMessage());
            }
        });

        // ENDPOINT: Registrar un nuevo usuario desde el panel de administración
        app.post("/api/usuarios", ctx -> {
            Usuario nuevoUsuario = ctx.bodyAsClass(Usuario.class);
            boolean guardado = usuarioDAO.registrar(nuevoUsuario);

            if (guardado) {
                ctx.status(201).result("Usuario registrado exitosamente");
            } else {
                ctx.status(400).result("Error al registrar el usuario");
            }
        });

    }
}
