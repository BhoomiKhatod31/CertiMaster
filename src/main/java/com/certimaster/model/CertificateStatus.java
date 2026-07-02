package com.certimaster.model;

/**
 * Lifecycle status of a single certificate generation.
 */
public enum CertificateStatus {

    /** Queued but not yet processed. */
    PENDING,

    /** Currently being rendered/exported. */
    IN_PROGRESS,

    /** Generated successfully. */
    SUCCESS,

    /** Generation failed; see the certificate's error message for details. */
    FAILURE,

    /** Generation was cancelled by the user before completion. */
    CANCELLED
}
