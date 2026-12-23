package io.github.manojmadd.api.models;

/** Body of PUT /invoices/{id}/status (admin). */
public record InvoiceStatusRequest(String status, String statusMessage) {}
