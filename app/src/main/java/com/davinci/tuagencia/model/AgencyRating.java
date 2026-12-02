package com.davinci.tuagencia.model;

import java.io.Serializable;

/**
 * Modelo de datos para Calificaciones de Clientes hacia Concesionarias.
 * Cada cliente puede registrar y actualizar una calificación (1 a 5 estrellas)
 * por agencia una vez que haya asistido a un turno confirmado con fecha pasada.
 */
public class AgencyRating implements Serializable {

    private int id;
    private int agencyId;
    private int clientUserId;
    private float rating;
    private String fechaActualizacion;

    public AgencyRating() {
    }

    public AgencyRating(int id, int agencyId, int clientUserId, float rating, String fechaActualizacion) {
        this.id = id;
        this.agencyId = agencyId;
        this.clientUserId = clientUserId;
        this.rating = rating;
        this.fechaActualizacion = fechaActualizacion;
    }

    public AgencyRating(int agencyId, int clientUserId, float rating, String fechaActualizacion) {
        this.agencyId = agencyId;
        this.clientUserId = clientUserId;
        this.rating = rating;
        this.fechaActualizacion = fechaActualizacion;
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

    public int getClientUserId() {
        return clientUserId;
    }

    public void setClientUserId(int clientUserId) {
        this.clientUserId = clientUserId;
    }

    public float getRating() {
        return rating;
    }

    public void setRating(float rating) {
        this.rating = rating;
    }

    public String getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(String fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }
}
