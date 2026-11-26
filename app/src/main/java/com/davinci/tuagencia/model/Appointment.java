package com.davinci.tuagencia.model;

import java.io.Serializable;

/**
 * Modelo de datos para Turnos y Visitas Programadas (Clase 06: Serializable).
 * Permite a los clientes agendar citas en concesionarias y a los dueños
 * de agencias recibir y gestionar las visitas.
 */
public class Appointment implements Serializable {

    public static final String STATUS_PENDIENTE = "PENDIENTE";
    public static final String STATUS_CONFIRMADO = "CONFIRMADO";
    public static final String STATUS_CANCELADO = "CANCELADO";

    private int id;
    private int agencyId;
    private String agencyNombre;
    private String agencyDireccion;
    private String agencyTelefono;
    private double agencyLatitud;
    private double agencyLongitud;

    private int clientUserId;
    private String clientNombre;
    private String clientTelefono;
    private String clientEmail;

    private String motivo;
    private String fecha;
    private String hora;
    private String comentarios;
    private String estado;
    private String motivoCancelacion;
    private String fechaCreacion;

    public Appointment() {
        this.estado = STATUS_PENDIENTE;
    }

    public Appointment(int id, int agencyId, String agencyNombre, int clientUserId,
                       String clientNombre, String clientTelefono, String clientEmail,
                       String motivo, String fecha, String hora, String comentarios,
                       String estado, String fechaCreacion) {
        this.id = id;
        this.agencyId = agencyId;
        this.agencyNombre = agencyNombre;
        this.clientUserId = clientUserId;
        this.clientNombre = clientNombre;
        this.clientTelefono = clientTelefono;
        this.clientEmail = clientEmail;
        this.motivo = motivo;
        this.fecha = fecha;
        this.hora = hora;
        this.comentarios = comentarios;
        this.estado = (estado != null && !estado.isEmpty()) ? estado : STATUS_PENDIENTE;
        this.fechaCreacion = fechaCreacion;
    }

    public Appointment(int agencyId, String agencyNombre, int clientUserId,
                       String clientNombre, String clientTelefono, String clientEmail,
                       String motivo, String fecha, String hora, String comentarios,
                       String estado, String fechaCreacion) {
        this.agencyId = agencyId;
        this.agencyNombre = agencyNombre;
        this.clientUserId = clientUserId;
        this.clientNombre = clientNombre;
        this.clientTelefono = clientTelefono;
        this.clientEmail = clientEmail;
        this.motivo = motivo;
        this.fecha = fecha;
        this.hora = hora;
        this.comentarios = comentarios;
        this.estado = (estado != null && !estado.isEmpty()) ? estado : STATUS_PENDIENTE;
        this.fechaCreacion = fechaCreacion;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getAgencyId() {
        return agencyId;
    }

    public void setAgencyId(int agencyId) {
        this.agencyId = agencyId;
    }

    public String getAgencyNombre() {
        return agencyNombre;
    }

    public void setAgencyNombre(String agencyNombre) {
        this.agencyNombre = agencyNombre;
    }

    public String getAgencyDireccion() {
        return agencyDireccion;
    }

    public void setAgencyDireccion(String agencyDireccion) {
        this.agencyDireccion = agencyDireccion;
    }

    public String getAgencyTelefono() {
        return agencyTelefono;
    }

    public void setAgencyTelefono(String agencyTelefono) {
        this.agencyTelefono = agencyTelefono;
    }

    public double getAgencyLatitud() {
        return agencyLatitud;
    }

    public void setAgencyLatitud(double agencyLatitud) {
        this.agencyLatitud = agencyLatitud;
    }

    public double getAgencyLongitud() {
        return agencyLongitud;
    }

    public void setAgencyLongitud(double agencyLongitud) {
        this.agencyLongitud = agencyLongitud;
    }

    public int getClientUserId() {
        return clientUserId;
    }

    public void setClientUserId(int clientUserId) {
        this.clientUserId = clientUserId;
    }

    public String getClientNombre() {
        return clientNombre;
    }

    public void setClientNombre(String clientNombre) {
        this.clientNombre = clientNombre;
    }

    public String getClientTelefono() {
        return clientTelefono;
    }

    public void setClientTelefono(String clientTelefono) {
        this.clientTelefono = clientTelefono;
    }

    public String getClientEmail() {
        return clientEmail;
    }

    public void setClientEmail(String clientEmail) {
        this.clientEmail = clientEmail;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public String getHora() {
        return hora;
    }

    public void setHora(String hora) {
        this.hora = hora;
    }

    public String getComentarios() {
        return comentarios;
    }

    public void setComentarios(String comentarios) {
        this.comentarios = comentarios;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public void setMotivoCancelacion(String motivoCancelacion) {
        this.motivoCancelacion = motivoCancelacion;
    }

    public String getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(String fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
