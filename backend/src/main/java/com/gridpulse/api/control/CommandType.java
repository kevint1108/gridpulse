package com.gridpulse.api.control;

/** Commands an operator can send to an asset. */
public enum CommandType {
    /** De-energize the asset. It stays OFFLINE until the breaker is closed again. */
    OPEN_BREAKER,
    /** Re-energize an asset whose breaker was opened by an operator. No effect if the breaker is already closed. */
    CLOSE_BREAKER,
    /** Field crew fixed the asset: close the breaker and return to the normal operating point. */
    RESET
}
