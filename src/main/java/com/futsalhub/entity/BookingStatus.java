package com.futsalhub.entity;

public enum BookingStatus {
    /** Open challenge waiting for an opponent to be accepted. */
    PENDING,
    /** Field is locked in — either a private booking, or an open challenge whose request was accepted. */
    CONFIRMED,
    /** Host cancelled the booking (frees up the field slot). */
    CANCELLED
}
